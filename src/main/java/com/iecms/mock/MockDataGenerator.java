//package com.iecms.mock;
//
//import com.iecms.entity.Partner;
//import com.iecms.entity.SalesOrder;
//import com.iecms.entity.SalesOrder.SoStatus;
//import com.iecms.entity.User;
//import net.datafaker.Faker;
//
//import java.time.LocalDateTime;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Locale;
//import java.util.Random;
//
//public class MockDataGenerator {
//    private static final Faker faker = new Faker(new Locale("vi", "VN"));
//    private static final Random random = new Random();
//
//    public static void main(String[] args) {
//        // 1. Tạo danh sách dữ liệu nền Mock
//        List<User> mockUsers = generateMockUsers(5);
//        List<Partner> mockPartners = generateMockPartners(3);
//
//        // 2. Tạo danh sách Sales Orders ngẫu nhiên dựa trên dữ liệu nền
//        List<SalesOrder> mockOrders = generateMockSalesOrders(20, mockUsers, mockPartners);
//
//        // In thử kết quả kiểm tra
//        System.out.println("--- ĐÃ MOCK THÀNH CÔNG " + mockOrders.size() + " ĐƠN HÀNG SO ---");
//        for (SalesOrder so : mockOrders) {
//            System.out.printf("Mã: %s | Đối tác: %s | Trạng thái: %s | Người tạo: %s%n",
//                    so.getCode(), so.getPartner().getName(), so.getStatus(), so.getCreatedBy().getEmail());
//        }
//    }
//
//    // Sinh Mock Users
//    public static List<User> generateMockUsers(int count) {
//        List<User> users = new ArrayList<>();
//        for (int i = 1; i <= count; i++) {
//            String firstName = faker.name().firstName();
//            String lastName = faker.name().lastName();
//            String fullName = lastName + " " + firstName;
//
//            User user = new User();
//            user.setId(i);
//            user.setFullName(fullName);
//            user.setEmail(faker.expression("#{letterify '" + firstName.toLowerCase() + "'}." + lastName.toLowerCase() + "@iecms.com"));
//            users.add(user);
//        }
//        return users;
//    }
//
//    // Sinh Mock Partners (Đối tác nhận hàng)
//    public static List<Partner> generateMockPartners(int count) {
//        List<Partner> partners = new ArrayList<>();
//        for (int i = 1; i <= count; i++) {
//            Partner partner = new Partner();
//            partner.setId(i);
//            partner.setCode("PART-" + String.format("%03d", i));
//            partner.setName(faker.company().name()); // Tên công ty Việt Nam ngẫu nhiên
//            partners.add(partner);
//        }
//        return partners;
//    }
//
//    // Sinh Mock Sales Orders liên kết động
//    public static List<SalesOrder> generateMockSalesOrders(int count, List<User> users, List<Partner> partners) {
//        List<SalesOrder> orders = new ArrayList<>();
//        SoStatus[] statuses = SoStatus.values(); // Lấy tất cả các trạng thái trong Enum
//
//        for (int i = 1; i <= count; i++) {
//            // Lấy ngẫu nhiên dữ liệu quan hệ
//            Partner randomPartner = partners.get(random.nextInt(partners.size()));
//            User creator = users.get(random.nextInt(users.size()));
//            SoStatus randomStatus = statuses[random.nextInt(statuses.length)];
//
//            User approver = (randomStatus != SoStatus.PENDING && randomStatus != SoStatus.REJECTED)
//                    ? users.get(random.nextInt(users.size())) : null;
//
//            // Chỉ trạng thái đang lấy hoặc đã lấy hàng mới có nhân viên kho (Picker)
//            User picker = (randomStatus == SoStatus.PICKING || randomStatus == SoStatus.PICKED || randomStatus == SoStatus.COMPLETED)
//                    ? users.get(random.nextInt(users.size())) : null;
//
//            // Xử lý lý do hủy nếu đơn bị REJECTED
//            String cancelReason = (randomStatus == SoStatus.REJECTED)
//                    ? faker.options().option("Đối tác hủy đơn", "Sai thông tin mặt hàng", "Kho hết hàng đáp ứng") : null;
//
//            // Dùng Builder tạo SalesOrder
//            SalesOrder order = SalesOrder.builder()
//                    .id(i)
//                    .code("SO-2026-" + String.format("%04d", i))
//                    .partner(randomPartner)
//                    .createdBy(creator)
//                    .approvedBy(approver)
//                    .pickedBy(picker)
//                    .status(randomStatus)
//                    .cancelReason(cancelReason)
//                    .createdAt(faker.date().past(30, java.util.concurrent.TimeUnit.DAYS).toLocalDateTime()) // Ngẫu nhiên trong 30 ngày qua
//                    .build();
//
//            orders.add(order);
//        }
//        return orders;
//    }
//}