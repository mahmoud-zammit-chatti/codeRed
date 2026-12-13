package com.mahmoud.dispatch_service.Repositories;

import com.mahmoud.dispatch_service.Models.Unit;
import com.mahmoud.dispatch_service.Models.UnitStatus;
import com.mahmoud.dispatch_service.Models.UnitType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UnitRepo extends JpaRepository<Unit, UUID> {
    boolean existsByUnitCode(String unitCode);

    boolean existsByUnitCodeAndIdNot(String unitCode, UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT unit FROM Unit unit WHERE unit.id = :unitId")
    Optional<Unit> findByIdForUpdate(@Param("unitId") UUID unitId);

    @Query("SELECT unit FROM Unit unit WHERE (:unitType IS NULL OR unit.unitType = :unitType) " +
            "AND (:stationId IS NULL OR unit.station.id = :stationId) " +
            "AND (:unitStatus IS NULL OR unit.unitStatus = :unitStatus)")
    List<Unit> findFiltered(@Param("unitType") UnitType unitType,
                            @Param("stationId") UUID stationId,
                            @Param("unitStatus") UnitStatus unitStatus);
}