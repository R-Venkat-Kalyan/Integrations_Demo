package com.ems.bookingservice.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiError(
        LocalDateTime timestamp,
        int statusCode,
        String error,
        String message,
        String path,
        Map<String, String> details
)
{}
