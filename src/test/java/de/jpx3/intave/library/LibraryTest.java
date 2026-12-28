/*
 * Copyright 2026 Intave
 *
 * This software is licensed under the PolyForm Perimeter License 1.0.0.
 * You may use this software for any purpose, except for providing to
 * others any product that competes with the software.
 *
 * A copy of the license is available at:
 *   https://polyformproject.org/licenses/perimeter/1.0.0/
 */

package de.jpx3.intave.library;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class LibraryTest {
  private static final String SHA_256 =
    "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

  private static final String COORDINATES = "org.example:thing:1.2";

  @TempDir
  Path folder;
  private String home;
  private Path remote;

  @BeforeEach
  void useAnEmptyCache() throws Exception {
    home = System.getProperty("user.home");
    System.setProperty("user.home", folder.resolve("home").toString());
    remote = folder.resolve("repository/org/example/thing/1.2/thing-1.2.jar");
    Files.createDirectories(remote.getParent());
    write(remote, "abc");
  }

  @AfterEach
  void restoreHome() {
    System.setProperty("user.home", home);
  }

  @Test
  @DisabledOnOs(OS.WINDOWS)
  void downloadsTheExpectedFile() throws Exception {
    Library library = library(SHA_256);
    assertFalse(library.isInCache());
    library.downloadToCache();
    assertTrue(library.isInCache());
    assertEquals(Collections.singletonList("thing.jar"), cachedFiles(library));
  }

  @Test
  @DisabledOnOs(OS.WINDOWS)
  void neverKeepsAFileWithAnotherHashEvenIfTheRepositoryConfirmsIt() throws Exception {
    write(remote, "changed");
    write(remote.resolveSibling("thing-1.2.jar.sha256"), digest("SHA-256", "changed"));
    write(remote.resolveSibling("thing-1.2.jar.sha1"), digest("SHA-1", "changed"));
    Library library = library(SHA_256);
    library.downloadToCache();
    assertFalse(library.isInCache());
    assertEquals(Collections.emptyList(), cachedFiles(library));
  }

  @Test
  @DisabledOnOs(OS.WINDOWS)
  void replacesACachedFileThatWasChanged() throws Exception {
    Library library = library(SHA_256);
    write(library.cacheFile().toPath(), "changed");
    assertFalse(library.isInCache());
    library.downloadToCache();
    assertTrue(library.isInCache());
  }

  @Test
  @DisabledOnOs(OS.WINDOWS)
  void serversThatShareTheCacheDownloadAtTheSameTime() throws Exception {
    Library library = library(SHA_256);
    ExecutorService servers = Executors.newFixedThreadPool(8);
    try {
      List<Callable<Boolean>> starts = Collections.nCopies(64, () -> {
        library.downloadToCache();
        return library.isInCache();
      });
      for (Future<Boolean> start : servers.invokeAll(starts)) {
        assertTrue(start.get());
      }
    } finally {
      servers.shutdownNow();
    }
    assertEquals(Collections.singletonList("thing.jar"), cachedFiles(library));
  }

  @Test
  void refusesAListedLibraryWithoutAFullHash() {
    assertEquals("thing", Libraries.parse(COORDINATES + " " + SHA_256).name());
    for (String line : new String[] {COORDINATES, COORDINATES + " ", COORDINATES + " " + SHA_256.substring(1),
      "org.example:thing " + SHA_256, "org.example:../thing:1.2 " + SHA_256}) {
      assertThrows(IllegalStateException.class, () -> Libraries.parse(line), line);
    }
  }

  @Test
  void rendersDigestAtItsNativeLength() throws Exception {
    assertEquals(SHA_256, digest("SHA-256"));
    assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", digest("SHA-1"));
    assertEquals("900150983cd24fb0d6963f7d28e17f72", digest("MD5"));
  }

  private Library library(String sha256) {
    return new Library("org.example", "thing", "1.2", folder.resolve("repository").toUri().toString(), sha256);
  }

  private static List<String> cachedFiles(Library library) {
    return Arrays.asList(Objects.requireNonNull(library.cacheFile().getParentFile().list()));
  }

  private static void write(Path file, String content) throws Exception {
    Files.write(file, content.getBytes(StandardCharsets.US_ASCII));
  }

  private static String digest(String algorithm) throws Exception {
    return digest(algorithm, "abc");
  }

  private static String digest(String algorithm, String content) throws Exception {
    MessageDigest digest = MessageDigest.getInstance(algorithm);
    digest.update(content.getBytes(StandardCharsets.US_ASCII));
    return Library.digestHex(digest);
  }
}
