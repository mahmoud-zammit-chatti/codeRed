package com.mahmoud.dispatch_service.DTO;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.mahmoud.dispatch_service.Models.UnitStatus;
import com.mahmoud.dispatch_service.Models.UnitType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
public class CreateUnitRequest {
    @NotBlank
    @Size(max = 255)
    private String unitCode;

    @NotNull
    private UnitType unitType;

    @NotNull
    private UUID stationId;

    @NotNull
    private UnitStatus unitStatus = UnitStatus.READY;

    @AssertTrue(message = "Initial unit status cannot be ASSIGNED")
    public boolean isInitialStatusAllowed() {
        return unitStatus == null || unitStatus != UnitStatus.ASSIGNED;
    }

    @Builder
    public CreateUnitRequest(String unitCode, UnitType unitType, UUID stationId, UnitStatus unitStatus) {
        this.unitCode = unitCode;
        this.unitType = unitType;
        this.stationId = stationId;
        this.unitStatus = unitStatus == null ? UnitStatus.READY : unitStatus;
    }

    @JsonAnySetter
    public void rejectUnknownProperty(String property, Object value) {
        throw new IllegalArgumentException("Unknown unit creation property: " + property);
    }
}