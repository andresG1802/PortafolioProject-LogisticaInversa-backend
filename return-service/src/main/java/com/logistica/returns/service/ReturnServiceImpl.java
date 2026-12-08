package com.logistica.returns.service;

import com.logistica.returns.dto.*;
import com.logistica.returns.exception.InvalidReturnStatusException;
import com.logistica.returns.exception.ReturnNotFoundException;
import com.logistica.returns.model.ReturnItem;
import com.logistica.returns.model.ReturnRequest;
import com.logistica.returns.model.enums.ItemCondition;
import com.logistica.returns.model.enums.ReturnStatus;
import com.logistica.returns.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReturnServiceImpl implements ReturnService {

    private final ReturnRequestRepository returnRepository;

    @Override
    @Transactional
    public ReturnResponse createReturn(CreateReturnRequest request) {
        ReturnRequest returnRequest = ReturnRequest.builder()
                .orderId(request.getOrderId())
                .orderNumber(request.getOrderNumber())
                .customerId(request.getCustomerId())
                .customerEmail(request.getCustomerEmail())
                .customerName(request.getCustomerName())
                .reason(request.getReason())
                .reasonDescription(request.getReasonDescription())
                .returnType(request.getReturnType())
                .status(ReturnStatus.PENDING)
                .build();

        List<ReturnItem> items = request.getItems().stream()
                .map(itemReq -> ReturnItem.builder()
                        .returnRequest(returnRequest)
                        .productId(itemReq.getProductId())
                        .productName(itemReq.getProductName())
                        .sku(itemReq.getSku())
                        .quantity(itemReq.getQuantity())
                        .unitPrice(itemReq.getUnitPrice())
                        .reportedCondition(itemReq.getReportedCondition() != null
                                ? ItemCondition.valueOf(itemReq.getReportedCondition())
                                : null)
                        .build())
                .toList();

        returnRequest.getItems().addAll(items);

        ReturnRequest saved = returnRepository.save(returnRequest);
        log.info("Return request created: {}", saved.getReturnNumber());
        return toResponse(saved);
    }

    @Override
    public ReturnResponse getReturnById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public ReturnResponse getReturnByNumber(String returnNumber) {
        ReturnRequest r = returnRepository.findByReturnNumber(returnNumber)
                .orElseThrow(() -> new ReturnNotFoundException("Return not found: " + returnNumber));
        return toResponse(r);
    }

    @Override
    public Page<ReturnResponse> getReturnsByCustomer(String customerId, ReturnStatus status, Pageable pageable) {
        Page<ReturnRequest> page = status != null
                ? returnRepository.findByCustomerIdAndStatus(customerId, status, pageable)
                : returnRepository.findByCustomerId(customerId, pageable);
        return page.map(this::toResponse);
    }

    @Override
    public Page<ReturnResponse> getAllReturns(Pageable pageable) {
        return returnRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public ReturnResponse updateStatus(UUID id, StatusUpdateRequest request) {
        ReturnRequest returnRequest = findOrThrow(id);

        validateStatusTransition(returnRequest.getStatus(), request.getStatus());

        returnRequest.setStatus(request.getStatus());

        if (request.getAdminNotes() != null) returnRequest.setAdminNotes(request.getAdminNotes());
        if (request.getTrackingNumber() != null) returnRequest.setTrackingNumber(request.getTrackingNumber());
        if (request.getCarrierName() != null) returnRequest.setCarrierName(request.getCarrierName());
        if (request.getRefundAmount() != null) returnRequest.setRefundAmount(request.getRefundAmount());
        if (request.getRefundTransactionId() != null) returnRequest.setRefundTransactionId(request.getRefundTransactionId());

        setStatusTimestamp(returnRequest, request.getStatus());

        ReturnRequest updated = returnRepository.save(returnRequest);
        log.info("Return {} status updated to {}", updated.getReturnNumber(), updated.getStatus());
        return toResponse(updated);
    }

    @Override
    @Transactional
    public ReturnResponse cancelReturn(UUID id, String customerEmail) {
        ReturnRequest returnRequest = findOrThrow(id);

        // El controller recibe X-User-Name (el email, subject del JWT), no el id del usuario.
        if (!returnRequest.getCustomerEmail().equalsIgnoreCase(customerEmail)) {
            throw new InvalidReturnStatusException("Not authorized to cancel this return");
        }

        if (returnRequest.getStatus() != ReturnStatus.PENDING
                && returnRequest.getStatus() != ReturnStatus.APPROVED) {
            throw new InvalidReturnStatusException(
                    "Cannot cancel return in status: " + returnRequest.getStatus());
        }

        returnRequest.setStatus(ReturnStatus.CANCELLED);
        return toResponse(returnRepository.save(returnRequest));
    }

    private ReturnRequest findOrThrow(UUID id) {
        return returnRepository.findById(id)
                .orElseThrow(() -> new ReturnNotFoundException("Return not found: " + id));
    }

    private void validateStatusTransition(ReturnStatus current, ReturnStatus next) {
        boolean valid = switch (current) {
            case PENDING -> next == ReturnStatus.APPROVED || next == ReturnStatus.REJECTED || next == ReturnStatus.CANCELLED;
            case APPROVED -> next == ReturnStatus.LABEL_GENERATED || next == ReturnStatus.CANCELLED;
            case LABEL_GENERATED -> next == ReturnStatus.SHIPPED;
            case SHIPPED -> next == ReturnStatus.RECEIVED;
            // La inspeccion puede rechazar directamente (warehouse-service envia REJECTED desde RECEIVED).
            case RECEIVED -> next == ReturnStatus.INSPECTED || next == ReturnStatus.REJECTED;
            case INSPECTED -> next == ReturnStatus.REFUND_PROCESSING || next == ReturnStatus.REJECTED;
            case REFUND_PROCESSING -> next == ReturnStatus.COMPLETED;
            default -> false;
        };

        if (!valid) {
            throw new InvalidReturnStatusException(
                    "Invalid transition from " + current + " to " + next);
        }
    }

    private void setStatusTimestamp(ReturnRequest r, ReturnStatus status) {
        LocalDateTime now = LocalDateTime.now();
        switch (status) {
            case SHIPPED -> r.setShippedAt(now);
            case RECEIVED -> r.setReceivedAt(now);
            case INSPECTED -> r.setInspectedAt(now);
            case COMPLETED -> r.setCompletedAt(now);
            default -> { }
        }
    }

    private ReturnResponse toResponse(ReturnRequest r) {
        List<ReturnItemResponse> itemResponses = r.getItems().stream()
                .map(item -> ReturnItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .sku(item.getSku())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .reportedCondition(item.getReportedCondition() != null ? item.getReportedCondition().name() : null)
                        .inspectedCondition(item.getInspectedCondition() != null ? item.getInspectedCondition().name() : null)
                        .inspectionNotes(item.getInspectionNotes())
                        .build())
                .toList();

        return ReturnResponse.builder()
                .id(r.getId())
                .returnNumber(r.getReturnNumber())
                .orderId(r.getOrderId())
                .orderNumber(r.getOrderNumber())
                .customerId(r.getCustomerId())
                .customerEmail(r.getCustomerEmail())
                .customerName(r.getCustomerName())
                .items(itemResponses)
                .status(r.getStatus().name())
                .reason(r.getReason().name())
                .reasonDescription(r.getReasonDescription())
                .returnType(r.getReturnType().name())
                .shippingLabelUrl(r.getShippingLabelUrl())
                .trackingNumber(r.getTrackingNumber())
                .carrierName(r.getCarrierName())
                .refundAmount(r.getRefundAmount())
                .refundTransactionId(r.getRefundTransactionId())
                .adminNotes(r.getAdminNotes())
                .shippedAt(r.getShippedAt())
                .receivedAt(r.getReceivedAt())
                .inspectedAt(r.getInspectedAt())
                .completedAt(r.getCompletedAt())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
