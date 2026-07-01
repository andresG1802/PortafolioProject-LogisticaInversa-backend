package com.logistica.returns.dto;

import com.logistica.returns.model.enums.ReturnStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class StatusUpdateRequest {

    @NotNull
    private ReturnStatus status;

    private String adminNotes;

    private String trackingNumber;

    private String carrierName;

    private BigDecimal refundAmount;

    private String refundTransactionId;
}
