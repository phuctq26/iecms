package com.iecms.controller.coordinator;

import com.iecms.dto.SOCreateForm;
import com.iecms.dto.ProductDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.entity.*;
import com.iecms.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Controller("coordinator_create_so")
@RequestMapping("/coordinator/sales-orders/create")
@RequiredArgsConstructor
public class CreateSOController {

    private final PartnerService partnerService;
    private final SkuService skuService;
    private final SOService soService;
    private final UserService userService;
    private final ProductService productService;

    @RequestMapping
    public String showCreateForm(@RequestParam(value = "partnerId", required = false) Integer partnerId, Model model, Principal principal) {
        if (principal == null)
            throw new RuntimeException("Chưa đăng nhập hệ thống");

        List<ProductDTO> products = productService.getAllActiveProduct().stream().map(p -> ProductDTO.builder()
                .id(p.getId())
                .code(p.getCode())
                .name(p.getName())
                .category(p.getCategory().getName())
                .imageURL(p.getImageUrl())
                .brand(p.getBrand().getName())
                .season(p.getSeason().getName())
                .build()).toList();

        model.addAttribute("pageTitle", "Tạo SO mới");
        model.addAttribute("partners", partnerService.getAllPartners()); 
        model.addAttribute("currentUserEmail", principal.getName());
        model.addAttribute("products", products);

        model.addAttribute("selectedPartnerId", partnerId);

        return "coordinator/coordinator_so_create"; 
    }

    @PostMapping("/submit")
    public String submitSO(@ModelAttribute SOCreateForm form, RedirectAttributes redirectAttributes) {
        String code = form.getSoCode();
        Integer partnerId = form.getPartnerId();
        String creatorEmail = form.getCreatedBy();

        LocalDateTime createdAt = LocalDateTime.now();
        if (form.getCreatedDate() != null && !form.getCreatedDate().isEmpty()) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            createdAt = LocalDateTime.parse(form.getCreatedDate(), formatter);
        }

        Partner partner = partnerService.getPartnerById(partnerId);
        User creator = userService.getUserByEmail(creatorEmail);

        SalesOrder so = SalesOrder.builder()
                .code(code)
                .partner(partner)
                .createdBy(creator)
                .status(SalesOrder.SoStatus.PENDING)
                .createdAt(createdAt)
                .build();

        List<SalesOrderItem> items = form.getItems().stream().map(itemForm -> {
            Sku sku = skuService.getSkuById(itemForm.getSkuId());

            return SalesOrderItem.builder()
                    .salesOrder(so)
                    .sku(sku)
                    .orderedQty(itemForm.getQuantity())
                    .price(itemForm.getPrice())
                    .note(itemForm.getNote())
                    .build();
        }).toList();

        soService.saveSO(so, items);

        redirectAttributes.addFlashAttribute("successMessage", "Đã tạo hàng thành công.");
        return "redirect:/coordinator/sales-orders/detail?soCode=" + code;
    }

    @GetMapping("/api/skus")
    @ResponseBody
    public List<SkuListDTO> getSkusByProduct(@RequestParam("productId") int productId) {
        List<Sku> skus = skuService.getSkusByProductId(productId);
        if (skus == null) return List.of();

        Map<Integer, Integer> committedQtyMap = skuService.getCommittedQty(skus.stream().map(Sku::getId).toList());

        return skus.stream().map(sku -> SkuListDTO.builder()
                .id(sku.getId())
                .code(sku.getCode())
                .imageUrl(sku.getImageUrl())
                .productName(sku.getProduct() != null ? sku.getProduct().getName() : "Không rõ sản phẩm")
                .productCode(sku.getProduct() != null ? sku.getProduct().getCode() : "N/A")
                .sizeName(sku.getSize() != null ? sku.getSize().getName() : "N/A")
                .colorName(sku.getColor() != null ? sku.getColor().getName() : "N/A")
                .stockQuantity(sku.getStockQuantity())
                .committedQty(committedQtyMap.getOrDefault(sku.getId(), 0))
                .build()
        ).toList();
    }
}