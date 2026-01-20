package com.example.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentWebhookRequest {
    private String orderId;
    private String paymentId; // Optional - may not be present for mock service
    private String status; // SUCCESS or FAILED
}
