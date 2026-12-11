package com.mahmoud.dispatch_service.DTO;


import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateStationRequest {

    @Pattern(regexp = ".*\\S.*", message = "name must not be blank")
    private String name;
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Float latitude;
    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Float longitude;
}