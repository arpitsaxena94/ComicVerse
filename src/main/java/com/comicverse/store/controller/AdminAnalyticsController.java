package com.comicverse.store.controller;

import com.comicverse.store.model.DigitalPurchase;
import com.comicverse.store.repository.DigitalPurchaseRepository;
import com.comicverse.store.repository.ProductRepository;
import com.comicverse.store.repository.StoreOrderRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminAnalyticsController {
    private final ProductRepository products;
    private final StoreOrderRepository orders;
    private final DigitalPurchaseRepository purchases;

    public AdminAnalyticsController(ProductRepository products,
            StoreOrderRepository orders,
            DigitalPurchaseRepository purchases) {
        this.products = products;
        this.orders = orders;
        this.purchases = purchases;
    }

    private void requireAdmin(HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin login required");
        }
    }

    @GetMapping("/analytics")
    public Map<String, Object> analytics(HttpSession session) {
        requireAdmin(session);

        List<DigitalPurchase> paid = purchases.findAll().stream()
                .filter(p -> "PAID".equalsIgnoreCase(p.getStatus()))
                .toList();

        double digitalRevenue = paid.stream()
                .mapToLong(DigitalPurchase::getAmountPaise).sum() / 100.0;
        double orderRevenue = orders.findAll().stream()
                .mapToDouble(o -> o.getTotal()).sum();

        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        products.findAll().forEach(p ->
                categoryCounts.merge(p.getCategory(), 1L, Long::sum));

        List<Map<String, Object>> recentSales = new ArrayList<>();
        paid.stream()
            .sorted(Comparator.comparing(DigitalPurchase::getPaidAt,
                    Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(8)
            .forEach(p -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", p.getId());
                row.put("book", p.getProduct().getTitle());
                row.put("customer", p.getCustomer().getName());
                row.put("amount", p.getAmountPaise() / 100.0);
                row.put("status", p.getStatus());
                row.put("date", p.getPaidAt());
                recentSales.add(row);
            });

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productCount", products.count());
        result.put("orderCount", orders.count());
        result.put("customerCount", purchases.findAll().stream()
                .map(p -> p.getCustomer().getId()).distinct().count());
        result.put("paidPurchases", paid.size());
        result.put("digitalRevenue", digitalRevenue);
        result.put("orderRevenue", orderRevenue);
        result.put("totalRevenue", digitalRevenue + orderRevenue);
        result.put("pendingPurchases", purchases.findAll().stream()
                .filter(p -> "PENDING".equalsIgnoreCase(p.getStatus())).count());
        result.put("categoryCounts", categoryCounts);
        result.put("recentSales", recentSales);
        return result;
    }

    @GetMapping("/purchases")
    public List<Map<String, Object>> purchases(HttpSession session) {
        requireAdmin(session);
        return purchases.findAll().stream()
            .sorted(Comparator.comparing(DigitalPurchase::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(100)
            .map(p -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", p.getId());
                row.put("customer", p.getCustomer().getName());
                row.put("email", p.getCustomer().getEmail());
                row.put("book", p.getProduct().getTitle());
                row.put("amount", p.getAmountPaise() / 100.0);
                row.put("status", p.getStatus());
                row.put("createdAt", p.getCreatedAt());
                row.put("paidAt", p.getPaidAt());
                return row;
            }).toList();
    }
}
