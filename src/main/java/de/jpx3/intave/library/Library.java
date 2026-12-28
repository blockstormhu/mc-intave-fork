package de.jpx3.intave.library;

import de.jpx3.intave.IntaveLogger;

import sun.misc.Unsafe;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.UUID;

public final class Library {
  private static final int TIMEOUT_MILLIS = 30_000;

  private final String path;
  private final String name;
  private final String version;
  private final String repository;

  private final String sha256;

  public Library(String path, String name, String version, String repository, String sha256) {
    this.path = path;
    this.name = name;
    this.version = version;
    this.repository = repository;
    this.sha256 = sha256;
  }

  /** Whether the file is in the cache and is still the one this build was made with. */
  public boolean isInCache() {
    File file = cacheFile();
    if (!file.isFile()) {
      return false;
    }
    try (InputStream inputStream = Files.newInputStream(file.toPath())) {
      return sha256.equalsIgnoreCase(copyAndHash(inputStream, null));
    } catch (Exception exception) {
      IntaveLogger.report("Failed to read library " + name + " " + version + " from the cache", exception);
      return false;
    }
  }

  public void downloadToCache() {
    Path target = cacheFile().toPath();
    Path download = target.resolveSibling(name + "-" + UUID.randomUUID() + ".tmp");
    try {
      URLConnection connection = new URL(String.format(
        "%s/%s/%s/%s-%s.jar", repository, (path + "/" + name).replace(".", "/"), version, name, version
      )).openConnection();
      connection.setConnectTimeout(TIMEOUT_MILLIS);
      connection.setReadTimeout(TIMEOUT_MILLIS);

      // Servers share the cache, so an unfinished or unchecked file must never have the final name.
      String received;
      try (InputStream inputStream = connection.getInputStream();
           OutputStream fileStream = Files.newOutputStream(download, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
        received = copyAndHash(inputStream, fileStream);
      }
      if (!sha256.equalsIgnoreCase(received)) {
        throw new IOException("Hash mismatch in " + repository + ": expected " + sha256 + ", received " + received);
      }
      // Another server may have been faster and use its file already: leave that one in place.
      if (!isInCache()) {
        Files.move(download, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (Exception exception) {
      if (!isInCache()) {
        IntaveLogger.report("Failed to download library " + name + " " + version, exception);
      }
    } finally {
      deleteQuietly(download);
    }
  }

  private static void deleteQuietly(Path file) {
    try {
      Files.deleteIfExists(file);
    } catch (IOException ignored) {
      // Only a leftover, it is never loaded.
    }
  }

  private static String copyAndHash(InputStream input, OutputStream output) throws IOException, NoSuchAlgorithmException {
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    byte[] buffer = new byte[8192];
    int length;
    while ((length = input.read(buffer)) > 0) {
      digest.update(buffer, 0, length);
      if (output != null) {
        output.write(buffer, 0, length);
      }
    }
    return digestHex(digest);
  }

  private boolean reflectionsFailed = false;

  public void pushToClasspath() {
    try {
      if (!isInCache()) {
        throw new IllegalStateException("Library is not in cache");
      }
      File cacheFile = cacheFile();
      try {
        if (reflectionsFailed) {
          throw new Exception();
        }
        ClassLoader systemClassLoader = ClassLoader.getSystemClassLoader();
        Method addURL = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
        addURL.setAccessible(true);
        addURL.invoke(systemClassLoader, cacheFile.toURI().toURL());
      } catch (Exception exception) {
        reflectionsFailed = true;
        // use unsafe
        Unsafe unsafe = prepareUnsafe();
        if (unsafe == null) {
          throw new IllegalStateException("Unsafe not found");
        }
        ClassLoader classLoader = Library.class.getClassLoader();
        Field ucpField = URLClassLoader.class.getDeclaredField("ucp");
        long ucpOffset = unsafe.objectFieldOffset(ucpField);
        Object urlClassPath = unsafe.getObject(classLoader, ucpOffset);
        Field urlsField = urlClassPath.getClass().getDeclaredField("unopenedUrls");
        long urlsOffset = unsafe.objectFieldOffset(urlsField);
        //noinspection unchecked
        Queue<URL> urls = (Queue<URL>) unsafe.getObject(urlClassPath, urlsOffset);
        Field pathField = urlClassPath.getClass().getDeclaredField("path");
        long pathOffset = unsafe.objectFieldOffset(pathField);
        //noinspection unchecked
        List<URL> paths = (List<URL>) unsafe.getObject(urlClassPath, pathOffset);
        urls.add(cacheFile.toURI().toURL());
        paths.add(cacheFile.toURI().toURL());
      }
    } catch (Exception exception) {
      throw new IllegalStateException("Unable to load library " + name + " " + version, exception);
    }
  }

  private Unsafe theUnsafe;

  private Unsafe prepareUnsafe() {
    if (theUnsafe == null) {
      try {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field f = unsafeClass.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        theUnsafe = (Unsafe) f.get(null);
      } catch (Exception e) {
        IntaveLogger.report("Failed to access Unsafe for library loading", e);
      }
    }
    return theUnsafe;
  }

  static String digestHex(MessageDigest digest) {
    byte[] bytes = digest.digest();
    char[] hexadecimal = new char[bytes.length * 2];
    char[] digits = "0123456789abcdef".toCharArray();
    for (int index = 0; index < bytes.length; index++) {
      int value = bytes[index] & 0xFF;
      hexadecimal[index * 2] = digits[value >>> 4];
      hexadecimal[index * 2 + 1] = digits[value & 0x0F];
    }
    return new String(hexadecimal);
  }

  public InputStream read(String path) {
    try {
      if (!isInCache()) {
        downloadToCache();
      }
      return Files.newInputStream(new File(cacheFile(), path).toPath());
    } catch (Exception exception) {
      IntaveLogger.report("Failed to open a cached library resource", exception);
      return null;
    }
  }

  public File cacheFile() {
    String operatingSystem = System.getProperty("os.name").toLowerCase(Locale.ROOT);
    File workDirectory;
    String filePath;
    if (operatingSystem.contains("win")) {
      filePath = System.getenv("APPDATA") + "/Intave/Libraries";
    } else {
      filePath = System.getProperty("user.home") + "/.intave/libraries";
    }
    workDirectory = new File(filePath);
	  if (!workDirectory.mkdirs() && !workDirectory.isDirectory()) {
		  throw new IllegalStateException("Intave was unable to create its system-wide folders: " + workDirectory);
	  }
    File file = new File(workDirectory, String.format("/%s/%s/%s/%s.jar", path, name, version, name));
	  if (!file.getParentFile().mkdirs() && !file.getParentFile().isDirectory()) {
		  throw new IllegalStateException("Intave was unable to create its library folders: " + file.getParentFile());
	  }
    return file;
  }

  public String name() {
    return name;
  }

  public String version() {
    return version;
  }

  public String path() {
    return path;
  }
}
