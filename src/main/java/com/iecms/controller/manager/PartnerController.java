package com.iecms.controller.manager;

import com.iecms.entity.Partner;
import com.iecms.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

@Controller
@RequestMapping("/manager/partners")
@RequiredArgsConstructor
public class PartnerController {

    private final PartnerRepository partnerRepository;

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

        // 4. Xử lý xong thì lập tức ra lệnh cho trình duyệt tải lại trang danh sách
        // (Redirect)
        return "redirect:/manager/partners";
    }

    @GetMapping
    public String showPartnersPage(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page, // Trang mặc định là 1
            Model model) {
        Partner.PartnerType partnerType = (type != null && !type.isEmpty()) ? Partner.PartnerType.valueOf(type) : null;
        Boolean isActive = null;
        if ("ACTIVE".equals(status))
            isActive = true;
        if ("INACTIVE".equals(status))
            isActive = false;
        // Cắt bánh: Bắt đầu từ trang (page - 1), mỗi trang 8 người, sắp xếp ID giảm dần
        // (mới nhất lên đầu)
        Pageable pageable = PageRequest.of(page - 1, 8, Sort.by("id").descending());

        // Gọi hàm hút dữ liệu đã được cắt lát
        Page<Partner> partnerPage = partnerRepository.searchPartners(query, partnerType, isActive, pageable);
        // Đẩy dữ liệu ra view
        model.addAttribute("partners", partnerPage.getContent()); // Chỉ lấy 8 người
        model.addAttribute("currentPage", page); // Đang ở trang mấy
        model.addAttribute("totalPages", partnerPage.getTotalPages()); // Tổng cộng bao nhiêu trang
        // Giữ lại trạng thái lọc
        model.addAttribute("currentQuery", query);
        model.addAttribute("currentType", type);
        model.addAttribute("currentStatus", status);
        model.addAttribute("activePage", "manager-partners");
        return "manager/manager_partners";
    }

    // 2. Hàm hiển thị Form chứa sẵn dữ liệu khi bấm nút "Chỉnh sửa"
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") int id, Model model) {
        Partner partner = partnerRepository.findById(id).orElse(null);
        if (partner == null) {
            return "redirect:/manager/partners";
        }

        model.addAttribute("partner", partner);
        model.addAttribute("activePage", "manager-partners");
        return "manager/manager_partner_form";
    }

    // 1. Hàm hiển thị Form khi bấm nút "Thêm Đối tác"
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        Partner partner = new Partner();
        partner.setActive(true); // Mặc định đối tác mới tạo sẽ ở trạng thái Bật

        model.addAttribute("partner", partner);
        model.addAttribute("activePage", "manager-partners");
        return "manager/manager_partner_form";
    }

    // 2. Hàm xem Chi tiết Đối tác khi click vào tên
    @GetMapping("/detail/{id}")
    public String showPartnerDetail(@PathVariable("id") int id, Model model) {
        Partner partner = partnerRepository.findById(id).orElse(null);
        if (partner == null) {
            return "redirect:/manager/partners";
        }

        model.addAttribute("partner", partner);
        model.addAttribute("activePage", "manager-partners");
        return "manager/manager_partner_detail";
    }

    @PostMapping("/save")
    public String savePartner(@ModelAttribute("partner") Partner partner, Model model) {

        // 1. Kiểm tra xem có bị trùng Số Điện Thoại hay không?
        boolean isPhoneDuplicate = (partner.getId() == 0)
                ? partnerRepository.existsByPhone(partner.getPhone())
                : partnerRepository.existsByPhoneAndIdNot(partner.getPhone(), partner.getId());

        // 2. Kiểm tra xem có bị trùng Địa Chỉ hay không?
        boolean isAddressDuplicate = (partner.getId() == 0)
                ? partnerRepository.existsByAddress(partner.getAddress())
                : partnerRepository.existsByAddressAndIdNot(partner.getAddress(), partner.getId());

        // 3. Nếu bị trùng bất cứ cái nào, lập tức chặn lại và bêu tên lỗi trả về giao
        // diện
        if (isPhoneDuplicate || isAddressDuplicate) {
            if (isPhoneDuplicate) {
                model.addAttribute("errorPhone", "Số điện thoại này đã được sử dụng cho một đối tác khác!");
            }
            if (isAddressDuplicate) {
                model.addAttribute("errorAddress", "Địa chỉ giao hàng này đã bị trùng với công ty khác!");
            }

            // Đá ngược lại về trang Form và giữ nguyên các chữ người dùng vừa gõ để họ sửa
            model.addAttribute("partner", partner);
            model.addAttribute("activePage", "manager-partners");
            return "manager/manager_partner_form";
        }

        // 4. Nếu vượt qua bài kiểm tra trùng lặp thì tiến hành sinh mã và Lưu bình
        // thường
        if (partner.getId() == 0 && (partner.getCode() == null || partner.getCode().isEmpty())) {
            partner.setCode("PAR-" + (System.currentTimeMillis() % 500));
        }

        partnerRepository.save(partner);
        return "redirect:/manager/partners";
    }
}