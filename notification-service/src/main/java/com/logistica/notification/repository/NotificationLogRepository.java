package com.logistica.notification.repository;

import com.logistica.notification.model.NotificationLog;
import com.logistica.notification.model.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {
    List<NotificationLog> findByRecipient(String recipient);
    List<NotificationLog> findByReferenceId(String referenceId);
    Page<NotificationLog> findByStatus(NotificationStatus status, Pageable pageable);
}
