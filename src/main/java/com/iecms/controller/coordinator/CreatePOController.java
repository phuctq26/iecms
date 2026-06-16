package com.iecms.controller.coordinator;

import com.iecms.dto.SkuListDTO;
import com.iecms.entity.Sku;
import com.iecms.service.SkuService;
import com.iecms.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller("coordinator_create_po")
@RequestMapping("/coordinator/purchase-orders/create")
@RequiredArgsConstructor
public class CreatePOController {

    private final SupplierService supplierService;
    private final SkuService skuService;


    @RequestMapping
    public String createPO(Model model) {
        model.addAttribute("pageTitle", "Tạo PO mới");
        model.addAttribute("suppliers", supplierService.getAllSuppliers());

        return "coordinator/coordinator_po_create";
    }

    @GetMapping("/api/skus")
    @ResponseBody
    public List<SkuListDTO> getSkusBySupplier(@RequestParam("supplierId") int supplierId) {
        List<Sku> skus = skuService.getSkusBySupplierId(supplierId);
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
