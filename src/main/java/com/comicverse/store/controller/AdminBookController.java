package com.comicverse.store.controller;

import com.comicverse.store.model.Product;
import com.comicverse.store.repository.ProductRepository;
import com.comicverse.store.service.NeonObjectStorageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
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
        products = p; objectStorage = s;
    }

    @PostMapping(value="/{id}/files", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@PathVariable Long id,
        @RequestParam(required=false) MultipartFile pdf,
        @RequestParam(required=false) MultipartFile epub,
        @RequestParam(required=false) MultipartFile cover,
        HttpSession session) throws Exception {

        if (!Boolean.TRUE.equals(session.getAttribute("admin")))
            return ResponseEntity.status(403).body(Map.of("error","Admin login required"));
        Product p = products.findById(id).orElse(null);
        if (p == null) return ResponseEntity.notFound().build();
        if ((pdf==null||pdf.isEmpty()) && (epub==null||epub.isEmpty()) && (cover==null||cover.isEmpty()))
            return ResponseEntity.badRequest().body(Map.of("error","Select PDF and/or EPUB file"));

        // Validate every selected file before writing any bytes.
        if (cover!=null&&!cover.isEmpty()) {
            String original=Optional.ofNullable(cover.getOriginalFilename()).orElse("").toLowerCase();
            String type=Optional.ofNullable(cover.getContentType()).orElse("").toLowerCase();
            if (!(type.equals("image/jpeg")||type.equals("image/png")||type.equals("image/webp")) ||
                !(original.endsWith(".jpg")||original.endsWith(".jpeg")||original.endsWith(".png")||original.endsWith(".webp")))
                return ResponseEntity.badRequest().body(Map.of("error","Cover must be JPG, PNG or WEBP"));
            if (cover.getSize()>5L*1024*1024)
                return ResponseEntity.badRequest().body(Map.of("error","Cover image must be 5 MB or smaller"));
        }
        if (pdf!=null&&!pdf.isEmpty() && (pdf.getOriginalFilename()==null || !pdf.getOriginalFilename().toLowerCase().endsWith(".pdf")))
            return ResponseEntity.badRequest().body(Map.of("error","PDF file required"));
        if (epub!=null&&!epub.isEmpty() && (epub.getOriginalFilename()==null || !epub.getOriginalFilename().toLowerCase().endsWith(".epub")))
            return ResponseEntity.badRequest().body(Map.of("error","EPUB file required"));

        if (cover!=null&&!cover.isEmpty()) {
            String original=cover.getOriginalFilename().toLowerCase();
            String ext=original.endsWith(".png")?".png":original.endsWith(".webp")?".webp":".jpg";
            String key="covers/"+UUID.randomUUID()+ext;
            objectStorage.upload(key,cover,cover.getContentType());
            p.setCoverImagePath("db:"+key);
        }
        if (pdf!=null&&!pdf.isEmpty()) {
            String key="books/"+UUID.randomUUID()+".pdf";
            objectStorage.upload(key,pdf,"application/pdf");
            p.setPdfPath("db:"+key);
        }
        if (epub!=null&&!epub.isEmpty()) {
            String key="books/"+UUID.randomUUID()+".epub";
            objectStorage.upload(key,epub,"application/epub+zip");
            p.setEpubPath("db:"+key);
        }
        products.save(p);
        return ResponseEntity.ok(Map.of("message","Files saved in persistent Neon database storage",
            "pdfAvailable",p.getPdfPath()!=null,"epubAvailable",p.getEpubPath()!=null,
            "coverAvailable",p.getCoverImagePath()!=null,"storage","Neon PostgreSQL"));
    }
}
