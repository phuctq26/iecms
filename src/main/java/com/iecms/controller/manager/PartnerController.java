package com.iecms.controller.manager;

import com.iecms.entity.Partner;
import com.iecms.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/manager/partners")
@RequiredArgsConstructor
public class PartnerController {

    private final PartnerRepository partnerRepository;

    @GetMapping
    public String showPartnersPage(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            Model model) {

        // Đổi chuỗi text thành kiểu dữ liệu Enum/Boolean chuẩn của Database
        Partner.PartnerType partnerType = (type != null && !type.isEmpty()) ? Partner.PartnerType.valueOf(type) : null;
        Boolean isActive = null;
        if ("ACTIVE".equals(status)) isActive = true;
        if ("INACTIVE".equals(status)) isActive = false;

        // Gọi hàm lọc từ Repository
        List<Partner> partners = partnerRepository.searchPartners(query, partnerType, isActive);

        // Đẩy dữ liệu ra giao diện
        model.addAttribute("partners", partners);
        model.addAttribute("activePage", "manager-partners");

        // Đẩy các từ khóa lọc ngược lại để giữ trạng thái Form (không bị trắng ô sau khi load)
        model.addAttribute("currentQuery", query);
        model.addAttribute("currentType", type);
        model.addAttribute("currentStatus", status);

        return "manager/manager_partners";
    }

    @PostMapping("/toggle-status/{id}")
    public String togglePartnerStatus(@PathVariable("id") int id) {
        // 1. Tìm đúng Đối tác đó trong Database dựa vào ID
        Partner partner = partnerRepository.findById(id).orElse(null);

        if (partner != null) {
            // 2. Đảo ngược trạng thái: Đang Bật -> Tắt, Đang Tắt -> Bật
            partner.setActive(!partner.isActive());

            // 3. Bấm Save lưu cập nhật mới xuống Database
            partnerRepository.save(partner);
        }

        // 4. Xử lý xong thì lập tức ra lệnh cho trình duyệt tải lại trang danh sách (Redirect)
        return "redirect:/manager/partners";
    }
}