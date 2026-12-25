package com.comicverse.store.controller;

import com.comicverse.store.model.*;
import com.comicverse.store.repository.*;
import com.comicverse.store.service.NeonObjectStorageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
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
        products=p; purchases=d; objectStorage=s;
    }

    @GetMapping("/{productId}/{format}")
    public ResponseEntity<Resource> download(@PathVariable Long productId,@PathVariable String format,HttpSession session) throws Exception {
        Long uid=(Long)session.getAttribute("customerId");
        if(uid==null) return ResponseEntity.status(401).build();
        if(purchases.findByCustomerIdAndProductIdAndStatus(uid,productId,"PAID").isEmpty()) return ResponseEntity.status(403).build();
        Product p=products.findById(productId).orElseThrow();
        String file="pdf".equalsIgnoreCase(format)?p.getPdfPath():"epub".equalsIgnoreCase(format)?p.getEpubPath():null;
        if(file==null) return ResponseEntity.notFound().build();
        String type="pdf".equalsIgnoreCase(format)?"application/pdf":"application/epub+zip";
        String filename=p.getTitle().replaceAll("[^a-zA-Z0-9-_]","_")+"."+format.toLowerCase();
        if(file.startsWith("db:")) return ResponseEntity.ok().contentType(MediaType.parseMediaType(type))
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"")
            .body(new ByteArrayResource(objectStorage.download(file.substring(3))));
        if(file.startsWith("neon:")) return ResponseEntity.status(503).build();
        Path root=Paths.get(storage).toAbsolutePath().normalize(),path=root.resolve(file).normalize();
        if(!path.startsWith(root)||!Files.exists(path)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type))
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"")
            .body(new FileSystemResource(path));
    }
}
