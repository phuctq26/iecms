package com.iecms.controller.manager;

import com.iecms.dto.OrderLogEntry;
import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.entity.User;
import com.iecms.repository.PORepository;
import com.iecms.repository.SORepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * OrderLogController — /manager/logs/orders
 *
 * Aggregates PurchaseOrder and SalesOrder records into a unified
 * "Order Log" audit view. No separate OrderLog entity is needed;
 * data is sourced directly from existing PO/SO tables.
 *
 * Filters supported:
 *   - startDate / endDate (createdAt range)
 *   - ticketCode (PO or SO code partial match)
 *   - action     (created-in, created-out, approved, completed-in,
 *                 completed-out, cancelled, pending)
 *   - actor      (email of createdBy / approvedBy / pickedBy / receivedBy)
 */
@Controller
@RequestMapping("/manager/logs/orders")
@RequiredArgsConstructor
public class OrderLogController {

    private final PORepository poRepository;
    private final SORepository soRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ─────────────────────────────────────────────────────────────────────────
    // GET /manager/logs/orders
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping
    @Transactional(readOnly = true)
    public String showOrderLogPage(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String ticketCode,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size,
            Model model) {

        // ── 1. Date range defaults (current month) ────────────────────────────
        LocalDate today = LocalDate.now();
        String defaultStart = today.withDayOfMonth(1).toString();
        String defaultEnd   = today.withDayOfMonth(today.lengthOfMonth()).toString();

        if (startDate == null || startDate.isBlank()) startDate = defaultStart;
        if (endDate   == null || endDate.isBlank())   endDate   = defaultEnd;

        LocalDateTime startDt, endDt;
        try {
            startDt = LocalDate.parse(startDate).atStartOfDay();
            endDt   = LocalDate.parse(endDate).atTime(23, 59, 59, 999_999_999);
        } catch (Exception e) {
            startDt = LocalDate.parse(defaultStart).atStartOfDay();
            endDt   = LocalDate.parse(defaultEnd).atTime(23, 59, 59, 999_999_999);
            startDate = defaultStart;
            endDate   = defaultEnd;
        }

        // ── 2. Determine which order type(s) to query based on action filter ──
        boolean includePO = true;
        boolean includeSO = true;
        String poAction   = action;
        String soAction   = action;

        if (action != null && !action.isBlank()) {
            switch (action) {
                case "created-in":
                case "completed-in":
                    includeSO = false;   // PO-only actions
                    break;
                case "created-out":
                case "completed-out":
                    includePO = false;   // SO-only actions
                    break;
                // "approved", "cancelled", "pending", "updated" → query both
                default:
                    break;
            }
        }

        // ── 3. Pagination — merge PO+SO then slice ────────────────────────────
        // We load everything for the period, convert to DTOs, sort, then page.
        // For large datasets a dedicated view/union query would be better, but
        // for typical WMS volumes this is fast enough.

        List<OrderLogEntry> allEntries = new ArrayList<>();

        if (includePO) {
            Pageable allPO = PageRequest.of(0, Integer.MAX_VALUE,
                    Sort.by("createdAt").descending());
            poRepository.searchForOrderLog(
                    startDt, endDt,
                    blankToNull(ticketCode),
                    blankToNull(poAction),
                    blankToNull(actor),
                    allPO
            ).forEach(po -> allEntries.add(toPoEntry(po)));
        }

        if (includeSO) {
            Pageable allSO = PageRequest.of(0, Integer.MAX_VALUE,
                    Sort.by("createdAt").descending());
            soRepository.searchForOrderLog(
                    startDt, endDt,
                    blankToNull(ticketCode),
                    blankToNull(soAction),
                    blankToNull(actor),
                    allSO
            ).forEach(so -> allEntries.add(toSoEntry(so)));
        }

        // Sort merged list by timestamp DESC
        allEntries.sort(Comparator.comparing(OrderLogEntry::getTimestamp).reversed());

        // Manual pagination
        long totalElements = allEntries.size();
        int totalPages     = (int) Math.ceil((double) totalElements / size);
        int validPage      = Math.max(1, Math.min(page, Math.max(1, totalPages)));
        int fromIdx        = (validPage - 1) * size;
        int toIdx          = (int) Math.min(fromIdx + size, totalElements);
        List<OrderLogEntry> pageContent =
                (totalElements == 0) ? Collections.emptyList()
                                     : allEntries.subList(fromIdx, toIdx);

        // ── 4. KPI counters (full period, no action/actor filter) ─────────────
        long totalActions   = 0;
        long pendingCount   = 0;
        long completedCount = 0;
        long anomalyCount   = 0;

        for (List<Object[]> rows : Arrays.asList(
                poRepository.countByStatusInPeriod(startDt, endDt),
                soRepository.countByStatusInPeriod(startDt, endDt))) {
            for (Object[] row : rows) {
                String statusName = row[0].toString();
                long cnt = ((Number) row[1]).longValue();
                totalActions += cnt;

                // PENDING (both PO+SO)
                if ("PENDING".equals(statusName)) pendingCount += cnt;

                // COMPLETED (both PO+SO)
                if ("COMPLETED".equals(statusName)) completedCount += cnt;

                // Anomalies: PO→REJECTED, SO→CANCELLED or EXCEPTION
                if ("REJECTED".equals(statusName)
                        || "CANCELLED".equals(statusName)
                        || "EXCEPTION".equals(statusName)) {
                    anomalyCount += cnt;
                }
            }
        }

        // ── 5. Preset highlight strings ───────────────────────────────────────
        String todayStr     = today.toString();
        String yesterdayStr = today.minusDays(1).toString();
        LocalDate monday    = today.with(java.time.DayOfWeek.MONDAY);
        LocalDate sunday    = monday.plusDays(6);

        model.addAttribute("presetToday",          todayStr + "|" + todayStr);
        model.addAttribute("presetYesterday",       yesterdayStr + "|" + yesterdayStr);
        model.addAttribute("presetThisWeekStart",  monday.toString());
        model.addAttribute("presetThisWeekEnd",    sunday.toString());
        model.addAttribute("presetThisMonthStart", defaultStart);
        model.addAttribute("presetThisMonthEnd",   defaultEnd);
        LocalDate firstOfLastMonth = today.withDayOfMonth(1).minusMonths(1);
        model.addAttribute("presetLastMonthStart", firstOfLastMonth.toString());
        model.addAttribute("presetLastMonthEnd",
                firstOfLastMonth.withDayOfMonth(firstOfLastMonth.lengthOfMonth()).toString());

        // ── 6. Actor dropdown ─────────────────────────────────────────────────
        List<User> actors = userRepository.findAllWithRole();
        model.addAttribute("actors", actors);

        // ── 7. Bind to view model ─────────────────────────────────────────────
        model.addAttribute("logs",          pageContent);
        model.addAttribute("currentPage",   validPage);
        model.addAttribute("totalPages",    totalPages);
        model.addAttribute("totalElements", totalElements);
        model.addAttribute("pageSize",      size);

        model.addAttribute("startDate",  startDate);
        model.addAttribute("endDate",    endDate);
        model.addAttribute("ticketCode", ticketCode);
        model.addAttribute("action",     action);
        model.addAttribute("actor",      actor);

        model.addAttribute("kpiTotal",     totalActions);
        model.addAttribute("kpiPending",   pendingCount);
        model.addAttribute("kpiDone",      completedCount);
        model.addAttribute("kpiAnomaly",   anomalyCount);

        model.addAttribute("activePage", "manager-log-orders");

        return "manager/manager_log_orders";
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Mapping helpers: PurchaseOrder → OrderLogEntry
    // ─────────────────────────────────────────────────────────────────────────
    private OrderLogEntry toPoEntry(PurchaseOrder po) {
        String action  = mapPoAction(po.getStatus());
        String rawStatus = po.getStatus().name();

        // Actor = most relevant person for current status
        User actor = switch (po.getStatus()) {
            case APPROVED, RECEIVING, COMPLETED -> po.getReceivedBy() != null ? po.getReceivedBy()
                    : (po.getApprovedBy() != null ? po.getApprovedBy() : po.getCreatedBy());
            case REJECTED -> po.getApprovedBy() != null ? po.getApprovedBy() : po.getCreatedBy();
            default -> po.getCreatedBy();
        };

        return OrderLogEntry.builder()
                .ticketCode(po.getCode())
                .type("PO")
                .action(action)
                .rawStatus(rawStatus)
                .itemSummary("NCC: " + (po.getSupplier() != null ? po.getSupplier().getName() : "N/A"))
                .skuCount(0)       // SKU count loaded lazily — not needed for list view
                .actorName(resolveDisplayName(actor))
                .actorRole(resolveRole(actor))
                .reason(po.getRejectReason())
                .timestamp(po.getCreatedAt())
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Mapping helpers: SalesOrder → OrderLogEntry
    // ─────────────────────────────────────────────────────────────────────────
    private OrderLogEntry toSoEntry(SalesOrder so) {
        String action    = mapSoAction(so.getStatus());
        String rawStatus = so.getStatus().name();

        User actor = switch (so.getStatus()) {
            case APPROVED, PICKING, PICKED, COMPLETED -> so.getPickedBy() != null ? so.getPickedBy()
                    : (so.getApprovedBy() != null ? so.getApprovedBy() : so.getCreatedBy());
            case CANCELLED, EXCEPTION -> so.getApprovedBy() != null ? so.getApprovedBy() : so.getCreatedBy();
            default -> so.getCreatedBy();
        };

        return OrderLogEntry.builder()
                .ticketCode(so.getCode())
                .type("SO")
                .action(action)
                .rawStatus(rawStatus)
                .itemSummary("Đối tác: " + (so.getPartner() != null ? so.getPartner().getName() : "N/A"))
                .skuCount(0)
                .actorName(resolveDisplayName(actor))
                .actorRole(resolveRole(actor))
                .reason(so.getCancelReason())
                .timestamp(so.getCreatedAt())
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Status → action label mappings
    // ─────────────────────────────────────────────────────────────────────────
    private String mapPoAction(PurchaseOrder.PoStatus status) {
        return switch (status) {
            case PENDING   -> "created-in";
            case APPROVED  -> "approved";
            case RECEIVING -> "approved";
            case COMPLETED -> "completed-in";
            case REJECTED  -> "cancelled";
        };
    }

    private String mapSoAction(SalesOrder.SoStatus status) {
        return switch (status) {
            case PENDING   -> "created-out";
            case APPROVED,
                 PICKING,
                 PICKED    -> "approved";
            case COMPLETED -> "completed-out";
            case CANCELLED,
                 EXCEPTION -> "cancelled";
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Utility helpers
    // ─────────────────────────────────────────────────────────────────────────
    private String resolveDisplayName(User u) {
        if (u == null) return "Hệ thống";
        return (u.getFullName() != null && !u.getFullName().isBlank())
                ? u.getFullName() : u.getEmail();
    }

    private String resolveRole(User u) {
        if (u == null) return "System";
        if (u.getRole() == null) return "Staff";
        return switch (u.getRole().getName().toUpperCase()) {
            case "MANAGER"     -> "Manager";
            case "COORDINATOR" -> "Coordinator";
            case "STAFF"       -> "Staff";
            default            -> u.getRole().getName();
        };
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
