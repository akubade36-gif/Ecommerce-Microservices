package com.ecommercemicroservices.service;

import com.ecommercemicroservices.client.OrderClient;
import com.ecommercemicroservices.model.Payment;
import com.ecommercemicroservices.repository.PaymentRepository;
import com.razorpay.QrCode;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderClient orderClient;

    @Value("${razorpay.key-id}")
    private String keyId;

    @Value("${razorpay.key-secret}")
    private String keySecret;

    public PaymentService(PaymentRepository paymentRepository, OrderClient orderClient) {
        this.paymentRepository = paymentRepository;
        this.orderClient = orderClient;
    }

    // Called by Order Service to start QR payment
    public Payment initiateQrPayment(String orderId, double amount) throws RazorpayException {
        RazorpayClient razorpay = new RazorpayClient(keyId, keySecret);

        JSONObject qrRequest = new JSONObject();
        qrRequest.put("type", "upi_qr");
        qrRequest.put("name", "Order " + orderId);
        qrRequest.put("usage", "single_use");
        qrRequest.put("fixed_amount", true);
        qrRequest.put("payment_amount", (int) (amount * 100));  // Paise
        qrRequest.put("description", "Payment for order " + orderId);

        JSONObject notes = new JSONObject();
        notes.put("order_id", orderId);
        qrRequest.put("notes", notes);

        // Optional: Expire in 30 min
        qrRequest.put("close_by", System.currentTimeMillis() / 1000 + 1800);

        QrCode qrCode = razorpay.qrCode.create(qrRequest);

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setAmount(amount);
        payment.setStatus("PENDING");
        payment.setQrCodeId(qrCode.get("id"));
        payment.setQrImageUrl(qrCode.get("image_url"));
        return paymentRepository.save(payment);
    }

    // Called from webhook
    public void confirmPaymentSuccess(String orderId, String razorpayPaymentId) {
        Optional<Payment> optPayment = paymentRepository.findByOrderId(orderId);
        if (optPayment.isPresent()) {
            Payment payment = optPayment.get();
            payment.setStatus("SUCCESS");
            payment.setRazorpayPaymentId(razorpayPaymentId);
            paymentRepository.save(payment);

            // Notify Order Service
            orderClient.confirmPaid(orderId);
        }
    }
}