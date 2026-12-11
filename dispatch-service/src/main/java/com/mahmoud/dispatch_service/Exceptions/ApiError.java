package com.mahmoud.dispatch_service.Exceptions;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;

@Data
@AllArgsConstructor
@Builder
public class ApiError {
    
    Instant timestamp;
    String message;
    int errorCode;
    String errorLabel;
    ArrayList<ErrorDetails> details;



}