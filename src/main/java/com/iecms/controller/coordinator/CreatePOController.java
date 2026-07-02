package com.iecms.controller.coordinator;

import com.iecms.dto
        .POCreateForm;
import com.iecms.dto.ProductDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.entity.*;
import com.iecms.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller("coordinator_create_po")
@RequestMapping("/coordinator/purchase-orders/create")
@RequiredArgsConstructor
public class CreatePOController {

    private final SupplierService supplierService;
    private final SkuService skuService;
    private final POService poService;
    private final UserService userService;
    private final ProductService productService;


    @RequestMapping
    public String showCreateForm(Model model, Principal principal) {
        if (principal == null)
            throw new RuntimeException();

        List<ProductDTO> products = productService.getAllActiveProduct().stream().map(p -> ProductDTO.builder()
                .id(p.getId())
                .code(p.getCode())
                .name(p.getName())
                .category(p.getCategory().getName())
                .imageURL(p.getImageUrl())
                .brand(p.getBrand().getName())
                .season(p.getSeason().getName())
                .build()).toList();

        model.addAttribute("pageTitle", "Tạo PO mới");
        model.addAttribute("suppliers", supplierService.getAllSuppliers());
        model.addAttribute("currentUserEmail", principal.getName());
        model.addAttribute("products", products);

        return "coordinator/coordinator_po_create";
    }

    @PostMapping("/submit")
    public String submitPO(@ModelAttribute POCreateForm form) {
        form.getItems().forEach(item -> {
            System.out.println("SKU ID: " + item.getSkuId());
            System.out.println("Số lượng: " + item.getQuantity());
            System.out.println("Đơn giá từ Frontend: " + item.getPrice()); // Đã có giá ở đây!
        });

        String code = form.getPoCode();
        Integer supplierId = form.getSupplierId();
        String creatorEmail = form.getCreatedBy();

        LocalDateTime createdAt = LocalDateTime.now();
        if (form.getCreatedDate() != null && !form.getCreatedDate().isEmpty()) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            createdAt = LocalDateTime.parse(form.getCreatedDate(), formatter);
        }



        Supplier supplier = supplierService.getSupplierById(supplierId);
        User creator = userService.getUserByEmail(creatorEmail);

        PurchaseOrder po = PurchaseOrder.builder()
                .code(code)
                .supplier(supplier)
                .createdBy(creator)
                .status(PurchaseOrder.PoStatus.PENDING)
                .createdAt(createdAt)
                .build();

        List<PurchaseOrderItem> items = form.getItems().stream().map(itemForm -> {
            Sku sku = skuService.getSkuById(itemForm.getSkuId());

            return PurchaseOrderItem.builder()
                    .purchaseOrder(po)
                    .sku(sku)
                    .expectedQty(itemForm.getQuantity())
                    .price(itemForm.getPrice())
                    .note(itemForm.getNote())
                    .build();
        }).toList();

        poService.savePO(po, items);

        return "redirect:/coordinator/purchase-orders/detail?poCode=" + code;
    }

    @GetMapping("/api/skus")
    @ResponseBody
    public List<SkuListDTO> getSkusByProduct(@RequestParam("productId") int productId) {
        List<Sku> skus = skuService.getSkusByProductId(productId);
        if (skus == null) return List.of();

        return skus.stream().map(sku -> SkuListDTO.builder()
                .id(sku.getId())
                .code(sku.getCode())
                .imageUrl(sku.getImageUrl())
                .productName(sku.getProduct() != null ? sku.getProduct().getName() : "Không rõ sản phẩm")
                .productCode(sku.getProduct() != null ? sku.getProduct().getCode() : "N/A")
                .sizeName(sku.getSize() != null ? sku.getSize().getName() : "N/A")
                .colorName(sku.getColor() != null ? sku.getColor().getName() : "N/A")
                .build()
        ).toList();
    }
}
