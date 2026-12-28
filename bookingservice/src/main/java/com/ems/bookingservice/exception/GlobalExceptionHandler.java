package com.ems.bookingservice.exception;

import com.ems.bookingservice.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI(), Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request){
        log.error("Unexpected error while processing request: {}",
                request.getRequestURI(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An Unexpected error Occurred", request.getRequestURI(), Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArguments(IllegalArgumentException ex, HttpServletRequest request){
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI(), Map.of());
    }

    @ExceptionHandler(BookingAlreadyCancelledException.class)
    public ResponseEntity<ApiError> handleAlreadyCancelledBooking(BookingAlreadyCancelledException ex, HttpServletRequest request){
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI(), Map.of());
    }

//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<ApiError> handleInvalidMethodArguments(MethodArgumentNotValidException ex,HttpServletRequest request){
//        return buildResponse(HttpStatus.BAD_REQUEST, "Request validation failed", request.getRequestURI(), Map.of());
//    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleInvalidMethodArguments(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> details = ex.getBindingResult()
                .getFieldErrors().stream().collect(Collectors.toMap(
                        FieldError::getField, error -> error.getDefaultMessage() != null
                                ? error.getDefaultMessage() : "Invalid value", (existing, replacement) -> existing
                ));

        return buildResponse(HttpStatus.BAD_REQUEST, "Request validation failed", request.getRequestURI(), details);
    }

    private ResponseEntity<ApiError> buildResponse(HttpStatus status, String message,
                                                   String path, Map<String, String> details) {

        ApiError error = new ApiError(LocalDateTime.now(), status.value(),
                status.getReasonPhrase(), message, path, details);

        return ResponseEntity.status(status).body(error);
    }

}
