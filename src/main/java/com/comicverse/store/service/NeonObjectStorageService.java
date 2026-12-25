package com.comicverse.store.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class NeonObjectStorageService {
    private final JdbcTemplate jdbc;
    public NeonObjectStorageService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean enabled() { return true; }

    public void upload(String key, MultipartFile file, String contentType) throws Exception {
        jdbc.update("""
            INSERT INTO comicverse_stored_files (storage_key, content_type, file_data)
            VALUES (?, ?, ?)
            ON CONFLICT (storage_key) DO UPDATE
            SET content_type = EXCLUDED.content_type, file_data = EXCLUDED.file_data, created_at = now()
            """, key, contentType, file.getBytes());
    }

    public byte[] download(String key) {
        return jdbc.queryForObject(
            "SELECT file_data FROM comicverse_stored_files WHERE storage_key = ?",
            (rs, rowNum) -> rs.getBytes(1), key
        );
    }

    public String contentType(String key) {
        return jdbc.queryForObject(
            "SELECT content_type FROM comicverse_stored_files WHERE storage_key = ?",
            String.class, key
        );
    }
}
