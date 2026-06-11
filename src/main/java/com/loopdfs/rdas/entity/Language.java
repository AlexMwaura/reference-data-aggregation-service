package com.loopdfs.rdas.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "language")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Language {

    @Id
    @Column(length = 10)
    private String isoCode;

    @Column(nullable = false, length = 100)
    private String name;
}
