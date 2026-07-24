package com.iecms.controller.coordinator;

import com.iecms.dto.PartnerSummaryDTO;
import com.iecms.entity.Partner;
import com.iecms.service.PartnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/coordinator")
@RequiredArgsConstructor // Lombok tự động tạo Constructor cho PartnerService
public class CoordinatorPartnerController {

    // Nhúng Service để thao tác với Database
    private final PartnerService partnerService;

    @GetMapping("/partners")
    public String showPartnersPage(Model model) {
        // 1. Lấy danh sách đối tác đang hoạt động kèm thống kê từ DB
        List<PartnerSummaryDTO> partners = partnerService.getAllPartnerSummaries();

        // 2. Gửi danh sách này sang giao diện HTML với tên biến là "partners"
        model.addAttribute("partners", partners);

        // 3. Đánh dấu menu Sidebar đang active
        model.addAttribute("activePage", "coordinator-so-partners");

        return "coordinator/coordinator_so_partners";
    }
}