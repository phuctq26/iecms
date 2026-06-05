package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "system_actions")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class SystemAction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;
}
