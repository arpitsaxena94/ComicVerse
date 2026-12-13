package com.comicverse.store.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Service
public class RazorpayService {
    @Value("${razorpay.key-id:}") private String keyId;
    @Value("${razorpay.key-secret:}") private String secret;
    @Value("${razorpay.webhook-secret:}") private String webhookSecret;

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newHttpClient();

    public String getKeyId() { return keyId; }

    private String authHeader() {
        if (keyId == null || keyId.isBlank() || secret == null || secret.isBlank()) {
            throw new IllegalStateException("Razorpay test/live keys are not configured on the server");
        }
        return "Basic " + Base64.getEncoder().encodeToString(
                (keyId + ":" + secret).getBytes(StandardCharsets.UTF_8));
    }

    public String createOrder(long amountPaise, String receipt) throws Exception {
        if (amountPaise <= 0) throw new IllegalArgumentException("Order amount must be positive");
        var payload = mapper.createObjectNode();
        payload.put("amount", amountPaise);
        payload.put("currency", "INR");
        payload.put("receipt", receipt);

        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.razorpay.com/v1/orders"))
                .header("Authorization", authHeader())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Razorpay order creation failed (" +
                    response.statusCode() + "). Check server keys and Razorpay account.");
        }
        return mapper.readTree(response.body()).path("id").asText();
    }

    public boolean verify(String orderId, String paymentId, String signature) throws Exception {
        if (secret == null || secret.isBlank() || orderId == null ||
                paymentId == null || signature == null) return false;
        return constantTimeHmac(secret, orderId + "|" + paymentId, signature);
    }

    public boolean verifyWebhook(String body, String signature) throws Exception {
        if (webhookSecret == null || webhookSecret.isBlank() ||
                body == null || signature == null) return false;
        return constantTimeHmac(webhookSecret, body, signature);
    }

    private boolean constantTimeHmac(String key, String message, String suppliedHex) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) hex.append(String.format("%02x", b));
        return MessageDigest.isEqual(
                hex.toString().getBytes(StandardCharsets.UTF_8),
                suppliedHex.getBytes(StandardCharsets.UTF_8));
    }

    /** Confirms payment state and binds the captured payment to this exact server-side order and amount. */
    public boolean isCapturedForOrder(String paymentId, String expectedOrderId,
                                      long expectedAmountPaise) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("https://api.razorpay.com/v1/payments/" + paymentId))
                .header("Authorization", authHeader())
                .GET().build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) return false;

        JsonNode payment = mapper.readTree(response.body());
        return "captured".equalsIgnoreCase(payment.path("status").asText())
                && expectedOrderId.equals(payment.path("order_id").asText())
                && expectedAmountPaise == payment.path("amount").asLong(-1)
                && "INR".equalsIgnoreCase(payment.path("currency").asText());
    }
}
