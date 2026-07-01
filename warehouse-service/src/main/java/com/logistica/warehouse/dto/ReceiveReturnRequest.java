package com.logistica.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReceiveReturnRequest {

    @NotBlank
    private String returnId;

    @NotBlank
    private String returnNumber;

    @NotBlank
    private String trackingNumber;

    private String warehouseLocation;

    private String receivedBy;
}
