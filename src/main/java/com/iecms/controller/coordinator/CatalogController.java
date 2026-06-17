package com.iecms.controller.coordinator;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller("coordinator_catalog")
@RequestMapping("/coordinator")
@RequiredArgsConstructor
public class CatalogController {
    private final int PAGE_SIZE = 10;

    private final SkuService skuService;
    private final StorageZoneRepository storageZoneRepository;

    @GetMapping("/catalog")
    public String listSkus(@RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false) Integer zone,
            @RequestParam(required = false, defaultValue = "") String stockStatus,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false, defaultValue = "") String velocity,
            @RequestParam(defaultValue = "0") String page,
            Model model) {
        int validatedPage = 0;
        try {
            validatedPage = Integer.parseInt(page.trim());
            if (validatedPage < 0) {
                validatedPage = 0;
            }
        } catch (NumberFormatException e) {
            validatedPage = 0;
        }
        PageRequest pageable = PageRequest.of(validatedPage, PAGE_SIZE, Sort.by("code").ascending());

        Page<SkuListDTO> skuPage = skuService.findSkusFiltered(
                query.isBlank() ? null : query,
                zone,
                stockStatus,
                active,
                velocity.isBlank() ? null : velocity,
                pageable);

        List<StorageZone> zones = storageZoneRepository.findAll();

        model.addAttribute("skuPage", skuPage);
        model.addAttribute("zones", zones);
        model.addAttribute("query", query);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("selectedStockStatus", stockStatus);
        model.addAttribute("selectedActive", active);
        model.addAttribute("selectedVelocity", velocity);
        model.addAttribute("activePage", "coordinator-catalog");
        model.addAttribute("pageTitle", "Danh mục & Tồn kho khả dụng");

        return "coordinator/coordinator_catalog";
    }

    @GetMapping("/catalog/{id}")
    public String skuDetail(@PathVariable int id, Model model) {
        try {
            // 1. Gọi Service lấy DTO
            SkuDetailDTO sku = skuService.getSkuDetail(id);

            // 2. Truyền DTO sang giao diện Thymeleaf
            model.addAttribute("sku", sku);

            // 3. Thiết lập thông số điều hướng sidebar và tiêu đề
            model.addAttribute("activePage", "coordinator-catalog");
            model.addAttribute("pageTitle", "Chi tiết SKU — " + sku.getCode());

            return "coordinator/coordinator_sku_detail";
        } catch (EntityNotFoundException e) {
            // Nếu không có ID tương ứng, tự động redirect về trang danh sách
            return "redirect:/coordinator/catalog";
        }
    }
}
