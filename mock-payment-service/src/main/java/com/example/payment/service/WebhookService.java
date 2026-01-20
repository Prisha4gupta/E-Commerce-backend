package com.example.payment.service;

import com.example.payment.dto.WebhookPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final RestTemplate restTemplate;

    @Async
    public void sendWebhookAfterDelay(String callbackUrl, String orderId, String paymentId) {
        try {
            // Simulate payment processing time (3 seconds)
            log.info("Processing payment for order: {}. Will send webhook in 3 seconds...", orderId);
            Thread.sleep(3000);

            // Send webhook
            WebhookPayload payload = new WebhookPayload(orderId, paymentId, "SUCCESS");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<WebhookPayload> entity = new HttpEntity<>(payload, headers);

            log.info("Sending payment webhook to: {}", callbackUrl);
            restTemplate.postForEntity(callbackUrl, entity, String.class);
            log.info("Webhook sent successfully for order: {}", orderId);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Payment processing interrupted for order: {}", orderId);
        } catch (Exception e) {
            log.error("Failed to send webhook for order {}: {}", orderId, e.getMessage());
        }
    }
}
