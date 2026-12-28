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

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Libraries {
  // group:name:version and the SHA-256 of the file this build was made with, see gradle/packaging.gradle.kts
  private static final Pattern LIBRARY = Pattern.compile("([\\w.-]+):([\\w.-]+):([\\w.-]+) ([0-9a-f]{64})");

  private Libraries() {}

  public static boolean isBundled() {
    try {
      File source = new File(Libraries.class.getProtectionDomain().getCodeSource().getLocation().toURI());
      if (source.isDirectory()) {
        return false;
      }
      try (JarFile jar = new JarFile(source)) {
        return jar.getEntry("META-INF/intave/bundled") != null;
      }
    } catch (Exception exception) {
      throw new IllegalStateException("Unable to determine Intave's dependency packaging", exception);
    }
  }

  public static void setupLibraries(Consumer<String> log) {
    if (isBundled()) {
      return;
    }
    try (InputStream input = Libraries.class.getResourceAsStream("/META-INF/intave/libraries.txt")) {
      if (input == null) {
        throw new IllegalStateException("Intave's dependency list is missing; reinstall the plugin");
      }
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          if (line.trim().isEmpty()) {
            continue;
          }
          Library library = parse(line);
          if (!library.isInCache()) {
            log.accept("Downloading library " + library.name() + " " + library.version() + " to cache");
            library.downloadToCache();
          }
          if (!library.isInCache()) {
            throw new IllegalStateException("Unable to obtain library " + line);
          }
          library.pushToClasspath();
        }
      }
    } catch (Exception exception) {
      throw new IllegalStateException("Unable to prepare Intave's libraries", exception);
    }
  }

  static Library parse(String line) {
    Matcher matcher = LIBRARY.matcher(line.trim());
    if (!matcher.matches()) {
      throw new IllegalStateException("Invalid library, expected group:name:version and its SHA-256: " + line);
    }
    boolean viaNbt = matcher.group(1).equals("com.viaversion") && matcher.group(2).equals("nbt");
    return new Library(matcher.group(1), matcher.group(2), matcher.group(3),
      viaNbt ? "https://repo.viaversion.com" : "https://repo1.maven.org/maven2", matcher.group(4));
  }
}
