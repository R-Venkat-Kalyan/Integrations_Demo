package com.ems.eventservice.entity;

import com.ems.eventservice.enums.ReservationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
@Getter
@Setter
@NoArgsConstructor
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String reservationId;

//    @JoinColumn(name = "event_id", referencedColumnName = "event_id", nullable = false)
    @ManyToOne
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private int seatCount;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Reservation(String reservationId, Event event, int seatCount, ReservationStatus status) {
        this.reservationId = reservationId;
        this.event = event;
        this.seatCount = seatCount;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }
}
