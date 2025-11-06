package com.ecommercemicroservices.client;

import com.ecommercemicroservices.dto.ProductDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "product-service")
public interface ProductClient {
    @GetMapping("/products/{id}")
    ProductDto getProduct(@PathVariable String id);

    @PutMapping("/products/{id}/reduce-stock")
    void reduceStock(@PathVariable String id, @RequestParam int quantity);
}