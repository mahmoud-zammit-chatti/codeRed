package com.mahmoud.dispatch_service.Services;


import com.mahmoud.dispatch_service.DTO.CreateStationRequest;
import com.mahmoud.dispatch_service.DTO.UpdateStationRequest;
import com.mahmoud.dispatch_service.Exceptions.StationNotFoundException;
import com.mahmoud.dispatch_service.Models.Station;
import com.mahmoud.dispatch_service.Models.StationStatus;
import com.mahmoud.dispatch_service.Repositories.StationRepo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;


@Service
public class StationService {

    private final StationRepo stationRepo;

    public StationService(StationRepo stationRepo) {
        this.stationRepo = stationRepo;
    }

    public Station createStation(CreateStationRequest request) {

        Station station = Station.builder()
                .name(request.getName())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .status(StationStatus.NO_OP)
                .build();
        return stationRepo.save(station);

    }

    public void activateStation(UUID stationId){
        Station station = stationRepo.findById(stationId).orElseThrow(()->new StationNotFoundException("Station not found"));
        station.setStatus(StationStatus.OP);
        stationRepo.save(station);
    }

    public void deactivateStation(UUID stationId){
        Station station = stationRepo.findById(stationId).orElseThrow(()->new StationNotFoundException("Station not found"));
        station.setStatus(StationStatus.NO_OP);
        stationRepo.save(station);
    }

    public Station getStation(UUID stationId){
        return stationRepo.findById(stationId).orElseThrow(()->new StationNotFoundException("Station not found"));
    }

    public List<Station> getAllStations(){
        return stationRepo.findAll();
    }

    public Station updateStation(UUID stationId, UpdateStationRequest request){
        Station station = stationRepo.findById(stationId).orElseThrow(()->new StationNotFoundException("Station not found"));
        if(request.getName() != null) station.setName(request.getName());
        if(request.getLatitude() != null) station.setLatitude(request.getLatitude());
        if(request.getLongitude() != null) station.setLongitude(request.getLongitude());
        return stationRepo.save(station);
    }




}