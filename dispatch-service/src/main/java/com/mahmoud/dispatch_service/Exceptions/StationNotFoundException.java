package com.mahmoud.dispatch_service.Exceptions;

public class StationNotFoundException extends RuntimeException {
    public StationNotFoundException(String message) {
        super(message);
    }
}