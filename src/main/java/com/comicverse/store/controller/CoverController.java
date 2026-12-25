package com.comicverse.store.controller;

import com.comicverse.store.model.Product;
import com.comicverse.store.repository.ProductRepository;
import com.comicverse.store.service.NeonObjectStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.nio.file.*;

@RestController
@RequestMapping("/api/covers")
public class CoverController {
    private final ProductRepository products;
    private final NeonObjectStorageService objectStorage;
    @Value("${app.storage.path}") private String storage;
    public CoverController(ProductRepository p, NeonObjectStorageService s) { products=p; objectStorage=s; }

    @GetMapping("/{productId}")
    public ResponseEntity<Resource> cover(@PathVariable Long productId) throws Exception {
        Product p=products.findById(productId).orElse(null);
        if(p==null||p.getCoverImagePath()==null||p.getCoverImagePath().isBlank()) return ResponseEntity.notFound().build();
        String stored=p.getCoverImagePath();
        if(stored.startsWith("db:")) {
            String key=stored.substring(3);
            String name=key.substring(key.lastIndexOf('/')+1).toLowerCase();
            MediaType type=name.endsWith(".png")?MediaType.IMAGE_PNG:name.endsWith(".webp")?MediaType.parseMediaType("image/webp"):MediaType.IMAGE_JPEG;
            return ResponseEntity.ok().cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(30)).cachePublic())
                .contentType(type).body(new ByteArrayResource(objectStorage.download(key)));
        }
        if(stored.startsWith("neon:")) return ResponseEntity.status(503).build();
        String name=stored.substring(stored.lastIndexOf('/')+1).toLowerCase();
        MediaType type=name.endsWith(".png")?MediaType.IMAGE_PNG:name.endsWith(".webp")?MediaType.parseMediaType("image/webp"):MediaType.IMAGE_JPEG;
        Path root=Paths.get(storage).toAbsolutePath().normalize(),file=root.resolve(stored).normalize();
        if(!file.startsWith(root)||!Files.isRegularFile(file)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).contentType(type).body(new FileSystemResource(file));
    }
}
