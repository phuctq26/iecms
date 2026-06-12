package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "storage_zones")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class StorageZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
}
