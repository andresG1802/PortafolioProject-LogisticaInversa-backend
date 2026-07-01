package com.logistica.warehouse.service;

import com.logistica.warehouse.client.ReturnServiceClient;
import com.logistica.warehouse.dto.InspectionRequest;
import com.logistica.warehouse.dto.ReceiveReturnRequest;
import com.logistica.warehouse.dto.WarehouseReturnResponse;
import com.logistica.warehouse.exception.WarehouseException;
import com.logistica.warehouse.model.ReceivedReturn;
import com.logistica.warehouse.model.enums.InspectionResult;
import com.logistica.warehouse.model.enums.ReceivedStatus;
import com.logistica.warehouse.repository.ReceivedReturnRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WarehouseServiceImpl implements WarehouseService {

    private final ReceivedReturnRepository repository;
    private final ReturnServiceClient returnServiceClient;

    @Override
    @Transactional
    public WarehouseReturnResponse receiveReturn(ReceiveReturnRequest request) {
        if (repository.findByReturnId(request.getReturnId()).isPresent()) {
            throw new WarehouseException("Return already received: " + request.getReturnId());
        }

        ReceivedReturn received = ReceivedReturn.builder()
                .returnId(request.getReturnId())
                .returnNumber(request.getReturnNumber())
                .trackingNumber(request.getTrackingNumber())
                .warehouseLocation(request.getWarehouseLocation())
                .receivedBy(request.getReceivedBy())
                .status(ReceivedStatus.RECEIVED)
                .build();

        received = repository.save(received);

        notifyReturnService(request.getReturnId(), "RECEIVED", null, null, null);

        log.info("Return received at warehouse: {}", request.getReturnNumber());
        return toResponse(received);
    }

    @Override
    @Transactional
    public WarehouseReturnResponse inspectReturn(UUID id, InspectionRequest request) {
        ReceivedReturn received = repository.findById(id)
                .orElseThrow(() -> new WarehouseException("Received return not found: " + id));

        received.setStatus(ReceivedStatus.INSPECTION_DONE);
        received.setInspectionResult(request.getInspectionResult());
        received.setInspectionNotes(request.getInspectionNotes());
        received.setInspectedBy(request.getInspectedBy());
        received.setApprovedRefundAmount(request.getApprovedRefundAmount());
        received.setRestockable(request.getRestockable());
        received.setInspectedAt(LocalDateTime.now());

        received = repository.save(received);

        String nextStatus = mapInspectionToReturnStatus(request.getInspectionResult());
        notifyReturnService(received.getReturnId(), nextStatus,
                request.getApprovedRefundAmount() != null ? request.getApprovedRefundAmount().toString() : null,
                request.getInspectionNotes(), null);

        log.info("Return {} inspected with result: {}", received.getReturnNumber(), request.getInspectionResult());
        return toResponse(received);
    }

    @Override
    public WarehouseReturnResponse getById(UUID id) {
        ReceivedReturn r = repository.findById(id)
                .orElseThrow(() -> new WarehouseException("Not found: " + id));
        return toResponse(r);
    }

    @Override
    public WarehouseReturnResponse getByReturnId(String returnId) {
        ReceivedReturn r = repository.findByReturnId(returnId)
                .orElseThrow(() -> new WarehouseException("Return not found: " + returnId));
        return toResponse(r);
    }

    @Override
    public Page<WarehouseReturnResponse> getAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toResponse);
    }

    private void notifyReturnService(String returnId, String status, String refundAmount,
                                      String notes, String transactionId) {
        try {
            Map<String, Object> update = new HashMap<>();
            update.put("status", status);
            if (notes != null) update.put("adminNotes", notes);
            if (refundAmount != null) update.put("refundAmount", refundAmount);
            if (transactionId != null) update.put("refundTransactionId", transactionId);
            returnServiceClient.updateReturnStatus(returnId, update);
        } catch (Exception e) {
            log.error("Failed to notify return-service for return {}: {}", returnId, e.getMessage());
        }
    }

    private String mapInspectionToReturnStatus(InspectionResult result) {
        return switch (result) {
            case APPROVED_FULL_REFUND, APPROVED_PARTIAL_REFUND, APPROVED_EXCHANGE -> "INSPECTED";
            case REJECTED_NOT_ELIGIBLE, REJECTED_POLICY_VIOLATION -> "REJECTED";
        };
    }

    private WarehouseReturnResponse toResponse(ReceivedReturn r) {
        return WarehouseReturnResponse.builder()
                .id(r.getId())
                .returnId(r.getReturnId())
                .returnNumber(r.getReturnNumber())
                .trackingNumber(r.getTrackingNumber())
                .warehouseLocation(r.getWarehouseLocation())
                .receivedBy(r.getReceivedBy())
                .status(r.getStatus().name())
                .inspectionResult(r.getInspectionResult() != null ? r.getInspectionResult().name() : null)
                .inspectionNotes(r.getInspectionNotes())
                .inspectedBy(r.getInspectedBy())
                .approvedRefundAmount(r.getApprovedRefundAmount())
                .restockable(r.getRestockable())
                .receivedAt(r.getReceivedAt())
                .inspectedAt(r.getInspectedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
