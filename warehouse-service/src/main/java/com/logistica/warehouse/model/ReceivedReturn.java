package com.logistica.warehouse.model;

import com.logistica.warehouse.model.enums.InspectionResult;
import com.logistica.warehouse.model.enums.ReceivedStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "received_returns")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReceivedReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String returnId;

    @Column(nullable = false)
    private String returnNumber;

    @Column(nullable = false)
    private String trackingNumber;

    private String warehouseLocation;

    private String receivedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReceivedStatus status;

    @Enumerated(EnumType.STRING)
    private InspectionResult inspectionResult;

    @Column(columnDefinition = "TEXT")
    private String inspectionNotes;

    private String inspectedBy;

    @Column(precision = 10, scale = 2)
    private BigDecimal approvedRefundAmount;

    private Boolean restockable;

    @CreationTimestamp
    private LocalDateTime receivedAt;

    private LocalDateTime inspectedAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
