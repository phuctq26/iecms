package com.iecms.service;

import com.iecms.entity.SystemLog;
import com.iecms.repository.SystemLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class SystemLogService {

    @Autowired
    private SystemLogRepository systemLogRepo;

    public Page<SystemLog> getFilteredSystemLogs(String startDateStr, String endDateStr, String actionType, String performedBy, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        // Ép kiểu từ chuỗi "yyyy-MM-dd" sang LocalDateTime để truy vấn chính xác mốc thời gian
        if (startDateStr != null && !startDateStr.isEmpty()) {
            startDateTime = LocalDate.parse(startDateStr).atStartOfDay(); // 00:00:00
        }
        if (endDateStr != null && !endDateStr.isEmpty()) {
            endDateTime = LocalDate.parse(endDateStr).atTime(LocalTime.MAX); // 23:59:59.999999
        }

        return systemLogRepo.filterSystemLogs(startDateTime, endDateTime, actionType, performedBy, pageable);
    }
}