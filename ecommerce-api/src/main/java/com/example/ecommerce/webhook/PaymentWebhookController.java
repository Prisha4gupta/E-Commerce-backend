package com.example.ecommerce.webhook;

import com.example.ecommerce.dto.MessageResponse;
import com.example.ecommerce.dto.PaymentWebhookRequest;
import com.example.ecommerce.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookController {

    private final PaymentService paymentService;

    @PostMapping("/payment")
    public ResponseEntity<MessageResponse> handlePaymentWebhook(@RequestBody PaymentWebhookRequest request) {
        log.info("Received payment webhook: orderId={}, status={}", request.getOrderId(), request.getStatus());
        paymentService.handlePaymentWebhook(request);
        return ResponseEntity.ok(new MessageResponse("Webhook processed successfully"));
    }
}
