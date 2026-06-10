package com.iecms.controller.manager;

import com.iecms.dto.SkuCreateForm;
import com.iecms.dto.SkuDetailDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.dto.SkuSubForm;
import com.iecms.entity.Color;
import com.iecms.entity.Product;
import com.iecms.entity.Sku;
import com.iecms.entity.Size;
import com.iecms.entity.StorageZone;
import com.iecms.repository.ColorRepository;
import com.iecms.repository.ProductRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.SizeRepository;
import com.iecms.repository.StorageZoneRepository;
import com.iecms.service.CloudinaryService;
import com.iecms.service.SkuService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manager/skus")
@RequiredArgsConstructor
public class ManagerSkuController {

    private static final int PAGE_SIZE = 10;
    private final SkuService skuService;
    private final StorageZoneRepository storageZoneRepository;
    private final ProductRepository productRepository;
    private final ColorRepository colorRepository;
    private final SkuRepository skuRepository;
    private final SizeRepository sizeRepository;
    private final CloudinaryService cloudinaryService;

    // ──────────────────────────────────────────────
    // Danh sách SKU
    // GET /manager/skus
    // ──────────────────────────────────────────────
    @GetMapping
    public String listSkus(@RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false) Integer zone,
            @RequestParam(required = false, defaultValue = "") String stockStatus,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        // Phân trang mặc định theo mã SKU tăng dần
        PageRequest pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("code").ascending());
        // Lấy danh sách DTO đã được lọc
        Page<SkuListDTO> skuPage = skuService.findSkusFiltered(query, zone, stockStatus, pageable);
        // Lấy danh sách Zone cung cấp cho bộ lọc chọn vùng
        List<StorageZone> zones = storageZoneRepository.findAll();
        // Nạp tất cả vào Model để truyền xuống giao diện
        model.addAttribute("skuPage", skuPage);
        model.addAttribute("zones", zones);
        model.addAttribute("query", query);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("selectedStockStatus", stockStatus);
        model.addAttribute("activePage", "manager-skus-list");
        model.addAttribute("pageTitle", "Quản lý Biến thể SKU");
        return "manager/sku-list";
    }

    // ──────────────────────────────────────────────
    // Chi tiết SKU
    // GET /manager/skus/{id}
    // ──────────────────────────────────────────────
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

    @GetMapping("/create")
    public String showCreateForm(Model model) {

        // 1. Lấy toàn bộ sản phẩm để hiển thị vào dropdown "Sản phẩm liên kết"
        List<Product> products = productRepository.findAll();

        // 2. Lấy toàn bộ màu sắc (sắp xếp A→Z) để JS render danh sách gợi ý
        List<Color> colors = colorRepository.findAllByOrderByNameAsc();

        // 2b. Lấy toàn bộ kích cỡ từ cơ sở dữ liệu
        List<Size> sizes = sizeRepository.findAll();

        // 3. Lấy toàn bộ khu vực kho để hiển thị vào dropdown "Vị trí kệ kho"
        List<StorageZone> warehouseZones = storageZoneRepository.findAll();

        // 4. Đẩy dữ liệu vào Model để Thymeleaf render ra HTML
        model.addAttribute("products", products);
        model.addAttribute("colors", colors);
        model.addAttribute("sizes", sizes);
        model.addAttribute("warehouseZones", warehouseZones);

        // Tính map productId -> skuCount để JS tính toán mã SKU tiếp theo
        java.util.Map<Integer, Long> skuCounts = new java.util.HashMap<>();
        for (Product product : products) {
            skuCounts.put(product.getId(), skuRepository.countByProductId(product.getId()));
        }
        model.addAttribute("skuCounts", skuCounts);

        // 5. Cờ editMode=false → form đang ở chế độ TẠO MỚI (không phải chỉnh sửa)
        model.addAttribute("editMode", false);
        model.addAttribute("skuId", null);
        model.addAttribute("selectedProductId", null);

        // 6. Thiết lập tiêu đề trang và điều hướng sidebar
        model.addAttribute("pageTitle", "Thêm mới Biến thể SKU");
        model.addAttribute("activePage", "manager-skus-list");

        return "manager/manager_sku_form";
    }

    @PostMapping("/create")
    public String createSkus(
            @ModelAttribute SkuCreateForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttrs) {

        if (bindingResult.hasErrors()) {
            StringBuilder sb = new StringBuilder("Lỗi định dạng dữ liệu: ");
            bindingResult.getFieldErrors().forEach(err -> {
                sb.append("[").append(err.getField()).append("] ").append(err.getDefaultMessage()).append("; ");
            });
            redirectAttrs.addFlashAttribute("errorMessage", sb.toString());
            return "redirect:/manager/skus/create";
        }

        Product product = productRepository.findById(form.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));

        if (form.getSkus() != null) {
            long currentCount = skuRepository.countByProductId(product.getId());
            int skuIndex = (int) currentCount + 1;
            for (SkuSubForm subForm : form.getSkus()) {
                String generatedSkuCode = product.getCode() + "-SKU" + String.format("%03d", skuIndex++);
                if (skuRepository.existsByCode(generatedSkuCode)) {
                    redirectAttrs.addFlashAttribute("errorMessage", "Mã SKU '" + generatedSkuCode + "' đã tồn tại!");
                    return "redirect:/manager/skus/create";
                }

                Color color = colorRepository.findById(subForm.getColorId()).orElse(null);
                Size size = sizeRepository.findById(subForm.getSizeId()).orElse(null);
                StorageZone zone = storageZoneRepository.findByCode(subForm.getZoneCode()).orElse(null);

                // Tải ảnh SKU lên Cloudinary nếu có
                String skuImageUrl = null;
                if (subForm.getImageFile() != null && !subForm.getImageFile().isEmpty()) {
                    try {
                        skuImageUrl = cloudinaryService.uploadFile(subForm.getImageFile(), "skus");
                    } catch (Exception e) {
                        redirectAttrs.addFlashAttribute("errorMessage",
                                "Lỗi khi tải ảnh biến thể SKU lên Cloudinary: " + e.getMessage());
                        return "redirect:/manager/skus/create";
                    }
                }

                Sku sku = Sku.builder()
                        .code(generatedSkuCode)
                        .product(product)
                        .color(color)
                        .size(size)
                        .storageZone(zone)
                        .stockQuantity(subForm.getInitialStock() != null ? subForm.getInitialStock() : 0)
                        .minimumThreshold(subForm.getMinThreshold() != null ? subForm.getMinThreshold() : 10)
                        .imageUrl(skuImageUrl)
                        .isActive(true)
                        .build();

                skuRepository.save(sku);
            }
        }

        redirectAttrs.addFlashAttribute("successMessage", "Thêm mới biến thể SKU thành công!");
        return "redirect:/manager/skus";
    }

    @PostMapping("/{id}/toggle-status")
    public String toggleSkuStatus(@PathVariable("id") int id, RedirectAttributes redirectAttrs) {
        Sku sku = skuRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy SKU với ID: " + id));
        sku.setActive(!sku.isActive());
        skuRepository.save(sku);

        redirectAttrs.addFlashAttribute("successMessage",
                "Đã " + (sku.isActive() ? "kích hoạt" : "tạm khóa") + " biến thể SKU " + sku.getCode()
                        + " thành công!");
        return "redirect:/manager/skus";
    }
}
