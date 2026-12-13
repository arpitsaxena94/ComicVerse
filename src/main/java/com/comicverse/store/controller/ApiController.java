package com.comicverse.store.controller;
import com.comicverse.store.model.*;
import com.comicverse.store.repository.*;
import org.springframework.http.HttpStatus; import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*; import jakarta.servlet.http.HttpSession;
@RestController @RequestMapping("/api")
public class ApiController {
 private final ProductRepository products; private final StoreOrderRepository orders;
 private final DigitalPurchaseRepository purchases;
 public ApiController(ProductRepository p,StoreOrderRepository o,DigitalPurchaseRepository d){products=p;orders=o;purchases=d;}
 @GetMapping("/products") public List<Product> products(){return products.findAll();}
 @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED) public Product add(@RequestBody Product p,HttpSession s){if(!Boolean.TRUE.equals(s.getAttribute("admin")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);return products.save(p);}
 @PutMapping("/products/{id}") public Product update(@PathVariable Long id,@RequestBody Product d,HttpSession s){if(!Boolean.TRUE.equals(s.getAttribute("admin")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);Product p=products.findById(id).orElseThrow();p.setTitle(d.getTitle());p.setAuthor(d.getAuthor());p.setCategory(d.getCategory());p.setCoverText(d.getCoverText());p.setPrice(d.getPrice());p.setStock(d.getStock());p.setSeriesName(d.getSeriesName());p.setSeriesNumber(d.getSeriesNumber());return products.save(p);}
 @DeleteMapping("/products/{id}") public ResponseEntity<?> delete(@PathVariable Long id,HttpSession s){
  if(!Boolean.TRUE.equals(s.getAttribute("admin")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  if(!products.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Comic not found");
  if(purchases.existsByProductId(id))throw new ResponseStatusException(HttpStatus.CONFLICT,"This comic has purchase history and cannot be deleted.");
  products.deleteById(id);
  return ResponseEntity.noContent().build();
 }
 @GetMapping("/orders") public List<StoreOrder> orders(HttpSession s){if(!Boolean.TRUE.equals(s.getAttribute("admin")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);return orders.findAll();}
 @PostMapping("/orders") public void legacyOrder(){throw new ResponseStatusException(HttpStatus.GONE,"Direct unpaid orders are disabled. Use the secure Razorpay digital checkout.");}
}