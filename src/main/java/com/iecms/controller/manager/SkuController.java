package com.iecms.controller.manager;

import com.iecms.dto.SkuDetailDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.entity.StorageZone;
import com.iecms.repository.StorageZoneRepository;
import com.iecms.service.SkuService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/manager/skus")
@RequiredArgsConstructor
public class SkuController {

    private static final int PAGE_SIZE = 10;
    private final SkuService skuService;
    private final StorageZoneRepository storageZoneRepository;

    @GetMapping
    public String listSkus(@RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false) Integer zone,
            @RequestParam(required = false, defaultValue = "") String stockStatus,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false, defaultValue = "") String velocity,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        // Phân trang mặc định theo mã SKU tăng dần
        PageRequest pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("code").ascending());
        // Lấy danh sách DTO đã được lọc
        Page<SkuListDTO> skuPage = skuService.findSkusFiltered(query.isBlank() ? null : query, zone, stockStatus,
                active, velocity.isBlank() ? null : velocity, pageable);
        // Lấy danh sách Zone cung cấp cho bộ lọc chọn vùng
        List<StorageZone> zones = storageZoneRepository.findAll();
        // Nạp tất cả vào Model để truyền xuống giao diện
        model.addAttribute("skuPage", skuPage);
        model.addAttribute("zones", zones);
        model.addAttribute("query", query);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("selectedStockStatus", stockStatus);
        model.addAttribute("selectedVelocity", velocity);
        model.addAttribute("activePage", "manager-skus-list");
        model.addAttribute("pageTitle", "Quản lý Biến thể SKU");
        return "manager/sku-list";
    }

    @GetMapping("/{id}")
    public String skuDetail(@PathVariable int id, Model model) {
        try {
            // 1. Gọi Service lấy DTO
            SkuDetailDTO sku = skuService.getSkuDetail(id);

            // 2. Truyền DTO sang giao diện Thymeleaf
            model.addAttribute("sku", sku);

            // 3. Thiết lập thông số điều hướng sidebar và tiêu đề
            model.addAttribute("activePage", "manager-skus-list");
            model.addAttribute("pageTitle", "Chi tiết SKU — " + sku.getCode());

            return "manager/sku-detail";
        } catch (EntityNotFoundException e) {
            // Nếu không có ID tương ứng, tự động redirect về trang danh sách
            return "redirect:/manager/skus";
        }
    }

}
