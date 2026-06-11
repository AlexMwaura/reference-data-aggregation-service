package com.loopdfs.rdas.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "currency")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Currency {

    @Id
    @Column(length = 10)
    private String isoCode;

    @Column(nullable = false, length = 100)
    private String name;
}
