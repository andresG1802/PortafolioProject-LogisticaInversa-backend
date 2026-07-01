package com.logistica.notification.controller;

import com.logistica.notification.dto.NotificationRequest;
import com.logistica.notification.dto.NotificationResponse;
import com.logistica.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping("/send")
    public ResponseEntity<NotificationResponse> send(@Valid @RequestBody NotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationService.sendReturnStatusNotification(request));
    }

    @GetMapping("/reference/{referenceId}")
    public ResponseEntity<List<NotificationResponse>> getByReference(@PathVariable String referenceId) {
        return ResponseEntity.ok(notificationService.getNotificationsByReference(referenceId));
    }
}
