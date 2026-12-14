package com.ittracker.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "IT_REQUESTS")
@Getter
@Setter
public class ITRequest {

    @Id
    @GeneratedValue(
        strategy = GenerationType.SEQUENCE,
        generator = "it_request_generator"
    )
    @SequenceGenerator(
        name = "it_request_generator",
        sequenceName = "IT_REQUEST_NO_SEQ",
        allocationSize = 1
    )
    @Column(name = "REQUEST_NO")
    private Long requestNo;

    @Column(name = "FACTORY")
    private String factory;

    @Column(name = "ITEM")
    private String item;

    @Column(name = "REQUEST_TYPE")
    private String requestType;

    @Column(name = "CATEGORY")
    private String category;

    @Column(name = "DEPARTMENT")
    private String department;

    @Column(name = "REQUESTER")
    private String requester;

    @Column(name = "PIC")
    private String pic;

    @Column(name = "REQUEST_DATE")
    private LocalDate requestDate;

    @Column(name = "ITEM_DESCRIPTION")
    private String itemDescription;

    @Column(name = "QUANTITY")
    private BigDecimal quantity;

    @Column(name = "CURRENCY_CODE")
    private String currencyCode;

    @Column(name = "ESTIMATED_COST")
    private BigDecimal estimatedCost;

    @Column(name = "ACTUAL_COST")
    private BigDecimal actualCost;

    @Column(name = "BPM_NUMBER")
    private String bpmNumber;

    @Column(name = "BPM_STATUS")
    private String bpmStatus;

    @Column(name = "PO_NUMBER")
    private String poNumber;

    @Column(name = "VENDOR")
    private String vendor;

    @Column(name = "PROCUREMENT_STATUS")
    private String procurementStatus;

    @Column(name = "PROJECT_STATUS")
    private String projectStatus;

    @Column(name = "EXPECTED_DELIVERY_DATE")
    private LocalDate expectedDeliveryDate;

    @Column(name = "ACTUAL_DELIVERY_DATE")
    private LocalDate actualDeliveryDate;

    @Column(name = "ACCEPTANCE_STATUS")
    private String acceptanceStatus;

    @Column(name = "EXPECTED_COMPLETION_DATE")
    private LocalDate expectedCompletionDate;

    @Column(name = "ACTUAL_COMPLETION_DATE")
    private LocalDate actualCompletionDate;

    @Column(name = "PENDING_ACTION")
    private String pendingAction;

    @Column(name = "REMARKS")
    private String remarks;

    @Version
    @Column(name = "VERSION_NO")
    private Long versionNo;

    @Column(name = "CREATED_AT", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}