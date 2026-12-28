package com.ems.bookingservice.dto;

import com.ems.bookingservice.enums.EventReservationStatus;

import java.time.LocalDateTime;

public record EventReservationResponse(
        String reservationId,
        String eventId,
        int seatCount,
        EventReservationStatus status,
        LocalDateTime createdAt
) {

}
