package com.ecommercemicroservices.service;

import com.ecommercemicroservices.client.CartClient;
import com.ecommercemicroservices.client.PaymentClient;
import com.ecommercemicroservices.client.ProductClient;
import com.ecommercemicroservices.dto.CartDto;
import com.ecommercemicroservices.dto.PaymentDto;
import com.ecommercemicroservices.dto.PaymentRequest;
import com.ecommercemicroservices.dto.ProductDto;
import com.ecommercemicroservices.model.Order;
import com.ecommercemicroservices.model.OrderItem;
import com.ecommercemicroservices.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartClient cartClient;
    private final ProductClient productClient;
    private final PaymentClient paymentClient;

    public OrderService(OrderRepository orderRepository, CartClient cartClient, ProductClient productClient, PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.cartClient = cartClient;
        this.productClient = productClient;
        this.paymentClient = paymentClient;
    }

    public Order createOrder(String userId) {
        CartDto cart = cartClient.getCart(userId);
        if (cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setStatus("PENDING");
        order.setItems(cart.getItems().stream().map(item -> {
            ProductDto product = productClient.getProduct(item.getProductId());
            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(item.getProductId());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setPrice(product.getPrice());
            return orderItem;
        }).collect(Collectors.toList()));

        order.setTotal(order.getItems().stream().mapToDouble(i -> i.getPrice() * i.getQuantity()).sum());

        order = orderRepository.save(order);

        Map<String, String> payRequest = new HashMap<>();
        payRequest.put("orderId", order.getId());
        payRequest.put("amount", String.valueOf(order.getTotal()));
        PaymentDto initiatePayment = paymentClient.initiateQr(payRequest);

        order.setStatus("PAYMENT_PENDING");
        order.setQrImageUrl(initiatePayment.getQrImageUrl());  // Optional: store or return
        orderRepository.save(order);

        // Process payment
        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setOrderId(order.getId());
        paymentRequest.setAmount(order.getTotal());
        PaymentDto payment = paymentClient.processPayment(paymentRequest);

        if ("SUCCESS".equals(payment.getStatus())) {
            // Reduce stock
            order.getItems().forEach(item -> productClient.reduceStock(item.getProductId(), item.getQuantity()));
            order.setStatus("PAID");
        } else {
            order.setStatus("FAILED");
        }

        order = orderRepository.save(order);

        // Clear cart if success
        if ("PAID".equals(order.getStatus())) {
            cart.getItems().clear();
        }

        return order;
    }

    public List<Order> getOrdersByUserId(String userId) {
        return orderRepository.findByUserId(userId);
    }

    public Order getOrderById(String id) {
        return orderRepository.findById(id).orElseThrow(() -> new RuntimeException("Order not found"));
    }
}