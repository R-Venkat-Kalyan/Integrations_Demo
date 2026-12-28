package com.ems.eventservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdateEventRequest(

        @NotBlank
        String eventName,

        @NotBlank
        String venue,

        @Positive
        @NotNull
        Integer totalSeats

) {}
