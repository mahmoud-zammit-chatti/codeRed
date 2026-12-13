package com.mahmoud.dispatch_service.Config;

import com.mahmoud.dispatch_service.Exceptions.ApiError;
import com.mahmoud.dispatch_service.Exceptions.ErrorDetails;
import com.mahmoud.dispatch_service.Exceptions.StationNotFoundException;
import com.mahmoud.dispatch_service.Exceptions.UnitConflictException;
import com.mahmoud.dispatch_service.Exceptions.UnitNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.ArrayList;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(StationNotFoundException.class)
    public ResponseEntity<ApiError> handleStationNotFoundException(StationNotFoundException ex) {
        return notFound(ex.getMessage());
    }

    @ExceptionHandler(UnitNotFoundException.class)
    public ResponseEntity<ApiError> handleUnitNotFoundException(UnitNotFoundException ex) {
        return notFound(ex.getMessage());
    }

    @ExceptionHandler(UnitConflictException.class)
    public ResponseEntity<ApiError> handleConflictException(UnitConflictException ex) {
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .message(ex.getMessage())
                .errorCode(HttpStatus.CONFLICT.value())
                .errorLabel(HttpStatus.CONFLICT.name())
                .details(new ArrayList<>())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    private ResponseEntity<ApiError> notFound(String message) {
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .message(message)
                .errorCode(HttpStatus.NOT_FOUND.value())
                .errorLabel(HttpStatus.NOT_FOUND.name())
                .details(new ArrayList<>())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleInvalidInputException(MethodArgumentNotValidException ex) {
        ArrayList<ErrorDetails> details = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                details.add(new ErrorDetails(error.getField(), error.getDefaultMessage())));

        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .message("Invalid input")
                .errorCode(HttpStatus.BAD_REQUEST.value())
                .errorLabel(HttpStatus.BAD_REQUEST.name())
                .details(details)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);
    }
}