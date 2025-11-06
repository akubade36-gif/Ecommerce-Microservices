package com.ecommercemicroservices.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "order-service")
public interface OrderClient {
    @PutMapping("/orders/{orderId}/confirm-paid")
    void confirmPaid(@PathVariable String orderId);
}