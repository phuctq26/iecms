package com.iecms.service;

import com.iecms.entity.SystemAction;
import com.iecms.entity.SystemLog;
import com.iecms.repository.SystemActionRepository;
import com.iecms.repository.SystemLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemLogService {

    private final SystemLogRepository systemLogRepo;
    private final SystemActionRepository systemActionRepo;

    // SỬA TẠI ĐÂY: Đổi String actionType sang List<String> actionTypes
    public Page<SystemLog> getFilteredSystemLogs(String startDateStr, String endDateStr, List<String> actionTypes,
                                                 String performedBy, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        if (startDateStr != null && !startDateStr.isEmpty()) {
            startDateTime = LocalDate.parse(startDateStr).atStartOfDay(); // 00:00:00
        }
        if (endDateStr != null && !endDateStr.isEmpty()) {
            endDateTime = LocalDate.parse(endDateStr).atTime(LocalTime.MAX); // 23:59:59.999999
        }

        // Nếu mảng truyền xuống rỗng hoặc chỉ chứa chuỗi trống (do tùy chọn "Tất cả"), chuyển nó về null để Query nhận diện
        if (actionTypes != null && (actionTypes.isEmpty() || (actionTypes.size() == 1 && actionTypes.get(0).isEmpty()))) {
            actionTypes = null;
        }

        return systemLogRepo.filterSystemLogs(startDateTime, endDateTime, actionTypes, performedBy, pageable);
    }

    @Transactional
    public void saveLog(SystemLog log) {
        if (log.getAction() == null || log.getAction().getName() == null || log.getAction().getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Action or Action Name cannot be empty!");
        }

        String actionName = log.getAction().getName().trim();

        SystemAction action = systemActionRepo.findByName(actionName)
                .orElseGet(() -> systemActionRepo.save(
                        SystemAction.builder()
                                .name(actionName)
                                .build()
                ));

        log.setAction(action);
        systemLogRepo.save(log);
    }

    /** Đếm số lượt đăng nhập thành công trong ngày hôm nay */
    public long countTodayLogins() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay   = LocalDate.now().atTime(LocalTime.MAX);
        return systemLogRepo.countTodayLogins(startOfDay, endOfDay);
    }

    /** Lấy danh sách log gần nhất */
    public List<SystemLog> getRecentLogs(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return systemLogRepo.findRecentLogs(pageable);
    }
}