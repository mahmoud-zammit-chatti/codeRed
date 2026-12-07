package com.mahmoud.dispatch_service.Repositories;

import com.mahmoud.dispatch_service.Models.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface StationRepo extends JpaRepository<Station, UUID> {
}