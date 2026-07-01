package com.logistica.warehouse.dto;

import com.logistica.warehouse.model.enums.InspectionResult;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InspectionRequest {

    @NotNull
    private InspectionResult inspectionResult;

    @NotBlank
    private String inspectionNotes;

    private String inspectedBy;

    private BigDecimal approvedRefundAmount;

    private Boolean restockable;
}
