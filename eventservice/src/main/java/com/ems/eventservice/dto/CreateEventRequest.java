package com.ems.eventservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateEventRequest(
        @NotBlank
        String eventId,

        @NotBlank
        String eventName,

        @NotBlank
        String venue,

        @NotNull
        @Positive
        Integer totalSeats
) {
}
