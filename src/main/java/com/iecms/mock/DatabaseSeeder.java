//package com.iecms.mock;
//
//import com.iecms.entity.Partner;
//import com.iecms.entity.SalesOrder;
//import com.iecms.entity.User;
//import com.iecms.repository.PartnerRepository;
//import com.iecms.repository.SORepository;
//import com.iecms.repository.UserRepository;
//import lombok.RequiredArgsConstructor;
//import org.springframework.boot.CommandLineRunner;
//import org.springframework.stereotype.Component;
//
//import java.util.List;
//
//@Component
//@RequiredArgsConstructor
//public class DatabaseSeeder implements CommandLineRunner {
//
//    private final UserRepository userRepository;
//    private final PartnerRepository partnerRepository;
//    private final SORepository salesOrderRepository;
//
//    @Override
//    public void run(String... args) throws Exception {
//        System.out.println(salesOrderRepository.count());
//        if (salesOrderRepository.count() == 0) {
//            System.out.println("=== Bắt đầu khởi tạo dữ liệu ảo bằng Datafaker ===");
//
//            // Đọc lại dữ liệu vừa lưu từ DB để lấy đúng ID thực tế đã sinh tự động
//            List<User> dbUsers = userRepository.findAll();
//            List<Partner> dbPartners = partnerRepository.findAll();
//
//            // 3. Sinh Sales Orders dựa trên dữ liệu thật dưới DB và lưu
//            List<SalesOrder> orders = MockDataGenerator.generateMockSalesOrders(30, dbUsers, dbPartners);
//            orders.forEach(o -> o.setId(0));
//            salesOrderRepository.saveAll(orders);
//
//            System.out.println("=== Khởi tạo dữ liệu Mock thành công! ===");
//        }
//    }
//}
