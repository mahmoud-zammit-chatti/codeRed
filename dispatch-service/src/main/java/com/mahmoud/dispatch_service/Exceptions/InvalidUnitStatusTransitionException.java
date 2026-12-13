package com.mahmoud.dispatch_service.Exceptions;

public class InvalidUnitStatusTransitionException extends UnitConflictException {
    public InvalidUnitStatusTransitionException(String message) {
        super(message);
    }
}