package com.mahmoud.dispatch_service;

import com.mahmoud.dispatch_service.Controllers.StationController;
import com.mahmoud.dispatch_service.DTO.CreateStationRequest;
import com.mahmoud.dispatch_service.DTO.UpdateStationRequest;
import com.mahmoud.dispatch_service.Models.Station;
import com.mahmoud.dispatch_service.Services.StationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StationControllerTest {
    private final StationService service = mock(StationService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new StationController(service)).setValidator(validator).build();
    }

    @Test
    void exposesAllStationOperations() throws Exception {
        UUID id = UUID.randomUUID();
        Station station = Station.builder().name("Central").build();
        when(service.createStation(any(CreateStationRequest.class))).thenReturn(station);
        when(service.getStation(id)).thenReturn(station);
        when(service.getAllStations()).thenReturn(List.of(station));
        when(service.updateStation(eq(id), any(UpdateStationRequest.class))).thenReturn(station);

        mvc.perform(post("/api/dispatch/stations").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Central\",\"latitude\":0,\"longitude\":0}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Central"));
        mvc.perform(get("/api/dispatch/stations/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Central"));
        mvc.perform(get("/api/dispatch/stations")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Central"));
        mvc.perform(patch("/api/dispatch/stations/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Central\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/dispatch/stations/{id}/activate", id)).andExpect(status().isNoContent());
        mvc.perform(post("/api/dispatch/stations/{id}/deactivate", id)).andExpect(status().isNoContent());
        verify(service).activateStation(id);
        verify(service).deactivateStation(id);
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/api/dispatch/stations").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"latitude\":91,\"longitude\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/dispatch/stations").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Central\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/dispatch/stations/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"longitude\":181}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/dispatch/stations/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/dispatch/stations/not-a-uuid")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}