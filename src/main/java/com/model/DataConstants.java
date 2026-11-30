package com.model;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Holds constants used for handling application data.
 */
public class DataConstants {

    public static File resolveJsonFile(String fileName) {
        Path directory = Paths.get("json");
        Path nestedDirectory = Paths.get("Hurricane-Relief-App", "json");
        if (!Files.isDirectory(directory) && Files.isDirectory(nestedDirectory)) {
            directory = nestedDirectory;
        }
        return directory.resolve(fileName).toFile();
    }

    public static boolean isJUnitTest() {
        for (StackTraceElement element : Thread.currentThread().getStackTrace()) {
            if (element.getClassName().startsWith("org.junit.")) {
                return true;
            }
        }
        return false;
    }
}
