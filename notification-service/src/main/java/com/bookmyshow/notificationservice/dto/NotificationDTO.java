package com.bookmyshow.notificationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

public class NotificationDTO {

    @Data
    public static class NotificationRequest {
        @NotNull  private Long   userId;
        @NotBlank private String type;       // matches NotificationType enum
        @NotBlank private String message;
        private Long   bookingId;            // optional
    }

    @Data
    public static class NotificationResponse {
        private Long              id;
        private Long              userId;
        private Long              bookingId;
        private String            type;
        private String            message;
        private String            status;
        private String            failureReason;
        private LocalDateTime     createdAt;
    }
}
