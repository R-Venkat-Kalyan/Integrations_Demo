package com.ems.bookingservice.entity;

import com.ems.bookingservice.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;



@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String bookingId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String eventId;

    private int seatCount;

    @Column(nullable = false)
    private String reservationId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private BookingStatus bookingStatus;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Booking(String bookingId, String customerId,
                   String eventId, int seatCount, BookingStatus bookingStatus,
                   String reservationId) {
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.eventId = eventId;
        this.seatCount = seatCount;
        this.bookingStatus = bookingStatus;
        this.reservationId = reservationId;
        this.createdAt = LocalDateTime.now();
    }
}
