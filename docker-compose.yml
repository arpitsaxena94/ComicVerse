package com.comicverse.store.controller;

import com.comicverse.store.model.DigitalPurchase;
import com.comicverse.store.repository.DigitalPurchaseRepository;
import com.comicverse.store.service.RazorpayService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks/razorpay")
public class RazorpayWebhookController {
    private final RazorpayService service;
    private final DigitalPurchaseRepository purchases;
    private final ObjectMapper mapper;

    public RazorpayWebhookController(RazorpayService service,
            DigitalPurchaseRepository purchases, ObjectMapper mapper) {
        this.service = service;
        this.purchases = purchases;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<?> receive(
            @RequestBody String body,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) throws Exception {

        if (signature == null || !service.verifyWebhook(body, signature)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid webhook signature");
        }

        JsonNode root = mapper.readTree(body);
        String event = root.path("event").asText();

        if ("payment.captured".equals(event)) {
            JsonNode payment = root.path("payload").path("payment").path("entity");
            String orderId = payment.path("order_id").asText();
            String paymentId = payment.path("id").asText();
            long amount = payment.path("amount").asLong(-1);
            String currency = payment.path("currency").asText();

            DigitalPurchase purchase = purchases.findByRazorpayOrderId(orderId).orElse(null);

            // Never unlock a purchase unless the webhook matches our saved order and exact amount.
            if (purchase != null
                    && !"PAID".equalsIgnoreCase(purchase.getStatus())
                    && !paymentId.isBlank()
                    && amount == purchase.getAmountPaise()
                    && "INR".equalsIgnoreCase(currency)) {
                purchase.markPaid(paymentId);
                purchases.save(purchase);
            }
        }

        return ResponseEntity.ok().build();
    }
}
