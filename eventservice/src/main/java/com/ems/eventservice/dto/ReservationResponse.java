package com.ems.eventservice.dto;

import com.ems.eventservice.enums.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        String reservationId,
        String eventId,
        int seatCount,
        ReservationStatus status,
        LocalDateTime createdAt
) {}
