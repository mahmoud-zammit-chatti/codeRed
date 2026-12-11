package com.mahmoud.dispatch_service;

import com.mahmoud.dispatch_service.DTO.UpdateStationRequest;
import com.mahmoud.dispatch_service.Models.Station;
import com.mahmoud.dispatch_service.Repositories.StationRepo;
import com.mahmoud.dispatch_service.Services.StationService;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class StationServiceTest {
    @Test
    void partialUpdateAllowsZeroAndPreservesOmittedCoordinates() {
        StationRepo repo = mock(StationRepo.class);
        StationService service = new StationService(repo);
        UUID id = UUID.randomUUID();
        Station station = Station.builder().latitude(12).longitude(34).build();
        when(repo.findById(id)).thenReturn(Optional.of(station));
        when(repo.save(station)).thenReturn(station);

        service.updateStation(id, UpdateStationRequest.builder().latitude(0f).build());

        assertEquals(0f, station.getLatitude());
        assertEquals(34f, station.getLongitude());
        verify(repo).save(station);
    }
}