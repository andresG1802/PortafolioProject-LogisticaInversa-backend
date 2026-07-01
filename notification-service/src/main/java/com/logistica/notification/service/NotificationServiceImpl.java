package com.logistica.notification.service;

import com.logistica.notification.dto.NotificationRequest;
import com.logistica.notification.dto.NotificationResponse;
import com.logistica.notification.model.NotificationLog;
import com.logistica.notification.model.NotificationStatus;
import com.logistica.notification.model.NotificationType;
import com.logistica.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationLogRepository logRepository;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@logistica.com}")
    private String fromEmail;

    @Override
    public NotificationResponse sendReturnStatusNotification(NotificationRequest request) {
        NotificationLog notifLog = NotificationLog.builder()
                .recipient(request.getRecipientEmail())
                .subject(request.getSubject())
                .body(buildEmailBody(request))
                .type(NotificationType.EMAIL)
                .status(NotificationStatus.PENDING)
                .referenceId(request.getReferenceId())
                .build();

        try {
            sendEmail(request.getRecipientEmail(), request.getSubject(), notifLog.getBody());
            notifLog.setStatus(NotificationStatus.SENT);
            log.info("Notification sent to {} for return {}", request.getRecipientEmail(), request.getReferenceId());
        } catch (Exception e) {
            notifLog.setStatus(NotificationStatus.FAILED);
            notifLog.setErrorMessage(e.getMessage());
            log.error("Failed to send notification to {}: {}", request.getRecipientEmail(), e.getMessage());
        }

        notifLog = logRepository.save(notifLog);
        return toResponse(notifLog);
    }

    @Override
    public List<NotificationResponse> getNotificationsByReference(String referenceId) {
        return logRepository.findByReferenceId(referenceId).stream()
                .map(this::toResponse)
                .toList();
    }

    private void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    private String buildEmailBody(NotificationRequest request) {
        if (request.getBody() != null && !request.getBody().isBlank()) {
            return request.getBody();
        }
        return String.format("""
                Estimado/a %s,

                Le informamos que su solicitud de devolución %s ha actualizado su estado a: %s

                Puede consultar el estado de su devolución en nuestra plataforma.

                Gracias por su confianza.

                Equipo de Logística Inversa
                """,
                request.getCustomerName() != null ? request.getCustomerName() : "cliente",
                request.getReturnNumber() != null ? request.getReturnNumber() : "",
                request.getReturnStatus() != null ? request.getReturnStatus() : "");
    }

    private NotificationResponse toResponse(NotificationLog log) {
        return NotificationResponse.builder()
                .id(log.getId())
                .recipient(log.getRecipient())
                .subject(log.getSubject())
                .status(log.getStatus().name())
                .referenceId(log.getReferenceId())
                .sentAt(log.getSentAt())
                .build();
    }
}
