package com.ems.bookingservice.dto;

public record EventResponse(
        String eventId,
        String eventName,
        String venue,
        int totalSeats,
        int availableSeats
) {}
