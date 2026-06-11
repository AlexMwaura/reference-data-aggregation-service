package com.loopdfs.rdas.repository;

import com.loopdfs.rdas.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CountryRepository extends JpaRepository<Country, String>, JpaSpecificationExecutor<Country> {

    @Query("SELECT c FROM Country c LEFT JOIN FETCH c.languages WHERE c.isoCode = :isoCode")
    Optional<Country> findByIsoCodeWithLanguages(String isoCode);

    @Query("SELECT c FROM Country c WHERE c.currency.isoCode = :currencyCode")
    List<Country> findByCurrencyIsoCode(String currencyCode);

    Optional<Country> findByNameIgnoreCase(String name);
}
