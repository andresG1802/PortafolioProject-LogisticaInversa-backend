package com.logistica.returns.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnResponse {
    private UUID id;
    private String returnNumber;
    private String orderId;
    private String orderNumber;
    private String customerId;
    private String customerEmail;
    private String customerName;
    private List<ReturnItemResponse> items;
    private String status;
    private String reason;
    private String reasonDescription;
    private String returnType;
    private String shippingLabelUrl;
    private String trackingNumber;
    private String carrierName;
    private BigDecimal refundAmount;
    private String refundTransactionId;
    private String adminNotes;
    private LocalDateTime shippedAt;
    private LocalDateTime receivedAt;
    private LocalDateTime inspectedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
