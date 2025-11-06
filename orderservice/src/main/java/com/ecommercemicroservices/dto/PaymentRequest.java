package com.ecommercemicroservices.dto;

import lombok.Data;

@Data
public class PaymentRequest {
    private String orderId;
    private double amount;
}