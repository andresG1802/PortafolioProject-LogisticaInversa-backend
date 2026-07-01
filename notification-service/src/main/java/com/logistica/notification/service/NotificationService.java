package com.logistica.notification.service;

import com.logistica.notification.dto.NotificationRequest;
import com.logistica.notification.dto.NotificationResponse;

import java.util.List;

public interface NotificationService {
    NotificationResponse sendReturnStatusNotification(NotificationRequest request);
    List<NotificationResponse> getNotificationsByReference(String referenceId);
}
