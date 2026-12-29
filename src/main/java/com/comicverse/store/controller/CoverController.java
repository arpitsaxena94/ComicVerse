package com.comicverse.store.controller;

import com.comicverse.store.model.Product;
import com.comicverse.store.repository.ProductRepository;
import com.comicverse.store.service.NeonObjectStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.file.*;

@RestController
@RequestMapping("/api/covers")
public class CoverController {
    private final ProductRepository products;
    private final NeonObjectStorageService objectStorage;
    @Value("${app.storage.path}") private String storage;

    public CoverController(ProductRepository p, NeonObjectStorageService s) {
        products = p;
        objectStorage = s;
    }

    @GetMapping("/{productId}")
    @Transactional
    public ResponseEntity<Resource> cover(@PathVariable Long productId) throws Exception {
        Product product = products.findById(productId).orElse(null);
        if (product == null || product.getCoverImagePath() == null || product.getCoverImagePath().isBlank())
            return ResponseEntity.notFound().build();

        String stored = product.getCoverImagePath();
        if (!stored.startsWith("db:")) {
            String migrated = objectStorage.migrateLegacy(Paths.get(storage), stored, "covers");
            if (migrated == null) return ResponseEntity.notFound().build();
            product.setCoverImagePath(migrated);
            products.save(product);
            stored = migrated;
        }

        String key = stored.substring(3);
        byte[] bytes = objectStorage.download(key);
        if (bytes == null || bytes.length == 0) return ResponseEntity.notFound().build();
        String contentType = objectStorage.contentType(key);
        MediaType type = (contentType == null || contentType.isBlank())
            ? mediaTypeFor(key) : MediaType.parseMediaType(contentType);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noCache())
            .contentType(type)
            .body(new ByteArrayResource(bytes));
    }

    private MediaType mediaTypeFor(String key) {
        String name = key.toLowerCase();
        if (name.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (name.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }
}
