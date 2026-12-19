package com.billing.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;

/** Saves item pictures on disk. The file type is checked from the file's own bytes, not its name. */
@Service
public class ImageStorageService {
    private static final Pattern SAFE_NAME =
            Pattern.compile("[0-9a-f\\-]{36}\\.(jpg|png|gif|webp)");

    private final Path dir;

    public ImageStorageService(@Value("${billing.upload-dir:./uploads}") String uploadDir) {
        this.dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create the upload folder " + dir, e);
        }
    }

    public Path getDir() {
        return dir;
    }

    /** Saves the picture and returns its stored file name, or null when nothing was uploaded. */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = file.getBytes();
            String extension = detectExtension(bytes);
            if (extension == null) {
                throw new IllegalArgumentException("Choose a JPG, PNG, GIF or WEBP picture.");
            }
            String name = UUID.randomUUID() + "." + extension;
            Files.write(dir.resolve(name), bytes);
            return name;
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the picture: " + e.getMessage(), e);
        }
    }

    public void delete(String fileName) {
        if (fileName == null || !SAFE_NAME.matcher(fileName).matches()) {
            return;
        }
        try {
            Files.deleteIfExists(dir.resolve(fileName));
        } catch (IOException ignored) {
            // A leftover file is harmless.
        }
    }

    private static String detectExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') {
            return "gif";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
