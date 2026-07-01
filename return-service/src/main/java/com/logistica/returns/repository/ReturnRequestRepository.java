package com.logistica.returns.repository;

import com.logistica.returns.model.ReturnRequest;
import com.logistica.returns.model.enums.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, UUID> {
    Page<ReturnRequest> findByCustomerId(String customerId, Pageable pageable);
    List<ReturnRequest> findByStatus(ReturnStatus status);
    Optional<ReturnRequest> findByReturnNumber(String returnNumber);
    Page<ReturnRequest> findByCustomerIdAndStatus(String customerId, ReturnStatus status, Pageable pageable);
    boolean existsByOrderIdAndCustomerId(String orderId, String customerId);
}
