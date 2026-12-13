package com.mahmoud.dispatch_service;

import com.mahmoud.dispatch_service.Config.GlobalExceptionHandler;
import com.mahmoud.dispatch_service.Controllers.UnitController;
import com.mahmoud.dispatch_service.DTO.CreateUnitRequest;
import com.mahmoud.dispatch_service.DTO.UnitResponse;
import com.mahmoud.dispatch_service.DTO.UpdateUnitRequest;
import com.mahmoud.dispatch_service.Exceptions.DuplicateUnitCodeException;
import com.mahmoud.dispatch_service.Exceptions.InvalidUnitStatusTransitionException;
import com.mahmoud.dispatch_service.Exceptions.StationNotFoundException;
import com.mahmoud.dispatch_service.Exceptions.UnitNotFoundException;
import com.mahmoud.dispatch_service.Models.UnitStatus;
import com.mahmoud.dispatch_service.Models.UnitType;
import com.mahmoud.dispatch_service.Services.UnitService;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UnitControllerTest {
    private final UnitService service = mock(UnitService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new UnitController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void exposesUnitOperationsUsingResponseDtos() throws Exception {
        UUID id = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        UnitResponse response = UnitResponse.builder().id(id).unitCode("U-01").unitType(UnitType.POLICE)
                .stationId(stationId).unitStatus(UnitStatus.READY).operationallyAvailable(true).build();
        when(service.createUnit(any(CreateUnitRequest.class))).thenReturn(response);
        when(service.getUnit(id)).thenReturn(response);
        when(service.getUnits(UnitType.POLICE, stationId, UnitStatus.READY)).thenReturn(List.of(response));
        when(service.updateUnit(eq(id), any(UpdateUnitRequest.class))).thenReturn(response);

        mvc.perform(post("/api/dispatch/units").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitCode\":\"U-01\",\"unitType\":\"POLICE\",\"stationId\":\"" + stationId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.unitCode").value("U-01"))
                .andExpect(jsonPath("$.unitStatus").value("READY"))
                .andExpect(jsonPath("$.operationallyAvailable").exists())
                .andExpect(jsonPath("$.stationId").value(stationId.toString()))
                .andExpect(jsonPath("$.station").doesNotExist())
                .andExpect(header().string("Location", endsWith("/api/dispatch/units/" + id)));
        mvc.perform(get("/api/dispatch/units/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
        mvc.perform(get("/api/dispatch/units").param("type", "POLICE").param("stationId", stationId.toString())
                        .param("status", "READY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].unitCode").value("U-01"));
        mvc.perform(patch("/api/dispatch/units/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitCode\":\"U-01\"}"))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/dispatch/units/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitType\":\"PARAMEDIC\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/dispatch/units/{id}/out-of-service", id)
                        .principal(() -> "dispatcher-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"maintenance\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/dispatch/units/{id}/ready", id).principal(() -> "dispatcher-123"))
                .andExpect(status().isNoContent());
        verify(service).takeOutOfService(id, "dispatcher-123", "maintenance");
        verify(service).markReady(id, "dispatcher-123", null);
    }

    @Test
    void validatesCreationAndDoesNotAllowStatusThroughUpdate() throws Exception {
        UUID stationId = UUID.randomUUID();
        mvc.perform(post("/api/dispatch/units").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitCode\":\" \",\"unitType\":\"POLICE\",\"stationId\":\"" + stationId + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/dispatch/units").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitCode\":\"U-01\",\"unitType\":\"POLICE\",\"stationId\":\"" + stationId + "\",\"unitStatus\":\"ASSIGNED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/dispatch/units/{id}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitStatus\":\"ASSIGNED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/dispatch/units/not-a-uuid")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void acceptsOutOfServiceAsAnExplicitInitialStatus() throws Exception {
        UUID stationId = UUID.randomUUID();
        UnitResponse response = UnitResponse.builder().unitCode("U-02").unitType(UnitType.POLICE)
                .stationId(stationId).unitStatus(UnitStatus.OUT_OF_SERVICE).operationallyAvailable(false).build();
        when(service.createUnit(any(CreateUnitRequest.class))).thenReturn(response);

        mvc.perform(post("/api/dispatch/units").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitCode\":\"U-02\",\"unitType\":\"POLICE\",\"stationId\":\""
                                + stationId + "\",\"unitStatus\":\"OUT_OF_SERVICE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.unitStatus").value("OUT_OF_SERVICE"));
        verify(service).createUnit(argThat(request -> request.getUnitStatus() == UnitStatus.OUT_OF_SERVICE));
    }

    @Test
    void mapsMissingReferencesAndConflictsToExpectedStatuses() throws Exception {
        UUID id = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        when(service.getUnit(id)).thenThrow(new UnitNotFoundException("Unit not found"));
        when(service.createUnit(any(CreateUnitRequest.class))).thenThrow(new DuplicateUnitCodeException("U-01"));
        when(service.updateUnit(eq(id), any(UpdateUnitRequest.class)))
                .thenThrow(new StationNotFoundException("Station not found"));

        mvc.perform(get("/api/dispatch/units/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(post("/api/dispatch/units").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitCode\":\"U-01\",\"unitType\":\"POLICE\",\"stationId\":\"" + stationId + "\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/dispatch/units/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stationId\":\"" + stationId + "\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void mapsInvalidStatusTransitionsToConflict() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new InvalidUnitStatusTransitionException(
                "Cannot transition unit from OUT_OF_SERVICE to OUT_OF_SERVICE"))
                .when(service).takeOutOfService(id, "dispatcher-123", null);

        mvc.perform(post("/api/dispatch/units/{id}/out-of-service", id).principal(() -> "dispatcher-123"))
                .andExpect(status().isConflict());
    }

    @Test
    void doesNotReportUnrelatedDataIntegrityFailuresAsConflicts() {
        UUID id = UUID.randomUUID();
        when(service.getUnit(id)).thenThrow(new DataIntegrityViolationException("unexpected constraint"));

        assertThrows(ServletException.class, () -> mvc.perform(get("/api/dispatch/units/{id}", id)));
    }
}