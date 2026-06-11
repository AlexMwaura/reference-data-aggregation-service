package com.loopdfs.rdas.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "continent")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Continent {

    @Id
    @Column(length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;
}
