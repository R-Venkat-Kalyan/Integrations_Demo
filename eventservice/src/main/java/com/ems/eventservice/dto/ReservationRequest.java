package com.ems.eventservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationRequest(

        @NotBlank
        String eventId,

        @NotNull
        @Positive
        Integer seatCount
) {}
