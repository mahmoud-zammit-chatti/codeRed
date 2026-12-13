package com.mahmoud.dispatch_service.Services;

import com.mahmoud.dispatch_service.DTO.CreateUnitRequest;
import com.mahmoud.dispatch_service.DTO.UnitResponse;
import com.mahmoud.dispatch_service.DTO.UpdateUnitRequest;
import com.mahmoud.dispatch_service.Exceptions.DuplicateUnitCodeException;
import com.mahmoud.dispatch_service.Exceptions.InvalidUnitStatusTransitionException;
import com.mahmoud.dispatch_service.Exceptions.StationNotFoundException;
import com.mahmoud.dispatch_service.Exceptions.UnitNotFoundException;
import com.mahmoud.dispatch_service.Models.Station;
import com.mahmoud.dispatch_service.Models.Unit;
import com.mahmoud.dispatch_service.Models.UnitStatus;
import com.mahmoud.dispatch_service.Models.UnitStatusChange;
import com.mahmoud.dispatch_service.Models.UnitType;
import com.mahmoud.dispatch_service.Repositories.StationRepo;
import com.mahmoud.dispatch_service.Repositories.UnitRepo;
import com.mahmoud.dispatch_service.Repositories.UnitStatusChangeRepo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class UnitService {
    private static final Map<UnitStatus, Set<UnitStatus>> ALLOWED_STATUS_TRANSITIONS = Map.of(
            UnitStatus.READY, Set.of(UnitStatus.OUT_OF_SERVICE),
            UnitStatus.OUT_OF_SERVICE, Set.of(UnitStatus.READY));

    private final UnitRepo unitRepo;
    private final StationRepo stationRepo;
    private final UnitStatusChangeRepo unitStatusChangeRepo;

    public UnitService(UnitRepo unitRepo, StationRepo stationRepo, UnitStatusChangeRepo unitStatusChangeRepo) {
        this.unitRepo = unitRepo;
        this.stationRepo = stationRepo;
        this.unitStatusChangeRepo = unitStatusChangeRepo;
    }

    public UnitResponse createUnit(CreateUnitRequest request) {
        String unitCode = request.getUnitCode().trim();
        if (unitRepo.existsByUnitCode(unitCode)) {
            throw new DuplicateUnitCodeException(unitCode);
        }
        Station station = getStation(request.getStationId());
        Unit unit = Unit.builder()
                .unitCode(unitCode)
                .unitType(request.getUnitType())
                .station(station)
                .unitStatus(request.getUnitStatus())
                .build();
        return toResponse(saveUnit(unit, null));
    }

    public UnitResponse getUnit(UUID unitId) {
        return toResponse(getUnitEntity(unitId));
    }

    public List<UnitResponse> getUnits(UnitType unitType, UUID stationId, UnitStatus unitStatus) {
        if (stationId != null) {
            getStation(stationId);
        }
        return unitRepo.findFiltered(unitType, stationId, unitStatus).stream()
                .map(this::toResponse)
                .toList();
    }

    public UnitResponse updateUnit(UUID unitId, UpdateUnitRequest request) {
        Unit unit = getUnitEntity(unitId);
        if (request.getUnitCode() != null) {
            String unitCode = request.getUnitCode().trim();
            if (!unitCode.equals(unit.getUnitCode()) && unitRepo.existsByUnitCode(unitCode)) {
                throw new DuplicateUnitCodeException(unitCode);
            }
            unit.setUnitCode(unitCode);
        }
        if (request.getUnitType() != null) {
            unit.setUnitType(request.getUnitType());
        }
        if (request.getStationId() != null) {
            unit.setStation(getStation(request.getStationId()));
        }
        return toResponse(saveUnit(unit, unitId));
    }

    @Transactional
    public void takeOutOfService(UUID unitId, String actor, String reason) {
        transition(unitId, UnitStatus.OUT_OF_SERVICE, actor, reason);
    }

    @Transactional
    public void markReady(UUID unitId, String actor, String reason) {
        transition(unitId, UnitStatus.READY, actor, reason);
    }

    private void transition(UUID unitId, UnitStatus nextStatus, String actor, String reason) {
        if (actor == null || actor.isBlank()) {
            throw new IllegalArgumentException("Authenticated actor is required for a unit status change");
        }
        Unit unit = getUnitEntityForUpdate(unitId);
        UnitStatus currentStatus = unit.getUnitStatus();
        if (!ALLOWED_STATUS_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(nextStatus)) {
            throw new InvalidUnitStatusTransitionException(
                    "Cannot transition unit from " + currentStatus + " to " + nextStatus);
        }
        unit.setUnitStatus(nextStatus);
        unitRepo.save(unit);
        unitStatusChangeRepo.save(UnitStatusChange.builder()
                .unit(unit)
                .actor(actor)
                .oldStatus(currentStatus)
                .newStatus(nextStatus)
                .changedAt(Instant.now())
                .reason(reason == null || reason.isBlank() ? null : reason.trim())
                .build());
    }

    private Station getStation(UUID stationId) {
        return stationRepo.findById(stationId)
                .orElseThrow(() -> new StationNotFoundException("Station not found"));
    }

    private Unit saveUnit(Unit unit, UUID currentUnitId) {
        try {
            return unitRepo.save(unit);
        } catch (DataIntegrityViolationException exception) {
            boolean duplicateCode = currentUnitId == null
                    ? unitRepo.existsByUnitCode(unit.getUnitCode())
                    : unitRepo.existsByUnitCodeAndIdNot(unit.getUnitCode(), currentUnitId);
            if (duplicateCode) {
                throw new DuplicateUnitCodeException(unit.getUnitCode());
            }
            throw exception;
        }
    }

    private Unit getUnitEntity(UUID unitId) {
        return unitRepo.findById(unitId)
                .orElseThrow(() -> new UnitNotFoundException("Unit not found"));
    }

    private Unit getUnitEntityForUpdate(UUID unitId) {
        return unitRepo.findByIdForUpdate(unitId)
                .orElseThrow(() -> new UnitNotFoundException("Unit not found"));
    }

    private UnitResponse toResponse(Unit unit) {
        return UnitResponse.builder()
                .id(unit.getId())
                .unitCode(unit.getUnitCode())
                .unitType(unit.getUnitType())
                .stationId(unit.getStation().getId())
                .unitStatus(unit.getUnitStatus())
                .operationallyAvailable(unit.getUnitStatus() == UnitStatus.READY)
                .build();
    }
}