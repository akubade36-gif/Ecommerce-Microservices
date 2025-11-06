package com.ecommercemicroservices.client;

import com.ecommercemicroservices.dto.CartDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "cart-service")
public interface CartClient {
    @GetMapping("/carts/{userId}")
    CartDto getCart(@PathVariable String userId);
}