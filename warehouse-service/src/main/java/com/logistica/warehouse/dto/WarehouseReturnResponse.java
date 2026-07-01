package com.logistica.warehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseReturnResponse {
    private UUID id;
    private String returnId;
    private String returnNumber;
    private String trackingNumber;
    private String warehouseLocation;
    private String receivedBy;
    private String status;
    private String inspectionResult;
    private String inspectionNotes;
    private String inspectedBy;
    private BigDecimal approvedRefundAmount;
    private Boolean restockable;
    private LocalDateTime receivedAt;
    private LocalDateTime inspectedAt;
    private LocalDateTime updatedAt;
}
