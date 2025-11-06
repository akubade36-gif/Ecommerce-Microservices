package com.ecommercemicroservices.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "payments")
@Data
public class Payment {
    @Id
    private String id;
    private String orderId;
    private double amount;
    private String status;  // PENDING, SUCCESS, FAILED
    private String qrCodeId;  // Razorpay QR ID
    private String qrImageUrl;  // For user to scan
    private String razorpayPaymentId;  // From webhook
}