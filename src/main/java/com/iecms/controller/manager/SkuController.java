package com.iecms.controller.manager;

import com.iecms.dto.SkuCreateForm;
import com.iecms.dto.SkuDetailDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.dto.SkuSubForm;
import com.iecms.entity.*;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/manager/skus")
@RequiredArgsConstructor
public class SkuController {

    private static final int PAGE_SIZE = 10;
    private final SkuService skuService;
    private final StorageZoneRepository storageZoneRepository;
    private final ProductRepository productRepository;
    private final ColorRepository colorRepository;
    private final SkuRepository skuRepository;
    private final SizeRepository sizeRepository;
    private final CloudinaryService cloudinaryService;

    @GetMapping
    public String listSkus(
            @RequestParam(required = false, defaultValue = "") String query,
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
        // Lấy danh sách DTO đã được lọc
        Page<SkuListDTO> skuPage = skuService.findSkusFiltered(query, zone, stockStatus, active, velocity, pageable);
        // Lấy danh sách Zone cung cấp cho bộ lọc chọn vùng
        List<StorageZone> zones = storageZoneRepository.findAll();
        // Nạp tất cả vào Model để truyền xuống giao diện
        model.addAttribute("skuPage", skuPage);
        model.addAttribute("zones", zones);
        model.addAttribute("query", query);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("selectedStockStatus", stockStatus);
        model.addAttribute("selectedActive", active);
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

    @GetMapping("/add")
    public String showAddSkuToProductForm(
            @RequestParam(value = "productId", required = false) Integer productId,
            Model model) {

        // 1. Nạp danh sách tất cả sản phẩm cho ô Dropdown chọn lựa ban đầu
        model.addAttribute("products", productRepository.findAll());

        // Nạp các danh sách bổ trợ (màu sắc, kích cỡ, kệ kho) cho việc thêm SKU mới
        model.addAttribute("colors", colorRepository.findAllByOrderByNameAsc());
        model.addAttribute("sizes", sizeRepository.findAll());
        model.addAttribute("warehouseZones", storageZoneRepository.findAll());

        // 2. Khởi tạo đối tượng Form Binding của Thymeleaf
        SkuCreateForm form = new SkuCreateForm();

        // 3. Nếu người dùng đã chọn sản phẩm (có productId trên URL)
        List<Sku> existingSkus = List.of();
        if (productId != null) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                model.addAttribute("selectedProduct", product);

                // Tìm và nạp các SKU hiện có của sản phẩm này vào Model để hiển thị
                existingSkus = skuRepository.findByProductId(productId);

                // Set ID sản phẩm vào form để khi submit biết đang lưu cho sản phẩm nào
                form.setProductId(productId);
            }
        }
        model.addAttribute("existingSkus", existingSkus);

        model.addAttribute("skuCreateForm", form);
        model.addAttribute("pageTitle", "Thêm biến thể SKU vào sản phẩm");
        model.addAttribute("activePage", "manager-skus-list");

        return "manager/manager_sku_form"; // Tên file HTML mới của chúng ta
    }

    @PostMapping("/create")
    public String createSkus(@ModelAttribute SkuCreateForm form, RedirectAttributes redirectAttrs) {
        Product product = productRepository.findById(form.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));

        if (form.getSkus() != null) {
            for (SkuSubForm subForm : form.getSkus()) {
                if (skuRepository.existsByCode(subForm.getCode())) {
                    redirectAttrs.addFlashAttribute("errorMessage", "Mã SKU '" + subForm.getCode() + "' đã tồn tại!");
                    return "redirect:/manager/skus/add?productId=" + form.getProductId();
                }

                Color color = colorRepository.findById(subForm.getColorId()).orElse(null);
                Size size = sizeRepository.findById(subForm.getSizeId()).orElse(null);
                StorageZone zone = storageZoneRepository.findByName(subForm.getZoneCode()).orElse(null);

                // Tải ảnh SKU lên Cloudinary nếu có
                String skuImageUrl = null;
                if (subForm.getImageFile() != null && !subForm.getImageFile().isEmpty()) {
                    try {
                        skuImageUrl = cloudinaryService.uploadFile(subForm.getImageFile(), "skus");
                    } catch (Exception e) {
                        redirectAttrs.addFlashAttribute("errorMessage",
                                "Lỗi khi tải ảnh biến thể SKU lên Cloudinary: " + e.getMessage());
                        return "redirect:/manager/skus/add?productId=" + form.getProductId();
                    }
                }

                Sku sku = Sku.builder()
                        .code(subForm.getCode())
                        .product(product)
                        .color(color)
                        .size(size)
                        .storageZone(zone)
                        .stockQuantity(0) // Mặc định tồn kho đầu kỳ = 0 khi tạo mới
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

    @GetMapping("/{id}/update")
    public String showSkuUpdate(@PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttrs) {
        Sku sku = skuRepository.findByIdWithRelations(id).orElse(null);
        if (sku == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy SKU!");
            return "redirect:/manager/skus";
        }
        model.addAttribute("sku", sku);
        model.addAttribute("warehouseZones", storageZoneRepository.findAll());
        model.addAttribute("activePage", "manager-skus-list");
        model.addAttribute("pageTitle", "Chỉnh sửa SKU — " + sku.getCode());
        return "manager/manager_sku_update";
    }

    @PostMapping("/{id}/update")
    public String updateSku(
            @PathVariable("id") Integer id,
            @RequestParam("minimumThreshold") Integer minimumThreshold,
            @RequestParam("zoneCode") String zoneCode,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            RedirectAttributes redirectAttrs) {

        // 1. Lấy SKU gốc từ database
        Sku sku = skuRepository.findByIdWithRelations(id).orElse(null);
        if (sku == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy SKU cần cập nhật!");
            return "redirect:/manager/skus";
        }

        // 2. Cập nhật ngưỡng tồn kho tối thiểu
        sku.setMinimumThreshold(minimumThreshold != null ? minimumThreshold : sku.getMinimumThreshold());

        // 3. Cập nhật kệ kho
        StorageZone zone = storageZoneRepository.findByName(zoneCode).orElse(null);
        sku.setStorageZone(zone);

        // 4. Xử lý ảnh mới nếu có upload
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String newImageUrl = cloudinaryService.uploadFile(imageFile, "skus");
                sku.setImageUrl(newImageUrl);
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage", "Lỗi tải ảnh lên hệ thống: " + e.getMessage());
                return "redirect:/manager/skus/" + id + "/update";
            }
        }

        // 5. Lưu lại
        skuRepository.save(sku);

        redirectAttrs.addFlashAttribute("successMessage", "Cập nhật SKU " + sku.getCode() + " thành công!");
        return "redirect:/manager/skus/" + id;
    }
}
