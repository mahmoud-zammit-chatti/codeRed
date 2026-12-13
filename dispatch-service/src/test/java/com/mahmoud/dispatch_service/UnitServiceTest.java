package com.mahmoud.dispatch_service;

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
import com.mahmoud.dispatch_service.Services.UnitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UnitServiceTest {
    private UnitRepo unitRepo;
    private StationRepo stationRepo;
    private UnitStatusChangeRepo unitStatusChangeRepo;
    private UnitService service;

    @BeforeEach
    void setUp() {
        unitRepo = mock(UnitRepo.class);
        stationRepo = mock(StationRepo.class);
        unitStatusChangeRepo = mock(UnitStatusChangeRepo.class);
        service = new UnitService(unitRepo, stationRepo, unitStatusChangeRepo);
    }

    @Test
    void createsUnitWithReadyAsDefaultAndReturnsOnlyResponseFields() {
        UUID stationId = UUID.randomUUID();
        Station station = Station.builder().id(stationId).build();
        when(stationRepo.findById(stationId)).thenReturn(Optional.of(station));
        when(unitRepo.save(any(Unit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UnitResponse response = service.createUnit(CreateUnitRequest.builder()
                .unitCode(" U-01 ").unitType(UnitType.POLICE).stationId(stationId).build());

        assertEquals("U-01", response.getUnitCode());
        assertEquals(stationId, response.getStationId());
        assertEquals(UnitStatus.READY, response.getUnitStatus());
        assertTrue(response.isOperationallyAvailable());
        verify(unitRepo).save(argThat(unit -> unit.getStation() == station && unit.getUnitCode().equals("U-01")));
    }

    @Test
    void rejectsDuplicateCodesAndMissingStationReferences() {
        when(unitRepo.existsByUnitCode("U-01")).thenReturn(true);
        assertThrows(DuplicateUnitCodeException.class, () -> service.createUnit(request("U-01", UUID.randomUUID())));

        UUID missingStationId = UUID.randomUUID();
        when(stationRepo.findById(missingStationId)).thenReturn(Optional.empty());
        assertThrows(StationNotFoundException.class, () -> service.createUnit(request("U-02", missingStationId)));
    }

    @Test
    void translatesOnlyUniqueCodeWriteRacesToDuplicateConflicts() {
        UUID stationId = UUID.randomUUID();
        when(stationRepo.findById(stationId)).thenReturn(Optional.of(Station.builder().id(stationId).build()));
        when(unitRepo.existsByUnitCode("U-01")).thenReturn(false, true);
        when(unitRepo.save(any(Unit.class))).thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThrows(DuplicateUnitCodeException.class, () -> service.createUnit(request("U-01", stationId)));
    }

    @Test
    void propagatesUnrelatedDataIntegrityFailures() {
        UUID stationId = UUID.randomUUID();
        DataIntegrityViolationException failure = new DataIntegrityViolationException("foreign key constraint");
        when(stationRepo.findById(stationId)).thenReturn(Optional.of(Station.builder().id(stationId).build()));
        when(unitRepo.save(any(Unit.class))).thenThrow(failure);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
                () -> service.createUnit(request("U-01", stationId))));
    }

    @Test
    void filtersUnitsAndChecksReferencedStation() {
        UUID stationId = UUID.randomUUID();
        Station station = Station.builder().id(stationId).build();
        Unit unit = Unit.builder().id(UUID.randomUUID()).unitCode("U-01").unitType(UnitType.POLICE)
                .station(station).unitStatus(UnitStatus.READY).build();
        when(stationRepo.findById(stationId)).thenReturn(Optional.of(station));
        when(unitRepo.findFiltered(UnitType.POLICE, stationId, UnitStatus.READY)).thenReturn(List.of(unit));

        List<UnitResponse> result = service.getUnits(UnitType.POLICE, stationId, UnitStatus.READY);

        assertEquals(1, result.size());
        assertEquals("U-01", result.getFirst().getUnitCode());
        verify(unitRepo).findFiltered(UnitType.POLICE, stationId, UnitStatus.READY);
        when(stationRepo.findById(stationId)).thenReturn(Optional.empty());
        assertThrows(StationNotFoundException.class, () -> service.getUnits(null, stationId, null));
    }

    @Test
    void updatesEditableFieldsAndPreservesOperationalStatus() {
        UUID unitId = UUID.randomUUID();
        UUID oldStationId = UUID.randomUUID();
        UUID newStationId = UUID.randomUUID();
        Station oldStation = Station.builder().id(oldStationId).build();
        Station newStation = Station.builder().id(newStationId).build();
        Unit unit = Unit.builder().id(unitId).unitCode("U-01").unitType(UnitType.POLICE)
                .station(oldStation).unitStatus(UnitStatus.OUT_OF_SERVICE).build();
        when(unitRepo.findById(unitId)).thenReturn(Optional.of(unit));
        when(unitRepo.existsByUnitCode("U-02")).thenReturn(false);
        when(stationRepo.findById(newStationId)).thenReturn(Optional.of(newStation));
        when(unitRepo.save(unit)).thenReturn(unit);

        UnitResponse response = service.updateUnit(unitId, UpdateUnitRequest.builder()
                .unitCode("U-02").unitType(UnitType.PARAMEDIC).stationId(newStationId).build());

        assertEquals("U-02", response.getUnitCode());
        assertEquals(UnitType.PARAMEDIC, response.getUnitType());
        assertEquals(newStationId, response.getStationId());
        assertEquals(UnitStatus.OUT_OF_SERVICE, response.getUnitStatus());
        assertFalse(response.isOperationallyAvailable());
    }

    @Test
    void translatesUpdateCodeWriteRacesToDuplicateConflicts() {
        UUID unitId = UUID.randomUUID();
        Unit unit = Unit.builder().id(unitId).unitCode("U-01").unitType(UnitType.POLICE)
                .unitStatus(UnitStatus.READY).station(Station.builder().id(UUID.randomUUID()).build()).build();
        DataIntegrityViolationException failure = new DataIntegrityViolationException("unique constraint");
        when(unitRepo.findById(unitId)).thenReturn(Optional.of(unit));
        when(unitRepo.existsByUnitCode("U-02")).thenReturn(false);
        when(unitRepo.save(unit)).thenThrow(failure);
        when(unitRepo.existsByUnitCodeAndIdNot("U-02", unitId)).thenReturn(true);

        assertThrows(DuplicateUnitCodeException.class, () -> service.updateUnit(unitId,
                UpdateUnitRequest.builder().unitCode("U-02").build()));
    }

    @Test
    void onlyAllowsReadyAndOutOfServiceTransitions() {
        UUID unitId = UUID.randomUUID();
        String actor = "dispatcher-123";
        Unit unit = Unit.builder().id(unitId).unitStatus(UnitStatus.READY).build();
        when(unitRepo.findByIdForUpdate(unitId)).thenReturn(Optional.of(unit));
        when(unitRepo.save(unit)).thenReturn(unit);

        service.takeOutOfService(unitId, actor, "vehicle maintenance");
        assertEquals(UnitStatus.OUT_OF_SERVICE, unit.getUnitStatus());
        ArgumentCaptor<UnitStatusChange> firstChangeCaptor = ArgumentCaptor.forClass(UnitStatusChange.class);
        verify(unitStatusChangeRepo).save(firstChangeCaptor.capture());
        UnitStatusChange firstChange = firstChangeCaptor.getValue();
        assertSame(unit, firstChange.getUnit());
        assertEquals(actor, firstChange.getActor());
        assertEquals(UnitStatus.READY, firstChange.getOldStatus());
        assertEquals(UnitStatus.OUT_OF_SERVICE, firstChange.getNewStatus());
        assertNotNull(firstChange.getChangedAt());
        assertEquals("vehicle maintenance", firstChange.getReason());

        service.markReady(unitId, actor, null);
        assertEquals(UnitStatus.READY, unit.getUnitStatus());
        ArgumentCaptor<UnitStatusChange> secondChangeCaptor = ArgumentCaptor.forClass(UnitStatusChange.class);
        verify(unitStatusChangeRepo, times(2)).save(secondChangeCaptor.capture());
        UnitStatusChange secondChange = secondChangeCaptor.getAllValues().get(1);
        assertEquals(UnitStatus.OUT_OF_SERVICE, secondChange.getOldStatus());
        assertEquals(UnitStatus.READY, secondChange.getNewStatus());
        assertNull(secondChange.getReason());
        assertNotNull(secondChange.getChangedAt());

        unit.setUnitStatus(UnitStatus.ASSIGNED);
        assertThrows(InvalidUnitStatusTransitionException.class,
                () -> service.takeOutOfService(unitId, actor, "should not record"));
        assertThrows(InvalidUnitStatusTransitionException.class,
                () -> service.markReady(unitId, actor, null));
        verify(unitStatusChangeRepo, times(2)).save(any(UnitStatusChange.class));
        when(unitRepo.findById(unitId)).thenReturn(Optional.empty());
        assertThrows(UnitNotFoundException.class, () -> service.getUnit(unitId));
    }

    private CreateUnitRequest request(String code, UUID stationId) {
        return CreateUnitRequest.builder().unitCode(code).unitType(UnitType.POLICE).stationId(stationId).build();
    }
}