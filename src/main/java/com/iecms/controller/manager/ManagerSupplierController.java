package com.iecms.controller.manager;

import com.iecms.entity.Supplier;
import com.iecms.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
            Model model) {

        // 1. Lọc dữ liệu từ Database
        List<Supplier> suppliers = supplierRepository.searchSuppliers(query, status);

        // 2. Trả danh sách và các giá trị tìm kiếm về lại màn hình
        model.addAttribute("suppliers", suppliers);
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
    public String getSupplierDetail(@org.springframework.web.bind.annotation.PathVariable("id") Integer id, Model model) {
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
    public String editSupplierForm(@org.springframework.web.bind.annotation.PathVariable("id") Integer id, Model model) {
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
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {

        // Sinh mã nếu người dùng bỏ trống
        if (supplier.getCode() == null || supplier.getCode().trim().isEmpty()) {
            supplier.setCode("SUP-" + (System.currentTimeMillis() % 500));
        }

        // Xác định trang để quay lại nếu có lỗi
        String errorRedirect = supplier.getId() == 0 ? "redirect:/manager/suppliers/create" : "redirect:/manager/suppliers/edit/" + supplier.getId();

        // 1. Kiểm tra trùng Mã
        Supplier existingCode = supplierRepository.findByCode(supplier.getCode());
        if (existingCode != null && existingCode.getId() != supplier.getId()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mã nhà cung cấp (" + supplier.getCode() + ") đã tồn tại!");
            return errorRedirect;
        }

        // 2. Kiểm tra trùng Email
        if (supplier.getEmail() != null && !supplier.getEmail().isEmpty()) {
            Supplier existingEmail = supplierRepository.findByEmail(supplier.getEmail());
            if (existingEmail != null && existingEmail.getId() != supplier.getId()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Email này đã được sử dụng!");
                return errorRedirect;
            }
        }

        // 3. Kiểm tra trùng Số điện thoại
        if (supplier.getPhone() != null && !supplier.getPhone().isEmpty()) {
            Supplier existingPhone = supplierRepository.findByPhone(supplier.getPhone());
            if (existingPhone != null && existingPhone.getId() != supplier.getId()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Số điện thoại này đã được sử dụng!");
                return errorRedirect;
            }
        }

        // 4. Kiểm tra trùng Địa chỉ
        if (supplier.getAddress() != null && !supplier.getAddress().isEmpty()) {
            Supplier existingAddress = supplierRepository.findByAddress(supplier.getAddress());
            if (existingAddress != null && existingAddress.getId() != supplier.getId()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Địa chỉ này đã được đăng ký cho nhà cung cấp khác!");
                return errorRedirect;
            }
        }

        // 5. Kiểm tra trùng Tên nhà cung cấp
        if (supplier.getName() != null && !supplier.getName().trim().isEmpty()) {
            Supplier existingName = supplierRepository.findByName(supplier.getName().trim());
            if (existingName != null && existingName.getId() != supplier.getId()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Tên nhà cung cấp này đã tồn tại trong hệ thống!");
                return errorRedirect;
            }
        }

//        // 6. Kiểm tra trùng Tên người liên hệ
//        if (supplier.getContactName() != null && !supplier.getContactName().trim().isEmpty()) {
//            Supplier existingContact = supplierRepository.findByContactName(supplier.getContactName().trim());
//            if (existingContact != null && existingContact.getId() != supplier.getId()) {
//                redirectAttributes.addFlashAttribute("errorMessage", "Tên người liên hệ này đã được đăng ký cho nhà cung cấp khác!");
//                return errorRedirect;
//            }
//        }

        // Nếu qua hết các vòng kiểm tra thì tiến hành lưu
        supplierRepository.save(supplier);
        return "redirect:/manager/suppliers";
    }
}