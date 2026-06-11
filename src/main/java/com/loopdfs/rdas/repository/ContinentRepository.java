package com.loopdfs.rdas.repository;

import com.loopdfs.rdas.entity.Continent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContinentRepository extends JpaRepository<Continent, String> {
}
