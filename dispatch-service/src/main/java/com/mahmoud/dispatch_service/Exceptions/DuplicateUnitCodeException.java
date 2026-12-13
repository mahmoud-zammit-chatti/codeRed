package com.mahmoud.dispatch_service.Exceptions;

public class DuplicateUnitCodeException extends UnitConflictException {
    public DuplicateUnitCodeException(String unitCode) {
        super("Unit code already exists: " + unitCode);
    }
}