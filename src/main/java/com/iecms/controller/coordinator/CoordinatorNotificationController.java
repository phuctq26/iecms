package com.iecms.controller.coordinator;

import com.iecms.entity.Notification;
import com.iecms.entity.User;
import com.iecms.repository.NotificationRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/coordinator")
@RequiredArgsConstructor
public class CoordinatorNotificationController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @GetMapping("/notifications")
    public String showNotifications(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) List<String> actionTypes,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            Authentication authentication,
            Model model) {

        User user = userRepository.findByEmail(authentication.getName()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        try {
            if (startDate != null && !startDate.isEmpty()) {
                startDateTime = LocalDate.parse(startDate, formatter).atStartOfDay();
            }
            if (endDate != null && !endDate.isEmpty()) {
                endDateTime = LocalDate.parse(endDate, formatter).atTime(23, 59, 59);
            }
        } catch (Exception e) {
            // Ignore parse errors
        }

        List<Notification.NotificationEventType> roleTypes = Arrays.asList(
            Notification.NotificationEventType.PO_REJECTED,
            Notification.NotificationEventType.PO_READY_TO_RECEIVE,
            Notification.NotificationEventType.SO_REJECTED,
            Notification.NotificationEventType.SO_READY_TO_PICK,
            Notification.NotificationEventType.SO_CANCELLED,
            Notification.NotificationEventType.SO_SHORT_PICK_EXCEPTION,
            Notification.NotificationEventType.SKU_LOW_STOCK,
            Notification.NotificationEventType.REPLENISHMENT_REQUEST
        );

        List<Notification.NotificationEventType> selectedTypes;
        if (actionTypes == null || actionTypes.isEmpty()) {
            selectedTypes = roleTypes;
        } else {
            selectedTypes = actionTypes.stream()
                    .map(type -> {
                        try {
                            return Notification.NotificationEventType.valueOf(type);
                        } catch (Exception e) {
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.toList());
            if (selectedTypes.isEmpty()) {
                selectedTypes = roleTypes;
            }
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Notification> notificationPage = notificationRepository.findFilteredNotifications(
                user.getId(), startDateTime, endDateTime, selectedTypes, pageable
        );

        model.addAttribute("notifications", notificationPage.getContent());
        model.addAttribute("notificationPage", notificationPage);



        // For filter dropdowns
        model.addAttribute("allActionTypes", roleTypes);
        model.addAttribute("selectedActions", actionTypes);
        model.addAttribute("activePage", "notifications");

        return "coordinator/notifications";
    }
    @GetMapping("/notifications/{id}")
    public String viewNotification(@PathVariable Integer id){
        return "redirect:" + notificationService.markIsReadAndGetUrl(id);
    }
}
