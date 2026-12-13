package com.mahmoud.dispatch_service.DTO;

import com.mahmoud.dispatch_service.Models.UnitStatus;
import com.mahmoud.dispatch_service.Models.UnitType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitResponse {
    private UUID id;
    private String unitCode;
    private UnitType unitType;
    private UUID stationId;
    private UnitStatus unitStatus;
    private boolean operationallyAvailable;
}