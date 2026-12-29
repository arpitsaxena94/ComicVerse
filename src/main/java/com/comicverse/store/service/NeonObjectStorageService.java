package com.comicverse.store.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;

@Service
public class NeonObjectStorageService {
    private static final long MAX_STORED_FILE_BYTES = 100L * 1024 * 1024;
    private final JdbcTemplate jdbc;
    @Value("${app.storage.backend:neon-postgres}") private String backend;

    public NeonObjectStorageService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Fail closed: file uploads must never silently fall back to an ephemeral Render filesystem. */
    @PostConstruct
    public void verifyPersistentBackend() {
        if (!"neon-postgres".equalsIgnoreCase(backend.trim())) {
            throw new IllegalStateException("Unsupported file storage backend. ComicVerse requires neon-postgres.");
        }
        Boolean tableExists = jdbc.queryForObject(
            "SELECT to_regclass('public.comicverse_stored_files') IS NOT NULL", Boolean.class);
        if (!Boolean.TRUE.equals(tableExists)) {
            throw new IllegalStateException("Persistent Neon storage table public.comicverse_stored_files is missing.");
        }
    }

    public void upload(String key, MultipartFile file, String contentType) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("File is empty");
        if (file.getSize() > MAX_STORED_FILE_BYTES) throw new IllegalArgumentException("File exceeds 100 MB storage limit");
        store(key, file.getBytes(), contentType);
    }

    public void store(String key, byte[] bytes, String contentType) {
        if (key == null || key.isBlank() || key.startsWith("/") || key.contains(".."))
            throw new IllegalArgumentException("Invalid storage key");
        if (bytes == null || bytes.length == 0) throw new IllegalArgumentException("File is empty");
        if (bytes.length > MAX_STORED_FILE_BYTES) throw new IllegalArgumentException("File exceeds 100 MB storage limit");
        String safeType = (contentType == null || contentType.isBlank())
            ? "application/octet-stream" : contentType;
        jdbc.update("""
            INSERT INTO comicverse_stored_files (storage_key, content_type, file_data)
            VALUES (?, ?, ?)
            ON CONFLICT (storage_key) DO UPDATE
            SET content_type = EXCLUDED.content_type, file_data = EXCLUDED.file_data, created_at = now()
            """, key, safeType, bytes);
        Integer persistedBytes = jdbc.queryForObject(
            "SELECT octet_length(file_data) FROM comicverse_stored_files WHERE storage_key = ?",
            Integer.class, key);
        if (persistedBytes == null || persistedBytes != bytes.length) {
            throw new IllegalStateException("Neon storage verification failed for uploaded file.");
        }
    }

    /** Moves a legacy file from the Render disk into Neon and returns its new db: reference. */
    public String migrateLegacy(Path storageRoot, String legacyPath, String folder) throws IOException {
        if (legacyPath == null || legacyPath.isBlank() || legacyPath.startsWith("db:") || legacyPath.startsWith("neon:"))
            return null;
        Path root = storageRoot.toAbsolutePath().normalize();
        Path source = root.resolve(legacyPath).normalize();
        if (!source.startsWith(root) || !Files.isRegularFile(source)) return null;
        Path realRoot = root.toRealPath();
        Path realSource = source.toRealPath();
        if (!realSource.startsWith(realRoot)) return null;
        long size = Files.size(realSource);
        if (size <= 0 || size > MAX_STORED_FILE_BYTES) return null;

        String filename = realSource.getFileName().toString().toLowerCase(Locale.ROOT);
        String extension = filename.contains(".") ? filename.substring(filename.lastIndexOf('.')) : "";
        String key = folder + "/" + UUID.randomUUID() + extension;
        String type = Files.probeContentType(realSource);
        if (type == null || type.isBlank()) {
            type = extension.equals(".pdf") ? "application/pdf"
                : extension.equals(".epub") ? "application/epub+zip"
                : extension.equals(".png") ? "image/png"
                : extension.equals(".webp") ? "image/webp"
                : extension.equals(".jpg") || extension.equals(".jpeg") ? "image/jpeg"
                : "application/octet-stream";
        }
        store(key, Files.readAllBytes(realSource), type);
        return "db:" + key;
    }

    public byte[] download(String key) {
        return jdbc.query("SELECT file_data FROM comicverse_stored_files WHERE storage_key = ?",
            rs -> rs.next() ? rs.getBytes(1) : null, key);
    }

    public String contentType(String key) {
        return jdbc.query("SELECT content_type FROM comicverse_stored_files WHERE storage_key = ?",
            rs -> rs.next() ? rs.getString(1) : null, key);
    }
}
