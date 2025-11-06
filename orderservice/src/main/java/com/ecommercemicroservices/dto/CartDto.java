package com.ecommercemicroservices.dto;

import lombok.Data;

import java.util.List;

@Data
public class CartDto {
    private String id;
    private String userId;
    private List<CartItemDto> items;
}