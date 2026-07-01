package com.logistica.returns.model;

import com.logistica.returns.model.enums.ItemCondition;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "return_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "return_request_id", nullable = false)
    private ReturnRequest returnRequest;

    @Column(nullable = false)
    private String productId;

    @Column(nullable = false)
    private String productName;

    private String sku;

    @Column(nullable = false)
    private Integer quantity;

    @Column(precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Enumerated(EnumType.STRING)
    private ItemCondition reportedCondition;

    @Enumerated(EnumType.STRING)
    private ItemCondition inspectedCondition;

    @Column(columnDefinition = "TEXT")
    private String inspectionNotes;
}
