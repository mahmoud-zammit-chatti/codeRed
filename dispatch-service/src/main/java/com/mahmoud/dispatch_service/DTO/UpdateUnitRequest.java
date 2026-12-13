package com.mahmoud.dispatch_service.DTO;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.mahmoud.dispatch_service.Models.UnitType;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUnitRequest {
    @Pattern(regexp = ".*\\S.*", message = "must not be blank")
    @Size(max = 255)
    private String unitCode;

    private UnitType unitType;

    private UUID stationId;

    @JsonAnySetter
    public void rejectUnknownProperty(String property, Object value) {
        throw new IllegalArgumentException("Unknown unit update property: " + property);
    }
}