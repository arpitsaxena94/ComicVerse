package com.comicverse.store.controller;

import com.comicverse.store.model.Product;
import com.comicverse.store.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.nio.file.*;

@RestController
@RequestMapping("/api/covers")
public class CoverController {
    private final ProductRepository products;
    @Value("${app.storage.path}") private String storage;

    public CoverController(ProductRepository products) { this.products = products; }

    @GetMapping("/{productId}")
    public ResponseEntity<Resource> cover(@PathVariable Long productId) throws Exception {
        Product product = products.findById(productId).orElse(null);
        if (product == null || product.getCoverImagePath() == null || product.getCoverImagePath().isBlank()) {
            return ResponseEntity.notFound().build();
        }
        Path root = Paths.get(storage).toAbsolutePath().normalize();
        Path file = root.resolve(product.getCoverImagePath()).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) return ResponseEntity.notFound().build();

        String name = file.getFileName().toString().toLowerCase();
        MediaType type = name.endsWith(".png") ? MediaType.IMAGE_PNG :
                name.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().cacheControl(CacheControl.noCache())
                .contentType(type).body(new FileSystemResource(file));
    }
}
