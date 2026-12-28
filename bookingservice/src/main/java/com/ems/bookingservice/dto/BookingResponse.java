package com.ems.bookingservice.dto;

import com.ems.bookingservice.enums.BookingStatus;

import java.time.LocalDateTime;

public record BookingResponse(

        String bookingId,
        String customerId,
        String eventId,
        int seatCount,
        String reservationId,
        BookingStatus status,
        LocalDateTime createdAt

) {}
