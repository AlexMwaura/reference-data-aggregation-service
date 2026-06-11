package com.loopdfs.rdas.specification;

import com.loopdfs.rdas.entity.Country;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

/**
 * JPA Specification builder for dynamic Country queries.
 * Enables flexible filtering by name, continent, currency, and language
 * without requiring a separate query method for each filter combination.
 */
public final class CountrySpecification {

    private CountrySpecification() {
    }

    public static Specification<Country> hasName(String name) {
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Country> hasContinent(String continentCode) {
        return (root, query, cb) ->
                cb.equal(cb.lower(root.get("continent").get("code")), continentCode.toLowerCase());
    }

    public static Specification<Country> hasCurrency(String currencyCode) {
        return (root, query, cb) ->
                cb.equal(cb.lower(root.get("currency").get("isoCode")), currencyCode.toLowerCase());
    }

    public static Specification<Country> hasLanguage(String languageCode) {
        return (root, query, cb) -> {
            root.fetch("languages", JoinType.LEFT);
            query.distinct(true);
            return cb.equal(
                    root.join("languages", JoinType.LEFT).get("isoCode"),
                    languageCode.toLowerCase()
            );
        };
    }
}
