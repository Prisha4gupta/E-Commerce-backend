package com.example.payment.controller;

import com.example.payment.dto.PaymentCreateRequest;
import com.example.payment.dto.PaymentCreateResponse;
import com.example.payment.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final WebhookService webhookService;

    @PostMapping("/create")
    public ResponseEntity<PaymentCreateResponse> createPayment(@RequestBody PaymentCreateRequest request) {
        log.info("Received payment request for order: {}, amount: {}", request.getOrderId(), request.getAmount());

        // Generate payment ID
        String paymentId = "pay_" + UUID.randomUUID().toString().substring(0, 8);

        // Schedule async webhook after 3 seconds
        webhookService.sendWebhookAfterDelay(request.getCallbackUrl(), request.getOrderId(), paymentId);

        // Return immediate response
        PaymentCreateResponse response = new PaymentCreateResponse(
                paymentId,
                request.getOrderId(),
                request.getAmount(),
                "PENDING");

        log.info("Payment created: {}, will process asynchronously", paymentId);
        return ResponseEntity.ok(response);
    }
}
