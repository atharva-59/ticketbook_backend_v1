package com.bookmyshow.notificationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

public class NotificationDTO {

    @Data
    public static class NotificationRequest {
        @NotNull  private Long   userId;
        @NotBlank private String type;
        @NotBlank private String message;
        private Long   bookingId;
    }

    @Data
    public static class NotificationResponse {
        private Long          id;
        private Long          userId;
        private Long          bookingId;
        private String        type;
        private String        subject;      // ✅ Phase 2 addition
        private String        message;
        private String        status;
        private LocalDateTime createdAt;
    }
}
