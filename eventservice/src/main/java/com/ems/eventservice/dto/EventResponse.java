package com.ems.eventservice.dto;

import java.time.LocalDateTime;

public record EventResponse(

        String eventId,
        String eventName,
        String venue,
        int totalSeats,
        int availableSeats,
        LocalDateTime createdAt

) {}
