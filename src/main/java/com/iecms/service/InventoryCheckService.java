package com.iecms.service;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.InventoryItem;
import com.iecms.entity.User;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.InventoryItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryCheckService {

    private final InventoryCheckRepository checkRepo;
    private final InventoryItemRepository itemRepo;

    @Transactional(readOnly = true)
    public List<InventoryCheck> getActiveChecksForStaff(User currentUser) {
        return checkRepo.findActiveChecksForStaff(
                currentUser.getId(),
                List.of(InventoryCheck.CheckStatus.COUNTING));
    }

    @Transactional
    public void saveDraftCounts(String code, List<com.iecms.dto.SaveDraftRequest.ItemCountDTO> counts, User user) {
        InventoryCheck check = checkRepo.findAll().stream()
                .filter(c -> c.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + code));

        if (check.getStatus() != InventoryCheck.CheckStatus.COUNTING) {
            throw new IllegalStateException("Đợt kiểm kê phải ở trạng thái Đang đếm.");
        }

        if (check.getAssignedStaff() == null || check.getAssignedStaff().getId() != user.getId()) {
            throw new IllegalStateException("Bạn không được giao đếm phiếu kiểm kê này!");
        }

        List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(check.getId());
        java.util.Map<Integer, com.iecms.dto.SaveDraftRequest.ItemCountDTO> countMap = counts.stream()
                .collect(java.util.stream.Collectors.toMap(com.iecms.dto.SaveDraftRequest.ItemCountDTO::getItemId,
                        c -> c));

        for (InventoryItem item : items) {
            com.iecms.dto.SaveDraftRequest.ItemCountDTO dto = countMap.get(item.getId());
            if (dto != null) {
                if (dto.getActualQty() != null && dto.getActualQty() < 0) {
                    throw new IllegalArgumentException("Số lượng thực đếm không được phép nhỏ hơn 0.");
                }
                if (dto.getDefectiveQty() != null && dto.getDefectiveQty() < 0) {
                    throw new IllegalArgumentException("Số lượng hàng lỗi không được phép nhỏ hơn 0.");
                }
                item.setActualQty(dto.getActualQty());
                item.setDefectiveQty(dto.getDefectiveQty() != null ? dto.getDefectiveQty() : 0);
                item.setReason(dto.getReason());
                itemRepo.save(item);
            }
        }
    }

    @Transactional
    public void claimCheck(String code, User user) {
        InventoryCheck check = checkRepo.findAll().stream()
                .filter(c -> c.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + code));

        if (check.getStatus() != InventoryCheck.CheckStatus.PENDING) {
            throw new IllegalStateException("Chỉ có thể nhận đợt kiểm kê ở trạng thái Chờ kiểm.");
        }

        if (check.getAssignedStaff() != null) {
            throw new IllegalStateException("Đợt kiểm kê này đã được giao cho người khác.");
        }

        check.setAssignedStaff(user);
        check.setStatus(InventoryCheck.CheckStatus.COUNTING);
        checkRepo.save(check);
    }

    @Transactional
    public void submitCheckReport(String code, User user) {
        InventoryCheck check = checkRepo.findAll().stream()
                .filter(c -> c.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + code));

        if (check.getStatus() != InventoryCheck.CheckStatus.COUNTING) {
            throw new IllegalStateException("Phiếu kiểm kê phải ở trạng thái Đang đếm.");
        }

        if (check.getAssignedStaff() == null || check.getAssignedStaff().getId() != user.getId()) {
            throw new IllegalStateException("Bạn không được giao đếm phiếu kiểm kê này!");
        }

        List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(check.getId());

        // Kiểm tra xem tất cả sản phẩm đã được nhập số tồn thực tế chưa
        boolean anyNotCounted = items.stream()
                .anyMatch(ii -> ii.getActualQty() == null);
        if (anyNotCounted) {
            throw new IllegalStateException("Vẫn còn sản phẩm chưa nhập số liệu thực đếm.");
        }

        check.setStatus(InventoryCheck.CheckStatus.REVIEWING);
        checkRepo.save(check);
    }
}
