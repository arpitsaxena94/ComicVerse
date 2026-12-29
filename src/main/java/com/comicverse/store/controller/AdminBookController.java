package com.comicverse.store.controller;

import com.comicverse.store.model.Product;
import com.comicverse.store.repository.ProductRepository;
import com.comicverse.store.service.NeonObjectStorageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin/books")
public class AdminBookController {
    private final ProductRepository products;
    private final NeonObjectStorageService objectStorage;
    @Value("${app.storage.path}") private String storage;

    public AdminBookController(ProductRepository p, NeonObjectStorageService s) {
        products = p;
        objectStorage = s;
    }

    @PostMapping(value="/{id}/files", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<?> upload(@PathVariable Long id,
        @RequestParam(required=false) MultipartFile pdf,
        @RequestParam(required=false) MultipartFile epub,
        @RequestParam(required=false) MultipartFile cover,
        HttpSession session) throws Exception {

        if (!Boolean.TRUE.equals(session.getAttribute("admin")))
            return ResponseEntity.status(403).body(Map.of("error", "Admin login required"));
        Product product = products.findById(id).orElse(null);
        if (product == null) return ResponseEntity.notFound().build();
        if ((pdf == null || pdf.isEmpty()) && (epub == null || epub.isEmpty()) && (cover == null || cover.isEmpty()))
            return ResponseEntity.badRequest().body(Map.of("error", "Select PDF, EPUB or cover file"));

        if (cover != null && !cover.isEmpty()) {
            String original = Optional.ofNullable(cover.getOriginalFilename()).orElse("").toLowerCase(Locale.ROOT);
            String type = Optional.ofNullable(cover.getContentType()).orElse("").toLowerCase(Locale.ROOT);
            if (!(type.equals("image/jpeg") || type.equals("image/png") || type.equals("image/webp")) ||
                !(original.endsWith(".jpg") || original.endsWith(".jpeg") || original.endsWith(".png") || original.endsWith(".webp")))
                return ResponseEntity.badRequest().body(Map.of("error", "Cover must be JPG, PNG or WEBP"));
            if (cover.getSize() > 5L * 1024 * 1024)
                return ResponseEntity.badRequest().body(Map.of("error", "Cover image must be 5 MB or smaller"));
        }
        if (pdf != null && !pdf.isEmpty() &&
            (pdf.getOriginalFilename() == null || !pdf.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".pdf")))
            return ResponseEntity.badRequest().body(Map.of("error", "PDF file required"));
        if (epub != null && !epub.isEmpty() &&
            (epub.getOriginalFilename() == null || !epub.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".epub")))
            return ResponseEntity.badRequest().body(Map.of("error", "EPUB file required"));
        if ((pdf != null && pdf.getSize() > 100L * 1024 * 1024) ||
            (epub != null && epub.getSize() > 100L * 1024 * 1024))
            return ResponseEntity.badRequest().body(Map.of("error", "PDF/EPUB files must be 100 MB or smaller"));

        if (cover != null && !cover.isEmpty()) {
            String original = cover.getOriginalFilename().toLowerCase(Locale.ROOT);
            String ext = original.endsWith(".png") ? ".png" : original.endsWith(".webp") ? ".webp" : ".jpg";
            String key = "covers/" + UUID.randomUUID() + ext;
            objectStorage.upload(key, cover, cover.getContentType());
            product.setCoverImagePath("db:" + key);
        }
        if (pdf != null && !pdf.isEmpty()) {
            String key = "books/" + UUID.randomUUID() + ".pdf";
            objectStorage.upload(key, pdf, "application/pdf");
            product.setPdfPath("db:" + key);
        }
        if (epub != null && !epub.isEmpty()) {
            String key = "books/" + UUID.randomUUID() + ".epub";
            objectStorage.upload(key, epub, "application/epub+zip");
            product.setEpubPath("db:" + key);
        }
        products.save(product);
        return ResponseEntity.ok(Map.of(
            "message", "Files saved in persistent Neon PostgreSQL storage",
            "pdfAvailable", product.isPdfAvailable(),
            "epubAvailable", product.isEpubAvailable(),
            "coverAvailable", product.getCoverImagePath() != null,
            "storage", "Neon PostgreSQL"
        ));
    }

    /** One-time admin migration for existing files still referenced by legacy disk paths. */
    @PostMapping("/storage/migrate")
    @Transactional
    public ResponseEntity<?> migrateExistingFiles(HttpSession session) throws Exception {
        if (!Boolean.TRUE.equals(session.getAttribute("admin")))
            return ResponseEntity.status(403).body(Map.of("error", "Admin login required"));

        int migrated = 0;
        int alreadyPersistent = 0;
        int missing = 0;
        List<String> missingFiles = new ArrayList<>();

        for (Product product : products.findAll()) {
            String cover = product.getCoverImagePath();
            if (cover != null && !cover.isBlank()) {
                if (cover.startsWith("db:")) alreadyPersistent++;
                else {
                    String next = objectStorage.migrateLegacy(Paths.get(storage), cover, "covers");
                    if (next == null) { missing++; missingFiles.add(product.getId() + ":cover:" + cover); }
                    else { product.setCoverImagePath(next); migrated++; }
                }
            }

            String pdf = product.getPdfPath();
            if (pdf != null && !pdf.isBlank()) {
                if (pdf.startsWith("db:")) alreadyPersistent++;
                else {
                    String next = objectStorage.migrateLegacy(Paths.get(storage), pdf, "books");
                    if (next == null) { missing++; missingFiles.add(product.getId() + ":pdf:" + pdf); }
                    else { product.setPdfPath(next); migrated++; }
                }
            }

            String epub = product.getEpubPath();
            if (epub != null && !epub.isBlank()) {
                if (epub.startsWith("db:")) alreadyPersistent++;
                else {
                    String next = objectStorage.migrateLegacy(Paths.get(storage), epub, "books");
                    if (next == null) { missing++; missingFiles.add(product.getId() + ":epub:" + epub); }
                    else { product.setEpubPath(next); migrated++; }
                }
            }
            products.save(product);
        }

        return ResponseEntity.ok(Map.of(
            "storage", "Neon PostgreSQL",
            "migratedFiles", migrated,
            "alreadyPersistentFiles", alreadyPersistent,
            "missingLegacyFiles", missing,
            "missingFiles", missingFiles
        ));
    }
}
