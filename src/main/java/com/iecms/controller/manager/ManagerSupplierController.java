package com.iecms.controller.manager;

import com.iecms.entity.Supplier;
import com.iecms.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

@Controller
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerSupplierController {

    private final SupplierRepository supplierRepository;

    @GetMapping("/suppliers")
    public String listSuppliers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page, // Bắt trang số
            Model model) {
        // Cắt bánh: Bắt đầu từ trang (page - 1), mỗi trang 5 người, xếp mới nhất lên
        // đầu
        Pageable pageable = PageRequest.of(page - 1, 5, Sort.by("id").descending());

        Page<Supplier> supplierPage = supplierRepository.searchSuppliers(query, status, pageable);
        // Đẩy 5 người này ra màn hình kèm theo số liệu phân trang
        model.addAttribute("suppliers", supplierPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", supplierPage.getTotalPages());
        // Giữ lại các bộ lọc hiện tại trên thanh tìm kiếm
        model.addAttribute("activePage", "manager-suppliers");
        model.addAttribute("pageTitle", "Danh mục Nhà cung cấp");
        model.addAttribute("searchQuery", query);
        model.addAttribute("typeFilter", type);
        model.addAttribute("statusFilter", status);
        return "manager/manager_suppliers";
    }

    @org.springframework.web.bind.annotation.PostMapping("/suppliers/toggle-status/{id}")
    public String toggleSupplierStatus(
            @org.springframework.web.bind.annotation.PathVariable("id") Integer id,
            jakarta.servlet.http.HttpServletRequest request) {

        // Tìm nhà cung cấp trong DB
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier != null) {
            // Đảo ngược trạng thái hiện tại (Đang bật -> Tắt, Đang tắt -> Bật)
            supplier.setActive(!supplier.isActive());
            supplierRepository.save(supplier);
        }

        // Lấy lại đường dẫn hiện tại (để giữ nguyên trạng thái tìm kiếm nếu có)
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/manager/suppliers");
    }

    @org.springframework.web.bind.annotation.GetMapping("/suppliers/{id}")
    public String getSupplierDetail(@org.springframework.web.bind.annotation.PathVariable("id") Integer id,
            Model model) {
        // Tìm nhà cung cấp theo ID, nếu không thấy thì đẩy về danh sách
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier == null) {
            return "redirect:/manager/suppliers";
        }

        // Đẩy dữ liệu nhà cung cấp này sang HTML
        model.addAttribute("supplier", supplier);
        model.addAttribute("activePage", "manager-suppliers");
        model.addAttribute("pageTitle", "Chi tiết Nhà cung cấp");

        return "manager/manager_supplier_detail";
    }

    @org.springframework.web.bind.annotation.GetMapping("/suppliers/create")
    public String createSupplierForm(Model model) {
        Supplier supplier = new Supplier();
        supplier.setActive(true); // Mặc định khi tạo mới là trạng thái Hoạt động

        model.addAttribute("supplier", supplier);
        model.addAttribute("activePage", "manager-suppliers");
        model.addAttribute("pageTitle", "Thêm mới Nhà cung cấp");
        return "manager/manager_supplier_form";
    }

    @org.springframework.web.bind.annotation.GetMapping("/suppliers/edit/{id}")
    public String editSupplierForm(@org.springframework.web.bind.annotation.PathVariable("id") Integer id,
            Model model) {
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier == null) {
            return "redirect:/manager/suppliers";
        }

        model.addAttribute("supplier", supplier);
        model.addAttribute("activePage", "manager-suppliers");
        model.addAttribute("pageTitle", "Chỉnh sửa Nhà cung cấp");
        return "manager/manager_supplier_form";
    }

    @org.springframework.web.bind.annotation.PostMapping("/suppliers/save")
    public String saveSupplier(
            @org.springframework.web.bind.annotation.ModelAttribute("supplier") Supplier supplier,
            Model model) {

        // Sinh mã nếu người dùng bỏ trống
        if (supplier.getCode() == null || supplier.getCode().trim().isEmpty()) {
            supplier.setCode("SUP-" + (System.currentTimeMillis() % 500));
        }

        String errorMessage = null;

        // 1. Kiểm tra trùng Mã
        Supplier existingCode = supplierRepository.findByCode(supplier.getCode());
        if (existingCode != null && existingCode.getId() != supplier.getId()) {
            errorMessage = "Mã nhà cung cấp (" + supplier.getCode() + ") đã tồn tại!";
        }
        // 2. Kiểm tra trùng Email
        else if (supplier.getEmail() != null && !supplier.getEmail().isEmpty()) {
            Supplier existingEmail = supplierRepository.findByEmail(supplier.getEmail());
            if (existingEmail != null && existingEmail.getId() != supplier.getId()) {
                errorMessage = "Email này đã được sử dụng!";
            }
        }
        // 3. Kiểm tra trùng Số điện thoại
        else if (supplier.getPhone() != null && !supplier.getPhone().isEmpty()) {
            Supplier existingPhone = supplierRepository.findByPhone(supplier.getPhone());
            if (existingPhone != null && existingPhone.getId() != supplier.getId()) {
                errorMessage = "Số điện thoại này đã được sử dụng!";
            }
        }
        // 4. Kiểm tra trùng Địa chỉ
        else if (supplier.getAddress() != null && !supplier.getAddress().isEmpty()) {
            Supplier existingAddress = supplierRepository.findByAddress(supplier.getAddress());
            if (existingAddress != null && existingAddress.getId() != supplier.getId()) {
                errorMessage = "Địa chỉ này đã được đăng ký cho nhà cung cấp khác!";
            }
        }
        // 5. Kiểm tra trùng Tên nhà cung cấp
        else if (supplier.getName() != null && !supplier.getName().trim().isEmpty()) {
            Supplier existingName = supplierRepository.findByName(supplier.getName().trim());
            if (existingName != null && existingName.getId() != supplier.getId()) {
                errorMessage = "Tên nhà cung cấp này đã tồn tại trong hệ thống!";
            }
        }

        // NẾU PHÁT HIỆN CÓ LỖI -> ĐÁ NGƯỢC VỀ FORM HIỆN TẠI VÀ GIỮ NGUYÊN DỮ LIỆU
        if (errorMessage != null) {
            model.addAttribute("errorMessage", errorMessage);
            model.addAttribute("supplier", supplier); // Dòng lệnh phép thuật giúp lưu lại tất cả chữ bạn vừa gõ
            model.addAttribute("activePage", "manager-suppliers");
            model.addAttribute("pageTitle", supplier.getId() == 0 ? "Thêm mới Nhà cung cấp" : "Chỉnh sửa Nhà cung cấp");

            return "manager/manager_supplier_form"; // Trả thẳng về HTML
        }

        // Nếu mọi thứ đều hợp lệ -> Lưu xuống Database và ra ngoài danh sách
        supplierRepository.save(supplier);
        return "redirect:/manager/suppliers";
    }
}