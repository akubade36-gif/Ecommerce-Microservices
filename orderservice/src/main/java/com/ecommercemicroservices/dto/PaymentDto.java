package com.ecommercemicroservices.dto;

import lombok.Data;

@Data
public class PaymentDto {
    private String status;  // SUCCESS or FAILED
    String qrImageUrl;
}