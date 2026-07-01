package com.logistica.returns.model;

import com.logistica.returns.model.enums.ReturnReason;
import com.logistica.returns.model.enums.ReturnStatus;
import com.logistica.returns.model.enums.ReturnType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "return_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String returnNumber;

    @Column(nullable = false)
    private String orderId;

    @Column(nullable = false)
    private String orderNumber;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String customerEmail;

    private String customerName;

    @OneToMany(mappedBy = "returnRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ReturnItem> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReturnStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReturnReason reason;

    @Column(columnDefinition = "TEXT")
    private String reasonDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReturnType returnType;

    private String shippingLabelUrl;

    private String trackingNumber;

    private String carrierName;

    @Column(precision = 10, scale = 2)
    private BigDecimal refundAmount;

    private String refundTransactionId;

    @Column(columnDefinition = "TEXT")
    private String adminNotes;

    private LocalDateTime shippedAt;

    private LocalDateTime receivedAt;

    private LocalDateTime inspectedAt;

    private LocalDateTime completedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @PrePersist
    public void generateReturnNumber() {
        if (this.returnNumber == null) {
            this.returnNumber = "RET-" + System.currentTimeMillis();
        }
    }
}
