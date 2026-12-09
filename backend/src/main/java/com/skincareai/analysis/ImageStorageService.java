package com.skincareai.analysis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.skincareai.common.exception.ApiException;
import com.skincareai.config.AppProperties;

@Service
public class ImageStorageService {

    private static final Logger log = LoggerFactory.getLogger(ImageStorageService.class);
    private static final String CLOUDINARY_PREFIX = "cloudinary:";
    private static final String CLOUDINARY_FOLDER = "skincare/analyses";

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

    private final Path localRoot;
    private final Cloudinary cloudinary;
    private final HttpClient httpClient;

    public ImageStorageService(AppProperties appProperties) {
        this.localRoot = Path.of(appProperties.storage().uploadDir()).toAbsolutePath().normalize();

        if (appProperties.storage().cloudinaryEnabled()) {
            this.cloudinary = new Cloudinary(appProperties.storage().cloudinaryUrl());
            this.httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            log.info("Image storage is configured for Cloudinary authenticated assets");
        } else {
            this.cloudinary = null;
            this.httpClient = null;
            try {
                Files.createDirectories(localRoot.resolve("analyses"));
            } catch (IOException ex) {
                throw new UncheckedIOException("Cannot create upload directory " + localRoot, ex);
            }
            log.info("Image storage is configured for local filesystem: {}", localRoot);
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

    /** Stores the image and returns an opaque storage reference persisted in the database. */
    public String store(byte[] data, ImageFormat format) {
        if (cloudinary != null) {
            return storeInCloudinary(data, format);
        }

        String relative = "analyses/" + UUID.randomUUID() + "." + format.extension();
        try {
            Files.write(resolveLocal(relative), data);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to store image", ex);
        }
        return relative;
    }

    public byte[] load(String storageReference) {
        if (storageReference.startsWith(CLOUDINARY_PREFIX)) {
            return loadFromCloudinary(storageReference);
        }

        try {
            return Files.readAllBytes(resolveLocal(storageReference));
        } catch (IOException ex) {
            throw ApiException.notFound("Image not found");
        }
    }

    public void delete(String storageReference) {
        if (storageReference.startsWith(CLOUDINARY_PREFIX)) {
            deleteFromCloudinary(storageReference);
            return;
        }

        try {
            Files.deleteIfExists(resolveLocal(storageReference));
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to delete image", ex);
        }
    }

    private String storeInCloudinary(byte[] data, ImageFormat format) {
        String publicId = CLOUDINARY_FOLDER + "/" + UUID.randomUUID();
        try {
            Map<?, ?> result = cloudinary.uploader().upload(data, ObjectUtils.asMap(
                    "public_id", publicId,
                    "resource_type", "image",
                    "type", "authenticated",
                    "format", format.extension(),
                    "overwrite", false));
            String storedPublicId = String.valueOf(result.get("public_id"));
            String storedFormat = String.valueOf(result.get("format"));
            if (storedPublicId.isBlank() || "null".equals(storedPublicId)
                    || storedFormat.isBlank() || "null".equals(storedFormat)) {
                throw new IOException("Cloudinary returned an incomplete upload response");
            }
            return CLOUDINARY_PREFIX + storedPublicId + "." + storedFormat;
        } catch (IOException ex) {
            log.warn("Cloudinary image upload failed", ex);
            throw ApiException.serviceUnavailable("Image storage is currently unavailable");
        }
    }

    private byte[] loadFromCloudinary(String storageReference) {
        CloudinaryReference reference = parseCloudinaryReference(storageReference);
        String signedUrl = cloudinary.url()
                .resourceType("image")
                .type("authenticated")
                .signed(true)
                .format(reference.format())
                .generate(reference.publicId());
        HttpRequest request = HttpRequest.newBuilder(URI.create(signedUrl))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 404) {
                throw ApiException.notFound("Image not found");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Cloudinary image download returned HTTP {}", response.statusCode());
                throw ApiException.serviceUnavailable("Image storage is currently unavailable");
            }
            return response.body();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw ApiException.serviceUnavailable("Image storage is currently unavailable");
        } catch (IOException ex) {
            log.warn("Cloudinary image download failed", ex);
            throw ApiException.serviceUnavailable("Image storage is currently unavailable");
        }
    }

    private void deleteFromCloudinary(String storageReference) {
        CloudinaryReference reference = parseCloudinaryReference(storageReference);
        try {
            cloudinary.uploader().destroy(reference.publicId(), ObjectUtils.asMap(
                    "resource_type", "image",
                    "type", "authenticated",
                    "invalidate", true));
        } catch (IOException ex) {
            log.warn("Cloudinary image deletion failed for {}", reference.publicId(), ex);
            throw ApiException.serviceUnavailable("Image storage is currently unavailable");
        }
    }

    private CloudinaryReference parseCloudinaryReference(String storageReference) {
        String value = storageReference.substring(CLOUDINARY_PREFIX.length());
        int extensionSeparator = value.lastIndexOf('.');
        if (extensionSeparator <= 0 || extensionSeparator == value.length() - 1) {
            throw ApiException.notFound("Image not found");
        }
        return new CloudinaryReference(
                value.substring(0, extensionSeparator),
                value.substring(extensionSeparator + 1));
    }

    private Path resolveLocal(String relativePath) {
        Path path = localRoot.resolve(relativePath).normalize();
        if (!path.startsWith(localRoot)) {
            throw ApiException.badRequest("Invalid image path");
        }
        return path;
    }

    private record CloudinaryReference(String publicId, String format) {
    }
}
