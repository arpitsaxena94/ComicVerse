package com.comicverse.store.controller;

import com.comicverse.store.model.*;
import com.comicverse.store.repository.*;
import com.comicverse.store.service.RazorpayService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final ProductRepository products;
    private final CustomerAccountRepository users;
    private final DigitalPurchaseRepository purchases;
    private final CheckoutSessionRepository checkouts;
    private final RazorpayService razorpay;

    public PaymentController(ProductRepository products, CustomerAccountRepository users,
            DigitalPurchaseRepository purchases, CheckoutSessionRepository checkouts, RazorpayService razorpay) {
        this.products = products;
        this.users = users;
        this.purchases = purchases;
        this.checkouts = checkouts;
        this.razorpay = razorpay;
    }

    @PostMapping("/create-order")
    public ResponseEntity<?> create(@RequestBody Map<String, Long> body, HttpSession session) throws Exception {
        Long userId = (Long) session.getAttribute("customerId");
        if ( userId == null) return ResponseEntity.status(401).body(Map.of("error", "Please sign in with a customer account first"));

        Long productId = body.get("productId");
        if (productId == null) return ResponseEntity.badRequest().body(Map.of("error", "productId is required"));

        Product product = products.findById(productId).orElse(null);
        if (product == null) return ResponseEntity.notFound().build();

        if ((product.getPdfPath() == null || product.getPdfPath().isBlank()) &&
            (product.getEpubPath() == null || product.getEpubPath().isBlank())) {
            return ResponseEntity.status(409).body(Map.of("error", "This comic has no PDF or EPUB edition uploaded yet"));
        }
        if (product.getPrice() <= 0 || product.getPrice() > 100000) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid product price"));
        }

        if (purchases.findByCustomerIdAndProductIdAndStatus(userId, productId, "PAID").isPresent()) {
            return ResponseEntity.status(409).body(Map.of("error", "You already own this comic. Open My Library to download it."));
        }

        long amountPaise = Math.round(product.getPrice() * 100);
        String orderId = razorpay.createOrder(amountPaise,
                "CV-" + UUID.randomUUID().toString().substring(0, 12));

        CustomerAccount customer = users.findById(userId).orElseThrow();
        DigitalPurchase purchase = purchases.save(
                new DigitalPurchase(customer, product, orderId, amountPaise));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("keyId", razorpay.getKeyId());
        result.put("orderId", orderId);
        result.put("amount", amountPaise);
        result.put("currency", "INR");
        result.put("purchaseId", purchase.getId());
        result.put("productTitle", product.getTitle());
        result.put("customerName", customer.getName());
        result.put("customerEmail", customer.getEmail());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/create-cart-order")
    public ResponseEntity<?> createCartOrder(@RequestBody Map<String, List<Long>> body, HttpSession session) throws Exception {
        Long userId = (Long) session.getAttribute("customerId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Please sign in with a customer account first"));
        List<Long> ids = body.get("productIds");
        if (ids == null || ids.isEmpty() || ids.size() > 30) return ResponseEntity.badRequest().body(Map.of("error", "Cart must contain between 1 and 30 comics"));
        List<Long> uniqueIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (uniqueIds.size() != ids.size()) return ResponseEntity.badRequest().body(Map.of("error", "Invalid or duplicate cart items"));
        long totalPaise = 0;
        List<Product> selected = new ArrayList<>();
        for (Long id : uniqueIds) {
            Product p = products.findById(id).orElse(null);
            if (p == null) return ResponseEntity.badRequest().body(Map.of("error", "A comic in your cart is no longer available"));
            if ((p.getPdfPath() == null || p.getPdfPath().isBlank()) && (p.getEpubPath() == null || p.getEpubPath().isBlank()))
                return ResponseEntity.status(409).body(Map.of("error", p.getTitle() + " has no digital edition uploaded"));
            if (p.getPrice() <= 0 || p.getPrice() > 100000) return ResponseEntity.badRequest().body(Map.of("error", "Invalid price for " + p.getTitle()));
            if (purchases.findByCustomerIdAndProductIdAndStatus(userId, id, "PAID").isPresent())
                return ResponseEntity.status(409).body(Map.of("error", "You already own " + p.getTitle() + ". Remove it from cart."));
            selected.add(p);
            totalPaise += Math.round(p.getPrice() * 100);
        }
        if (totalPaise <= 0 || totalPaise > 50000000L) return ResponseEntity.badRequest().body(Map.of("error", "Cart total is outside the allowed range"));
        String orderId = razorpay.createOrder(totalPaise, "CV-CART-" + UUID.randomUUID().toString().substring(0, 10));
        CustomerAccount customer = users.findById(userId).orElseThrow();
        checkouts.save(new CheckoutSession(customer, orderId, uniqueIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")), totalPaise));
        return ResponseEntity.ok(Map.of("keyId", razorpay.getKeyId(), "orderId", orderId, "amount", totalPaise,
                "currency", "INR", "productTitle", selected.size() + " ComicVerse comics",
                "customerName", customer.getName(), "customerEmail", customer.getEmail()));
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody Map<String, String> body, HttpSession session) throws Exception {
        Long userId = (Long) session.getAttribute("customerId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Customer login required"));

        String orderId = body.get("razorpay_order_id");
        String paymentId = body.get("razorpay_payment_id");
        String signature = body.get("razorpay_signature");

        if (orderId == null || paymentId == null || signature == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Razorpay payment response is incomplete"));
        }

        CheckoutSession cartCheckout = checkouts.findByRazorpayOrderId(orderId).orElse(null);
        DigitalPurchase purchase = purchases.findByRazorpayOrderId(orderId).orElse(null);
        if (cartCheckout == null && (purchase == null || !purchase.getCustomer().getId().equals(userId))) {
            return ResponseEntity.status(404).body(Map.of("error", "Purchase not found for this account"));
        }
        if (cartCheckout != null && !cartCheckout.getCustomer().getId().equals(userId)) {
            return ResponseEntity.status(404).body(Map.of("error", "Checkout not found for this account"));
        }

        if (!razorpay.verify(orderId, paymentId, signature)) {
            return ResponseEntity.status(400).body(Map.of("error", "Payment signature verification failed"));
        }

        long expectedAmount = cartCheckout != null ? cartCheckout.getAmountPaise() : purchase.getAmountPaise();
        if (!razorpay.isCapturedForOrder(paymentId, orderId, expectedAmount)) {
            return ResponseEntity.status(409).body(Map.of("error", "Payment is not captured for the expected amount. Library access remains locked."));
        }

        if (cartCheckout != null) {
            if (!"PAID".equalsIgnoreCase(cartCheckout.getStatus())) {
                for (String rawId : cartCheckout.getProductIds().split(",")) {
                    Long productId = Long.valueOf(rawId);
                    Product product = products.findById(productId).orElseThrow();
                    String itemOrderId = orderId + "-" + productId;
                    if (purchases.findByRazorpayOrderId(itemOrderId).isEmpty()) {
                        DigitalPurchase item = purchases.save(new DigitalPurchase(cartCheckout.getCustomer(), product, itemOrderId,
                                Math.round(product.getPrice() * 100)));
                        item.markPaid(paymentId);
                        purchases.save(item);
                    }
                }
                cartCheckout.markPaid(paymentId);
                checkouts.save(cartCheckout);
            }
            return ResponseEntity.ok(Map.of("status", "PAID", "message", "Payment verified. All comics are now in My Library."));
        }
        if (!"PAID".equalsIgnoreCase(purchase.getStatus())) {
            purchase.markPaid(paymentId);
            purchases.save(purchase);
        }
        return ResponseEntity.ok(Map.of("status", "PAID", "message", "Payment verified. Your book is now in My Library."));
    }

    @GetMapping("/my-library")
    public ResponseEntity<?> library(HttpSession session) {
        Long userId = (Long) session.getAttribute("customerId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Login required"));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (DigitalPurchase purchase : purchases.findByCustomerIdAndStatusOrderByCreatedAtDesc(userId, "PAID")) {
            Product product = purchase.getProduct();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("purchaseId", purchase.getId());
            row.put("productId", product.getId());
            row.put("title", product.getTitle());
            row.put("author", product.getAuthor());
            row.put("pdfAvailable", product.getPdfPath() != null && !product.getPdfPath().isBlank());
            row.put("epubAvailable", product.getEpubPath() != null && !product.getEpubPath().isBlank());
            row.put("purchasedAt", purchase.getPaidAt());
            rows.add(row);
        }
        return ResponseEntity.ok(rows);
    }
}
