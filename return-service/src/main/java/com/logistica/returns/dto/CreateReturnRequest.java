package com.logistica.returns.dto;

import com.logistica.returns.model.enums.ReturnReason;
import com.logistica.returns.model.enums.ReturnType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateReturnRequest {

    @NotBlank
    private String orderId;

    @NotBlank
    private String orderNumber;

    @NotBlank
    private String customerId;

    @NotBlank
    @Email
    private String customerEmail;

    private String customerName;

    @NotNull
    private ReturnReason reason;

    private String reasonDescription;

    @NotNull
    private ReturnType returnType;

    @NotEmpty
    @Valid
    private List<ReturnItemRequest> items;
}
