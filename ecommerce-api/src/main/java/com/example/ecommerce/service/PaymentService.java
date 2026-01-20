package com.example.ecommerce.service;

import com.example.ecommerce.dto.PaymentRequest;
import com.example.ecommerce.dto.PaymentWebhookRequest;
import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.Payment;
import com.example.ecommerce.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderService orderService;
    private final RestTemplate restTemplate;

    @Value("${payment.service.url}")
    private String paymentServiceUrl;

    @Value("${payment.webhook.url}")
    private String webhookUrl;

    @Transactional
    public Payment createPayment(PaymentRequest request) {
        // Validate order exists
        Order order = orderService.getOrderEntityById(request.getOrderId());

        // Validate order status
        if (!"CREATED".equals(order.getStatus())) {
            throw new BadRequestException("Order not in CREATED status. Current status: " + order.getStatus());
        }

        // Check if payment already exists for this order
        if (paymentRepository.findByOrderId(request.getOrderId()).isPresent()) {
            throw new BadRequestException("Payment already exists for this order");
        }

        // Create payment record
        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setAmount(request.getAmount());
        payment.setStatus("PENDING");
        payment.setCreatedAt(Instant.now());
        payment = paymentRepository.save(payment);

        // Call mock payment service
        try {
            Map<String, Object> paymentPayload = new HashMap<>();
            paymentPayload.put("orderId", request.getOrderId());
            paymentPayload.put("amount", request.getAmount());
            paymentPayload.put("callbackUrl", webhookUrl);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(paymentPayload, headers);

            restTemplate.postForEntity(
                    paymentServiceUrl + "/payments/create",
                    entity,
                    Map.class);
            log.info("Payment request sent to mock payment service for order: {}", request.getOrderId());
        } catch (Exception e) {
            log.error("Failed to call payment service: {}", e.getMessage());
            // Update payment status to FAILED if mock service is unreachable
            payment.setStatus("FAILED");
            paymentRepository.save(payment);
            orderService.updateOrderStatus(request.getOrderId(), "FAILED");
        }

        return payment;
    }

    @Transactional
    public void handlePaymentWebhook(PaymentWebhookRequest request) {
        log.info("Received payment webhook for order: {}, status: {}", request.getOrderId(), request.getStatus());

        // Find payment by orderId
        Payment payment = paymentRepository.findByOrderId(request.getOrderId())
                .orElseThrow(() -> new BadRequestException("Payment not found for order: " + request.getOrderId()));

        // Update payment status
        payment.setStatus(request.getStatus());
        if (request.getPaymentId() != null) {
            payment.setPaymentId(request.getPaymentId());
        }
        paymentRepository.save(payment);

        // Update order status based on payment status
        String orderStatus;
        if ("SUCCESS".equalsIgnoreCase(request.getStatus())) {
            orderStatus = "PAID";
        } else {
            orderStatus = "FAILED";
        }
        orderService.updateOrderStatus(request.getOrderId(), orderStatus);

        log.info("Updated order {} status to {}", request.getOrderId(), orderStatus);
    }
}
