package com.bookmyshow.movieservice.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "seats", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"show_id", "seat_number"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    private String seatNumber;   // e.g. A1, B5, C12

    @Enumerated(EnumType.STRING)
    private SeatCategory category = SeatCategory.REGULAR;

    @Enumerated(EnumType.STRING)
    private SeatStatus status = SeatStatus.AVAILABLE;

    public enum SeatCategory { REGULAR, PREMIUM, VIP }
    public enum SeatStatus   { AVAILABLE, BOOKED }
}
