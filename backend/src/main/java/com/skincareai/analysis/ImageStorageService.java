package com.skincareai.analysis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.skincareai.common.exception.ApiException;
import com.skincareai.config.AppProperties;

@Service
public class ImageStorageService {

    /** Image formats accepted for analysis, detected from the file's magic bytes rather than the client header. */
    public enum ImageFormat {
        JPEG("image/jpeg", "jpg"),
        PNG("image/png", "png"),
        WEBP("image/webp", "webp");

        private final String contentType;
        private final String extension;

        ImageFormat(String contentType, String extension) {
            this.contentType = contentType;
            this.extension = extension;
        }

        public String contentType() {
            return contentType;
        }

        public String extension() {
            return extension;
        }
    }

    private final Path root;

    public ImageStorageService(AppProperties appProperties) {
        this.root = Path.of(appProperties.storage().uploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root.resolve("analyses"));
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot create upload directory " + root, ex);
        }
    }

    public static Optional<ImageFormat> detectFormat(byte[] data) {
        if (data.length >= 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return Optional.of(ImageFormat.JPEG);
        }
        if (data.length >= 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return Optional.of(ImageFormat.PNG);
        }
        if (data.length >= 12 && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return Optional.of(ImageFormat.WEBP);
        }
        return Optional.empty();
    }

    /** Stores the image and returns its path relative to the upload root. */
    public String store(byte[] data, ImageFormat format) {
        String relative = "analyses/" + UUID.randomUUID() + "." + format.extension();
        try {
            Files.write(resolve(relative), data);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to store image", ex);
        }
        return relative;
    }

    public byte[] load(String relativePath) {
        try {
            return Files.readAllBytes(resolve(relativePath));
        } catch (IOException ex) {
            throw ApiException.notFound("Image not found");
        }
    }

    public void delete(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to delete image", ex);
        }
    }

    private Path resolve(String relativePath) {
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root)) {
            throw ApiException.badRequest("Invalid image path");
        }
        return path;
    }
}
