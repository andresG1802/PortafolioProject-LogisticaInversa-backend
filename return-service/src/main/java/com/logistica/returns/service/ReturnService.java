package com.logistica.returns.service;

import com.logistica.returns.dto.CreateReturnRequest;
import com.logistica.returns.dto.ReturnResponse;
import com.logistica.returns.dto.StatusUpdateRequest;
import com.logistica.returns.model.enums.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ReturnService {
    ReturnResponse createReturn(CreateReturnRequest request);
    ReturnResponse getReturnById(UUID id);
    ReturnResponse getReturnByNumber(String returnNumber);
    Page<ReturnResponse> getReturnsByCustomer(String customerId, ReturnStatus status, Pageable pageable);
    Page<ReturnResponse> getAllReturns(Pageable pageable);
    ReturnResponse updateStatus(UUID id, StatusUpdateRequest request);
    ReturnResponse cancelReturn(UUID id, String customerEmail);
}
