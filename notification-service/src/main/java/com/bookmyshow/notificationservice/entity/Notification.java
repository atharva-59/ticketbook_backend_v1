package com.bookmyshow.notificationservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    private Long bookingId;

    // ✅ Phase 2: stored as String so Kafka events can pass free-text type
    @Column(nullable = false)
    private String type;

    private String subject;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    @Enumerated(EnumType.STRING)
    private NotificationStatus status;

    private String failureReason;

    private LocalDateTime sentAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    public enum NotificationStatus { SENT, FAILED, PENDING }
}
