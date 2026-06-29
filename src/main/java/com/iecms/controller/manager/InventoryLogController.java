package com.iecms.controller.manager;

import com.iecms.entity.InventoryLog;
import com.iecms.entity.InventoryLog.AdjustSrc;
import com.iecms.entity.InventoryLog.ChangeType;
import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.entity.InventoryCheck;
import com.iecms.entity.User;
import com.iecms.repository.InventoryLogRepository;
import com.iecms.repository.PORepository;
import com.iecms.repository.SORepository;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.UserRepository;
import com.iecms.repository.POItemRepository;
import com.iecms.entity.PurchaseOrderItem;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.time.format.DateTimeFormatter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/manager/logs/inventory")
@RequiredArgsConstructor
public class InventoryLogController {

    private final InventoryLogRepository inventoryLogRepository;
    private final PORepository poRepository;
    private final SORepository soRepository;
    private final InventoryCheckRepository inventoryCheckRepository;
    private final UserRepository userRepository;
    private final POItemRepository poItemRepository;

    @GetMapping
    public String showInventoryLogsPage(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String skuQuery,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String refCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        // 1. Tính ngày đầu/cuối tháng hiện tại để dùng làm default
        LocalDate today = LocalDate.now();
        String defaultStart = today.withDayOfMonth(1).toString();
        String defaultEnd = today.withDayOfMonth(today.lengthOfMonth()).toString();

        if (startDate == null || startDate.trim().isEmpty()) {
            startDate = defaultStart;
        }
        if (endDate == null || endDate.trim().isEmpty()) {
            endDate = defaultEnd;
        }

        LocalDateTime startDateTime;
        LocalDateTime endDateTime;
        try {
            startDateTime = LocalDate.parse(startDate).atStartOfDay();
            endDateTime = LocalDate.parse(endDate).atTime(23, 59, 59, 999999999);
        } catch (Exception e) {
            // fallback về tháng hiện tại nếu parse lỗi
            startDateTime = LocalDate.parse(defaultStart).atStartOfDay();
            endDateTime = LocalDate.parse(defaultEnd).atTime(23, 59, 59, 999999999);
            startDate = defaultStart;
            endDate = defaultEnd;
        }

        // 2. Map frontend filter types to database adjust sources
        List<AdjustSrc> adjustSrcs = new ArrayList<>();
        boolean isAdjustSrcsEmpty = true;
        if (type != null && !type.trim().isEmpty()) {
            if ("RECEIPT".equalsIgnoreCase(type)) {
                adjustSrcs.add(AdjustSrc.PO);
                isAdjustSrcsEmpty = false;
            } else if ("ISSUE".equalsIgnoreCase(type)) {
                adjustSrcs.add(AdjustSrc.SO);
                isAdjustSrcsEmpty = false;
            } else if ("ADJUST".equalsIgnoreCase(type)) {
                // Hệ thống chỉ có INVENTORY_CHECK, không dùng MANUAL
                adjustSrcs.add(AdjustSrc.INVENTORY_CHECK);
                isAdjustSrcsEmpty = false;
            }
        }

        // 3. Setup sorting and pageable (sort by creation timestamp descending)
        int validatedPage = page < 1 ? 0 : page - 1;
        Pageable pageable = PageRequest.of(validatedPage, size, Sort.by("createdAt").descending());

        // 4. Query paginated logs matching filters
        Page<InventoryLog> logPage = inventoryLogRepository.searchLogs(
                skuQuery,
                startDateTime,
                endDateTime,
                adjustSrcs,
                isAdjustSrcsEmpty,
                actor,
                refCode,
                pageable);

        // 5. Query and compute KPI summary card numbers dynamically (always fetch all
        // types for the period)
        List<Object[]> kpiData = inventoryLogRepository.getFilteredLogKpis(
                skuQuery,
                startDateTime,
                endDateTime,
                new ArrayList<>(),
                true,
                actor,
                refCode);

        long receiptCount = 0;
        long receiptSum = 0;
        long issueCount = 0;
        long issueSum = 0;
        long adjustCount = 0;
        long adjustSum = 0;

        for (Object[] row : kpiData) {
            AdjustSrc src = (AdjustSrc) row[0];
            ChangeType changeType = (ChangeType) row[1];
            long count = ((Number) row[2]).longValue();
            long sum = ((Number) row[3]).longValue();

            if (src == AdjustSrc.PO) {
                receiptCount += count;
                receiptSum += sum; // Receipts increase stock
            } else if (src == AdjustSrc.SO) {
                issueCount += count;
                issueSum += sum; // Issues decrease stock
            } else if (src == AdjustSrc.INVENTORY_CHECK || src == AdjustSrc.MANUAL) {
                adjustCount += count;
                if (changeType == ChangeType.INCREASE) {
                    adjustSum += sum;
                } else {
                    adjustSum -= sum;
                }
            }
        }

        // 6. Bind data elements to view model
        model.addAttribute("logs", logPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", logPage.getTotalPages());
        model.addAttribute("totalElements", logPage.getTotalElements());
        model.addAttribute("pageSize", size);

        // Filters state
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("skuQuery", skuQuery);
        model.addAttribute("type", type);
        model.addAttribute("actor", actor);
        model.addAttribute("refCode", refCode);

        // Truyền date range của từng preset để Thymeleaf highlight đúng nút sau khi
        // page reload
        String todayStr = today.toString();
        String yesterdayStr = today.minusDays(1).toString();

        // Thứ 2 → Chủ nhật của tuần hiện tại (Mon–Sun, không phụ thuộc ngày hôm nay)
        LocalDate monday = today.with(java.time.DayOfWeek.MONDAY);
        LocalDate sunday = monday.plusDays(6);
        String thisWeekStart = monday.toString();
        String thisWeekEnd = sunday.toString();

        // Tháng này
        String currentMonthStart = defaultStart;
        String currentMonthEnd = defaultEnd;

        // Tháng trước
        LocalDate firstOfLastMonth = today.withDayOfMonth(1).minusMonths(1);
        String lastMonthStart = firstOfLastMonth.toString();
        String lastMonthEnd = firstOfLastMonth.withDayOfMonth(firstOfLastMonth.lengthOfMonth()).toString();

        model.addAttribute("presetToday", todayStr + "|" + todayStr);
        model.addAttribute("presetYesterday", yesterdayStr + "|" + yesterdayStr);
        model.addAttribute("presetThisWeekStart", thisWeekStart);
        model.addAttribute("presetThisWeekEnd", thisWeekEnd);
        model.addAttribute("presetThisMonthStart", currentMonthStart);
        model.addAttribute("presetThisMonthEnd", currentMonthEnd);
        model.addAttribute("presetLastMonthStart", lastMonthStart);
        model.addAttribute("presetLastMonthEnd", lastMonthEnd);

        // KPI state
        model.addAttribute("receiptCount", receiptCount);
        model.addAttribute("receiptSum", receiptSum);
        model.addAttribute("issueCount", issueCount);
        model.addAttribute("issueSum", issueSum);
        model.addAttribute("adjustCount", adjustCount);
        model.addAttribute("adjustSum", adjustSum);

        // Danh sách người thao tác thật từ DB (dùng cho dropdown)
        List<User> actors = userRepository.findAllWithRole();
        model.addAttribute("actors", actors);

        // Active layout sidebar item
        model.addAttribute("activePage", "manager-log-inventory");

        return "manager/manager_log_inventory";
    }

    @GetMapping("/ref-details")
    @ResponseBody
    public ResponseEntity<?> getRefDocDetails(@RequestParam String code, @RequestParam String type) {
        Map<String, Object> data = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        if ("PO".equalsIgnoreCase(type)) {
            Optional<PurchaseOrder> poOpt = poRepository.findByCodeWithSupplierAndApprovedBy(code);
            if (poOpt.isPresent()) {
                PurchaseOrder po = poOpt.get();
                data.put("type", "PO");
                data.put("title", "Đơn Nhập Kho (PO)");
                data.put("badgeClass", "bg-success bg-opacity-10 text-success");
                data.put("icon", "bi-file-earmark-arrow-down");
                data.put("code", po.getCode());
                data.put("viewDetailUrl", "/manager/purchase-orders/detail?poCode=" + po.getCode());

                // Lấy ngày nhận thực tế từ lịch sử kho (ngày tạo của log gần nhất cho ref code
                // này)
                LocalDateTime receivedDate = inventoryLogRepository.findLatestLogDateByRefCode(po.getCode());
                String receivedDateStr = receivedDate != null ? receivedDate.format(formatter)
                        : "Hệ thống chưa ghi nhận ngày nhận";

                // Tính tổng SKU và tổng số lượng nhập thực tế
                List<PurchaseOrderItem> items = poItemRepository.getItemsByPoCode(po.getCode());
                long totalSku = items.size();
                long totalImportQty = items.stream().mapToLong(PurchaseOrderItem::getAcceptedQty).sum();

                List<Map<String, String>> fields = new ArrayList<>();
                fields.add(makeField("Nhà cung cấp", po.getSupplier() != null ? po.getSupplier().getName() : "N/A"));
                fields.add(
                        makeField("Ngày tạo", po.getCreatedAt() != null ? po.getCreatedAt().format(formatter) : "N/A"));
                fields.add(makeField("Ngày nhận", receivedDateStr));
                fields.add(makeField("Tổng SKU", totalSku));
                fields.add(makeField("Tổng SL nhập", String.format("%,d", totalImportQty)));
                fields.add(makeField("Người duyệt",
                        po.getApprovedBy() != null
                                ? (po.getApprovedBy().getFullName() != null ? po.getApprovedBy().getFullName()
                                        : po.getApprovedBy().getEmail())
                                : "Hệ thống chưa ghi nhận người duyệt"));

                data.put("fields", fields);
                data.put("notes",
                        po.getRejectReason() != null ? "Lý do từ chối: " + po.getRejectReason() : "Đơn hàng nhập kho.");
                return ResponseEntity.ok(data);
            }
        } else if ("SO".equalsIgnoreCase(type)) {
            Optional<SalesOrder> soOpt = soRepository.findByCodeWithPartnerAndCreatorAndPicker(code);
            if (soOpt.isPresent()) {
                SalesOrder so = soOpt.get();
                data.put("type", "SO");
                data.put("title", "Đơn Xuất Kho (SO)");
                data.put("badgeClass", "bg-warning bg-opacity-10 text-warning");
                data.put("icon", "bi-file-earmark-arrow-up");
                data.put("code", so.getCode());
                data.put("viewDetailUrl", "/manager/sales-orders/detail?soCode=" + so.getCode()); // Link giả định

                LocalDateTime shippedDate = inventoryLogRepository.findLatestLogDateByRefCode(so.getCode());
                String shippedDateStr = shippedDate != null ? shippedDate.format(formatter)
                        : "Hệ thống chưa ghi nhận thời gian xuất hàng";

                List<Map<String, String>> fields = new ArrayList<>();
                fields.add(makeField("Đối tác nhận", so.getPartner() != null ? so.getPartner().getName() : "N/A"));
                fields.add(
                        makeField("Ngày tạo", so.getCreatedAt() != null ? so.getCreatedAt().format(formatter) : "N/A"));
                fields.add(makeField("Ngày xuất", shippedDateStr));
                fields.add(makeField("Tổng SKU", "0")); // Form rỗng
                fields.add(makeField("SL SKU", "0")); // Form rỗng
                fields.add(makeField("Người thực hiện",
                        so.getPickedBy() != null
                                ? (so.getPickedBy().getFullName() != null ? so.getPickedBy().getFullName()
                                        : so.getPickedBy().getEmail())
                                : (so.getCreatedBy() != null
                                        ? (so.getCreatedBy().getFullName() != null ? so.getCreatedBy().getFullName()
                                                : so.getCreatedBy().getEmail())
                                        : "N/A")));

                data.put("fields", fields);
                data.put("notes", so.getCancelReason() != null ? "Lý do hủy: " + so.getCancelReason()
                        : "Đơn hàng xuất kho (Hệ thống đang hoàn thiện).");
                return ResponseEntity.ok(data);
            }
        } else if ("ADJ".equalsIgnoreCase(type) || "ADJUST".equalsIgnoreCase(type)) {
            Optional<InventoryCheck> icOpt = inventoryCheckRepository.findByCodeWithStaff(code);
            if (icOpt.isPresent()) {
                InventoryCheck ic = icOpt.get();
                data.put("type", "ADJUST");
                data.put("title", "Yêu cầu Điều Chỉnh (ADJUST)");
                data.put("badgeClass", "bg-indigo bg-opacity-10 text-indigo");
                data.put("icon", "bi-sliders");
                data.put("code", ic.getCode());
                data.put("viewDetailUrl", "/manager/inventorycheck/detail?code=" + ic.getCode()); // Link giả định

                List<Map<String, String>> fields = new ArrayList<>();
                fields.add(makeField("Đợt kiểm kê", ic.getCode()));
                fields.add(makeField("Ngày lập phiếu",
                        ic.getCreatedAt() != null ? ic.getCreatedAt().format(formatter) : "N/A"));
                fields.add(makeField("Loại điều chỉnh", "Kiểm kê định kỳ"));
                fields.add(makeField("Số SKU điều chỉnh", "1"));

                // Tính tổng chênh lệch từ các InventoryItem trong phiếu
                int totalActual = (ic.getItems() != null)
                        ? ic.getItems().stream()
                              .filter(i -> i.getActualQty() != null)
                              .mapToInt(com.iecms.entity.InventoryItem::getActualQty).sum()
                        : 0;
                int totalSystem = (ic.getItems() != null)
                        ? ic.getItems().stream()
                              .mapToInt(com.iecms.entity.InventoryItem::getSystemQty).sum()
                        : 0;
                int variance = totalActual - totalSystem;
                String varianceStr = (variance >= 0 ? "+" : "") + String.format("%,d", variance);
                fields.add(makeField("Chênh lệch", varianceStr));
                fields.add(makeField("Người thực hiện",
                        ic.getAssignedStaff() != null
                                ? (ic.getAssignedStaff().getFullName() != null ? ic.getAssignedStaff().getFullName()
                                        : ic.getAssignedStaff().getEmail())
                                : "N/A"));

                data.put("fields", fields);
                data.put("notes", ic.getNotes() != null ? ic.getNotes()
                        : "Đợt kiểm kê điều chỉnh số lượng tồn (Hệ thống đang hoàn thiện).");
                return ResponseEntity.ok(data);
            }
        }

        // Fallback for mocked/old/non-existent entries
        data.put("type", type);
        data.put("title", "PO".equalsIgnoreCase(type) ? "Đơn Nhập Kho (PO)"
                : "SO".equalsIgnoreCase(type) ? "Đơn Xuất Kho (SO)" : "Yêu cầu Điều Chỉnh (ADJUST)");
        data.put("badgeClass",
                "PO".equalsIgnoreCase(type) ? "bg-success bg-opacity-10 text-success"
                        : "SO".equalsIgnoreCase(type) ? "bg-warning bg-opacity-10 text-warning"
                                : "bg-indigo bg-opacity-10 text-indigo");
        data.put("icon", "PO".equalsIgnoreCase(type) ? "bi-file-earmark-arrow-down"
                : "SO".equalsIgnoreCase(type) ? "bi-file-earmark-arrow-up" : "bi-sliders");
        data.put("code", code);
        data.put("viewDetailUrl", "#");

        List<Map<String, String>> fields = new ArrayList<>();
        if ("PO".equalsIgnoreCase(type)) {
            fields.add(makeField("Nhà cung cấp", "N/A"));
            fields.add(makeField("Ngày tạo", "N/A"));
            fields.add(makeField("Ngày nhận", "N/A"));
            fields.add(makeField("Tổng SKU", "0"));
            fields.add(makeField("Tổng SL nhập", "0"));
            fields.add(makeField("Người duyệt", "N/A"));
        } else if ("SO".equalsIgnoreCase(type)) {
            fields.add(makeField("Đối tác nhận", "N/A"));
            fields.add(makeField("Ngày tạo", "N/A"));
            fields.add(makeField("Ngày xuất", "N/A"));
            fields.add(makeField("Tổng SKU", "0"));
            fields.add(makeField("SL SKU", "0"));
            fields.add(makeField("Người thực hiện", "N/A"));
        } else {
            fields.add(makeField("Đợt kiểm kê", "N/A"));
            fields.add(makeField("Ngày lập phiếu", "N/A"));
            fields.add(makeField("Loại điều chỉnh", "N/A"));
            fields.add(makeField("Số SKU điều chỉnh", "0"));
            fields.add(makeField("Chênh lệch", "0"));
            fields.add(makeField("Người thực hiện", "N/A"));
        }
        data.put("fields", fields);
        data.put("notes",
                "Chứng từ này là dữ liệu lịch sử hoặc dữ liệu mẫu không tồn tại chi tiết trong cơ sở dữ liệu hiện tại.");

        return ResponseEntity.ok(data);
    }

    private Map<String, String> makeField(String label, Object value) {
        Map<String, String> field = new HashMap<>();
        field.put("label", label);
        field.put("value", value != null ? value.toString() : "N/A");
        return field;
    }
}
