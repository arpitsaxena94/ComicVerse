package com.comicverse.store.controller;

import com.comicverse.store.model.*;
import com.comicverse.store.repository.*;
import com.comicverse.store.service.NeonObjectStorageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.file.*;

@RestController
@RequestMapping("/api/downloads")
public class DownloadController {
    private final ProductRepository products;
    private final DigitalPurchaseRepository purchases;
    private final NeonObjectStorageService objectStorage;
    @Value("${app.storage.path}") private String storage;

    public DownloadController(ProductRepository p, DigitalPurchaseRepository d, NeonObjectStorageService s) {
        products = p;
        purchases = d;
        objectStorage = s;
    }

    @GetMapping("/{productId}/{format}")
    @Transactional
    public ResponseEntity<Resource> download(@PathVariable Long productId, @PathVariable String format,
            HttpSession session) throws Exception {
        Long userId = (Long) session.getAttribute("customerId");
        if (userId == null) return ResponseEntity.status(401).build();
        if (purchases.findByCustomerIdAndProductIdAndStatus(userId, productId, "PAID").isEmpty())
            return ResponseEntity.status(403).build();

        boolean pdf = "pdf".equalsIgnoreCase(format);
        boolean epub = "epub".equalsIgnoreCase(format);
        if (!pdf && !epub) return ResponseEntity.badRequest().build();

        Product product = products.findById(productId).orElseThrow();
        String file = pdf ? product.getPdfPath() : product.getEpubPath();
        if (file == null || file.isBlank()) return ResponseEntity.notFound().build();

        String type = pdf ? "application/pdf" : "application/epub+zip";
        String filename = product.getTitle().replaceAll("[^a-zA-Z0-9-_]", "_") + (pdf ? ".pdf" : ".epub");
        byte[] bytes;

        if (!file.startsWith("db:")) {
            String migrated = objectStorage.migrateLegacy(Paths.get(storage), file, "books");
            if (migrated == null) return ResponseEntity.notFound().build();
            if (pdf) product.setPdfPath(migrated); else product.setEpubPath(migrated);
            products.save(product);
            file = migrated;
        }

        bytes = objectStorage.download(file.substring(3));
        if (bytes == null || bytes.length == 0) return ResponseEntity.notFound().build();

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(type))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .body(new ByteArrayResource(bytes));
    }
}
