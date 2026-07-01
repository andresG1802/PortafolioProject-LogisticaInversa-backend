package com.logistica.warehouse.service;

import com.logistica.warehouse.dto.InspectionRequest;
import com.logistica.warehouse.dto.ReceiveReturnRequest;
import com.logistica.warehouse.dto.WarehouseReturnResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface WarehouseService {
    WarehouseReturnResponse receiveReturn(ReceiveReturnRequest request);
    WarehouseReturnResponse inspectReturn(UUID id, InspectionRequest request);
    WarehouseReturnResponse getById(UUID id);
    WarehouseReturnResponse getByReturnId(String returnId);
    Page<WarehouseReturnResponse> getAll(Pageable pageable);
}
