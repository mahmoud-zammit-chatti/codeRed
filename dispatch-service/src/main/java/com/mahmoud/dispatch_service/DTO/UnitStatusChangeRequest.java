package com.mahmoud.dispatch_service.DTO;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UnitStatusChangeRequest {
    @Size(max = 1000)
    private String reason;
}
