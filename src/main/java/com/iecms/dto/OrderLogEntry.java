package com.iecms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * DTO representing one row in the Order Log table.
 * Aggregates data from PurchaseOrder and SalesOrder into a unified view.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderLogEntry {

    /** Ticket code: either PO-xxxx or SO-xxxx */
    private String ticketCode;

    /** Order type: "PO" or "SO" */
    private String type;

    /**
     * Derived action/status label, mapped from PoStatus / SoStatus:
     * PO:  PENDING → created-in, APPROVED → approved, RECEIVING → approved,
     *      COMPLETED → completed-in, REJECTED → cancelled
     * SO:  PENDING → created-out, APPROVED/PICKING/PICKED → approved,
     *      COMPLETED → completed-out, CANCELLED/EXCEPTION → cancelled
     */
    private String action;

    /** Raw status string from entity (PoStatus.name() or SoStatus.name()) */
    private String rawStatus;

    /**
     * Summary of items for this order.
     * For PO: "X SKU variant · Nhà cung cấp: ..."
     * For SO: "X SKU variant · Đối tác: ..."
     */
    private String itemSummary;

    /** Number of SKU variants in this order */
    private int skuCount;

    /** Name of the person who performed the last action (fullName or email) */
    private String actorName;

    /** Role label: "Manager", "Coordinator", "Staff", "System" */
    private String actorRole;

    /**
     * Reason or note for this entry.
     * For REJECTED PO: reject reason. For CANCELLED SO: cancel reason.
     * Otherwise null/empty.
     */
    private String reason;

    /**
     * Timestamp of the order creation or last significant event.
     */
    private LocalDateTime timestamp;
}
