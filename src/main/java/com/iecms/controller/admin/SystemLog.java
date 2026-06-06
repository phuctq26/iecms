package com.iecms.controller.admin;

import com.iecms.service.SystemLogService;
import com.iecms.repository.SystemActionRepository; // Nhớ import repository này
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class SystemLog {
    @Autowired
    private SystemLogService systemLogService;

    @Autowired
    private SystemActionRepository systemActionRepository; // Inject Repository để lấy danh sách Action

    @GetMapping("/system-log")
    public String showSystemLogPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(name = "actionTypes", required = false) List<String> actionTypes, // Sửa thành List<String>
            @RequestParam(required = false) String performedBy,
            Model model
    ) {
        model.addAttribute("activePage", "admin-system-log");

        // 1. Lấy danh sách logs đã được filter
        // Mẹo: Bạn cần ép kiểu hoặc viết overload hàm getFilteredSystemLogs nhận List<String> ở Service (xem lưu ý dưới cùng)
        var logPage = systemLogService.getFilteredSystemLogs(startDate, endDate, actionTypes, performedBy, page, size);

        model.addAttribute("logs", logPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", logPage.getTotalPages());

        // 2. Đưa tất cả các Action đang tồn tại trong DB sang view làm Dropdown
        model.addAttribute("allActions", systemActionRepository.findAll());

        // 3. Giữ lại danh sách các action đang được chọn để view hiển thị trạng thái 'selected'
        model.addAttribute("selectedActions", actionTypes);

        return "admin/admin_system_log";
    }
}