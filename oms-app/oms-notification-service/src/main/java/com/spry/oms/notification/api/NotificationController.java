package com.spry.oms.notification.api;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(OmsApiPaths.NOTIFICATIONS)
public class NotificationController {
    private final NotificationRepository notificationRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationView>>> byCustomer(@RequestParam(required = true) Long customerId) {
        List<NotificationView> list = notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(n -> new NotificationView(n.getId(), n.getMessage(), n.getCreatedAt()))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(list, "Notifications fetched"));
    }

    public record NotificationView(Long id, String message, java.time.Instant createdAt) {
    }
}
