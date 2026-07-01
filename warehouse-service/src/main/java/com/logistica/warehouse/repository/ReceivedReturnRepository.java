package com.logistica.warehouse.repository;

import com.logistica.warehouse.model.ReceivedReturn;
import com.logistica.warehouse.model.enums.ReceivedStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReceivedReturnRepository extends JpaRepository<ReceivedReturn, UUID> {
    Optional<ReceivedReturn> findByReturnId(String returnId);
    Optional<ReceivedReturn> findByReturnNumber(String returnNumber);
    Optional<ReceivedReturn> findByTrackingNumber(String trackingNumber);
    List<ReceivedReturn> findByStatus(ReceivedStatus status);
    Page<ReceivedReturn> findAll(Pageable pageable);
}
