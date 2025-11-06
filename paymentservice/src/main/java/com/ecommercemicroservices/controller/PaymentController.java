package com.ecommercemicroservices.controller;

import com.ecommercemicroservices.model.Payment;
import com.ecommercemicroservices.service.PaymentService;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Map;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Called by Order Service
    @PostMapping("/initiate")
    public ResponseEntity<Payment> initiate(@RequestBody Map<String, String> request) {
        String orderId = request.get("orderId");
        double amount = Double.parseDouble(request.get("amount"));
        try {
            Payment payment = paymentService.initiateQrPayment(orderId, amount);
            return ResponseEntity.ok(payment);  // Returns qrImageUrl to frontend
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    // Webhook from Razorpay
    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody String payload, @RequestHeader("X-Razorpay-Signature") String signature) {
        // Verify signature
        try {
            Mac sha256 = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(webhookSecret.getBytes(), "HmacSHA256");
            sha256.init(keySpec);
            byte[] hash = sha256.doFinal(payload.getBytes());
            StringBuilder computedSig = new StringBuilder();
            for (byte b : hash) {
                computedSig.append(String.format("%02x", b));
            }
            if (!computedSig.toString().equals(signature)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid sig");
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Verify failed");
        }

        JSONObject event = new JSONObject(payload);
        String eventType = event.getString("event");

        if ("qr_code.paid".equals(eventType)) {
            JSONObject entity = event.getJSONObject("payload").getJSONObject("qr_code").getJSONObject("entity");
            String orderId = entity.getJSONObject("notes").getString("order_id");
            String razorpayPaymentId = entity.getString("id");  // QR payment ID
            paymentService.confirmPaymentSuccess(orderId, razorpayPaymentId);
        }

        return ResponseEntity.ok("OK");
    }
}