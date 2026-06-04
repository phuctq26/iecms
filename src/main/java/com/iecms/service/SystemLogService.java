package com.iecms.service;

import com.iecms.entity.SystemLog;
import com.iecms.repository.SystemLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemLogService {

    private final SystemLogRepository systemLogRepo;

    public Page<SystemLog> getFilteredSystemLogs(String startDateStr, String endDateStr, String actionType,
            String performedBy, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        if (startDateStr != null && !startDateStr.isEmpty()) {
            startDateTime = LocalDate.parse(startDateStr).atStartOfDay();
        }
        if (endDateStr != null && !endDateStr.isEmpty()) {
            endDateTime = LocalDate.parse(endDateStr).atTime(LocalTime.MAX);
        }

        return systemLogRepo.filterSystemLogs(startDateTime, endDateTime, actionType, performedBy, pageable);
    }

    public void saveSystemLog(SystemLog log) {
        systemLogRepo.save(log);
    }

    /** Đếm số lượt đăng nhập thành công trong ngày hôm nay */
    public long countTodayLogins() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay   = LocalDate.now().atTime(LocalTime.MAX);
        return systemLogRepo.countTodayLogins(startOfDay, endOfDay);
    }

    /** Lấy danh sách log gần nhất, giới hạn số bản ghi */
    public List<SystemLog> getRecentLogs(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return systemLogRepo.findRecentLogs(pageable);
    }
}