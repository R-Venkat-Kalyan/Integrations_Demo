package com.ems.bookingservice.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateBookingRequest(
        @NotBlank
        String customerId,
        @NotBlank
        String eventId,
        @NotNull
        @Positive
        Integer seatCount
) {}
