package com.ecommercemicroservices.client;

import com.ecommercemicroservices.dto.PaymentDto;
import com.ecommercemicroservices.dto.PaymentRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "payment-service")
public interface PaymentClient {
    @PostMapping("/payments")
    PaymentDto processPayment(@RequestBody PaymentRequest request);

    @PostMapping("/payments/initiate")
    PaymentDto initiateQr(@RequestBody Map<String, String> request);
}