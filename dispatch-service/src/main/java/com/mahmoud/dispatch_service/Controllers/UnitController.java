package com.mahmoud.dispatch_service.Controllers;

import com.mahmoud.dispatch_service.DTO.CreateUnitRequest;
import com.mahmoud.dispatch_service.DTO.UnitResponse;
import com.mahmoud.dispatch_service.DTO.UnitStatusChangeRequest;
import com.mahmoud.dispatch_service.DTO.UpdateUnitRequest;
import com.mahmoud.dispatch_service.Models.UnitStatus;
import com.mahmoud.dispatch_service.Models.UnitType;
import com.mahmoud.dispatch_service.Services.UnitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/dispatch/units")
public class UnitController {
    private final UnitService unitService;

    public UnitController(UnitService unitService) {
        this.unitService = unitService;
    }

    @PostMapping
    public ResponseEntity<UnitResponse> createUnit(@Valid @RequestBody CreateUnitRequest request) {
        UnitResponse response = unitService.createUnit(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{unitId}")
                .buildAndExpand(response.getId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{unitId}")
    public ResponseEntity<UnitResponse> getUnit(@PathVariable UUID unitId) {
        return ResponseEntity.ok(unitService.getUnit(unitId));
    }

    @GetMapping
    public ResponseEntity<List<UnitResponse>> getUnits(@RequestParam(required = false) UnitType type,
                                                       @RequestParam(required = false) UUID stationId,
                                                       @RequestParam(required = false) UnitStatus status) {
        return ResponseEntity.ok(unitService.getUnits(type, stationId, status));
    }

    @PatchMapping("/{unitId}")
    public ResponseEntity<UnitResponse> updateUnit(@PathVariable UUID unitId,
                                                   @Valid @RequestBody UpdateUnitRequest request) {
        return ResponseEntity.ok(unitService.updateUnit(unitId, request));
    }

    @PostMapping("/{unitId}/out-of-service")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void takeOutOfService(@PathVariable UUID unitId,
                                 @Valid @RequestBody(required = false) UnitStatusChangeRequest request,
                                 Principal principal) {
        unitService.takeOutOfService(unitId, actor(principal), reason(request));
    }

    @PostMapping("/{unitId}/ready")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markReady(@PathVariable UUID unitId,
                          @Valid @RequestBody(required = false) UnitStatusChangeRequest request,
                          Principal principal) {
        unitService.markReady(unitId, actor(principal), reason(request));
    }

    private String actor(Principal principal) {
        return principal == null ? null : principal.getName();
    }

    private String reason(UnitStatusChangeRequest request) {
        return request == null ? null : request.getReason();
    }
}