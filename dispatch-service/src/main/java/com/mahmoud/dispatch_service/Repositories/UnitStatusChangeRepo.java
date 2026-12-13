package com.mahmoud.dispatch_service.Repositories;

import com.mahmoud.dispatch_service.Models.UnitStatusChange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UnitStatusChangeRepo extends JpaRepository<UnitStatusChange, UUID> {
}
