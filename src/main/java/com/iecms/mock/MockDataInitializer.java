package com.iecms.mock;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.Supplier;
import com.iecms.entity.User;
import com.iecms.repository.PORepository;
import com.iecms.repository.SupplierRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MockDataInitializer implements CommandLineRunner {

    private final PORepository poRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final Faker faker = new Faker();

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Tránh trùng lặp: Nếu DB đã có data rồi thì không chèn nữa
        if (poRepository.count() > 0) {
            System.out.println(">>> Database đã có dữ liệu PurchaseOrder. Bỏ qua việc tạo mock data.");
            return;
        }

        // 1. Chuẩn bị dữ liệu Supplier và User mẫu
        Supplier supplier = supplierRepository.findById(1)
                .orElseGet(() -> supplierRepository.save(Supplier.builder().code("SUP-DEFAULT").name("Nhà cung cấp Tổng hợp Toàn Cầu").build()));

        User coordinate = userRepository.findById(9).orElse(null);
        User manager = userRepository.findById(7).orElse(null);
        User staff = userRepository.findById(4).orElse(null);

        if (coordinate == null || manager == null || staff == null) {
            System.out.println(">>> Thử tìm kiếm user mock thất bại. Bỏ qua việc tạo mock data.");
            return;
        }

        List<PurchaseOrder> mockOrders = new ArrayList<>();

        // 2. Vòng lặp tạo 100 PurchaseOrder
        for (int i = 1; i <= 100; i++) {
            // Chọn ngẫu nhiên trạng thái đơn hàng
            PurchaseOrder.PoStatus randomStatus = faker.options().option(PurchaseOrder.PoStatus.class);

            String rejectReason = null;
            User approvedBy = null;
            User receivedBy = null;

            // Xử lý logic logic thực tế dựa trên Status
            if (randomStatus == PurchaseOrder.PoStatus.REJECTED) {
                rejectReason = faker.lorem().maxLengthSentence(50); // Lý do từ chối ngẫu nhiên
                approvedBy = manager;
            } else if (randomStatus == PurchaseOrder.PoStatus.APPROVED || randomStatus == PurchaseOrder.PoStatus.RECEIVING) {
                approvedBy = manager;
            } else if (randomStatus == PurchaseOrder.PoStatus.COMPLETED) {
                approvedBy = manager;
                receivedBy = staff;
            }

            PurchaseOrder po = PurchaseOrder.builder()
                    .code("PO-2026-" + String.format("%04d", i)) // PO-2026-0001 đến PO-2026-0100
                    .supplier(supplier)
                    .createdBy(coordinate)
                    .approvedBy(approvedBy)
                    .receivedBy(receivedBy)
                    .status(randomStatus)
                    .rejectReason(rejectReason)
                    .createdAt(LocalDateTime.now().minusDays(faker.number().numberBetween(0, 60)))
                    .build();

            mockOrders.add(po);
        }

        poRepository.saveAll(mockOrders);
    }
}