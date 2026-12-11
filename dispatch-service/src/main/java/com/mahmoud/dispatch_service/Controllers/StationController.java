package com.mahmoud.dispatch_service.Controllers;


import com.mahmoud.dispatch_service.DTO.CreateStationRequest;
import com.mahmoud.dispatch_service.DTO.UpdateStationRequest;
import com.mahmoud.dispatch_service.Models.Station;
import com.mahmoud.dispatch_service.Services.StationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/dispatch")
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @PostMapping("/stations")
    @ResponseStatus(HttpStatus.CREATED)
    public Station createStation(@Valid @RequestBody CreateStationRequest request) {
        return stationService.createStation(request);
    }

    @GetMapping("/stations/{stationId}")
    public Station getStation(@PathVariable UUID stationId) {
        return stationService.getStation(stationId);
    }

    @GetMapping("/stations")
    public List<Station> getAllStations() {
        return stationService.getAllStations();
    }

    @PatchMapping("/stations/{stationId}")
    public Station updateStation(@PathVariable UUID stationId, @Valid @RequestBody UpdateStationRequest request) {
        return stationService.updateStation(stationId, request);
    }

    @PostMapping("/stations/{stationId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activateStation(@PathVariable UUID stationId) {
        stationService.activateStation(stationId);
    }

    @PostMapping("/stations/{stationId}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateStation(@PathVariable UUID stationId) {
        stationService.deactivateStation(stationId);
    }
}