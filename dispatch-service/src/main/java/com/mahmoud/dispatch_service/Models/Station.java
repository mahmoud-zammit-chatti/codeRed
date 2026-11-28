package com.mahmoud.dispatch_service.Models;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Station {
     @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

     @Column(nullable = false)
     private String name;

     @Column(nullable = false)
     private float latitude;

     @Column(nullable = false)
     private float longitude;

     @Enumerated(EnumType.STRING)
     @Column(nullable = false)
     private StationStatus status;
}