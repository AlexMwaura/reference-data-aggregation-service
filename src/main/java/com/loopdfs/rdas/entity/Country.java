package com.loopdfs.rdas.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "country", indexes = {
        @Index(name = "idx_country_name", columnList = "name"),
        @Index(name = "idx_country_continent", columnList = "continent_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Country {

    @Id
    @Column(length = 10)
    private String isoCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 150)
    private String capitalCity;

    @Column(length = 20)
    private String phoneCode;

    @Column(length = 500)
    private String flagUrl;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "continent_code")
    private Continent continent;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "currency_iso_code")
    private Currency currency;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "country_language",
            joinColumns = @JoinColumn(name = "country_iso_code"),
            inverseJoinColumns = @JoinColumn(name = "language_iso_code")
    )
    @Builder.Default
    private Set<Language> languages = new HashSet<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
