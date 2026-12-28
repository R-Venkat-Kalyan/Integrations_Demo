package com.ems.bookingservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EventReservationRequest(
        @NotBlank
        String eventId,

        @NotNull @Positive
        Integer seatCount
) {}
