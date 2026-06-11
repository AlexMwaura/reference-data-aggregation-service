package com.loopdfs.rdas.service;

import com.loopdfs.rdas.dto.*;
import com.loopdfs.rdas.entity.Country;
import com.loopdfs.rdas.exception.CountryNotFoundException;
import com.loopdfs.rdas.mapper.CountryMapper;
import com.loopdfs.rdas.repository.*;
import com.loopdfs.rdas.specification.CountrySpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CountryService {

    private static final Logger log = LoggerFactory.getLogger(CountryService.class);

    private final CountryRepository countryRepository;
    private final ContinentRepository continentRepository;
    private final CurrencyRepository currencyRepository;
    private final LanguageRepository languageRepository;
    private final CountryMapper mapper;

    public CountryService(CountryRepository countryRepository,
                          ContinentRepository continentRepository,
                          CurrencyRepository currencyRepository,
                          LanguageRepository languageRepository,
                          CountryMapper mapper) {
        this.countryRepository = countryRepository;
        this.continentRepository = continentRepository;
        this.currencyRepository = currencyRepository;
        this.languageRepository = languageRepository;
        this.mapper = mapper;
    }

    /**
     * Searches countries with optional filters for name, continent, currency, and language.
     * All filters are combined with AND logic. Supports pagination and sorting via Pageable.
     */
    @Transactional(readOnly = true)
    public Page<CountryResponse> searchCountries(String name, String continent,
                                                  String currency, String language,
                                                  Pageable pageable) {
        log.info("Searching countries: name={}, continent={}, currency={}, language={}, page={}",
                name, continent, currency, language, pageable);

        Specification<Country> spec = Specification.where(null);

        if (name != null && !name.isBlank()) {
            spec = spec.and(CountrySpecification.hasName(name));
        }
        if (continent != null && !continent.isBlank()) {
            spec = spec.and(CountrySpecification.hasContinent(continent));
        }
        if (currency != null && !currency.isBlank()) {
            spec = spec.and(CountrySpecification.hasCurrency(currency));
        }
        if (language != null && !language.isBlank()) {
            spec = spec.and(CountrySpecification.hasLanguage(language));
        }

        Page<Country> page = countryRepository.findAll(spec, pageable);
        return page.map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "countryDetail", key = "#isoCode")
    public CountryResponse getCountryByIsoCode(String isoCode) {
        log.info("Fetching country detail for isoCode={}", isoCode);
        Country country = countryRepository.findByIsoCodeWithLanguages(isoCode.toUpperCase())
                .orElseThrow(() -> new CountryNotFoundException(isoCode));
        return mapper.toResponse(country);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "countriesByCurrency", key = "#currencyCode")
    public List<CountryResponse> getCountriesByCurrency(String currencyCode) {
        log.info("Fetching countries sharing currency={}", currencyCode);
        List<Country> countries = countryRepository.findByCurrencyIsoCode(currencyCode.toUpperCase());
        if (countries.isEmpty()) {
            throw new CountryNotFoundException("No countries found for currency: " + currencyCode);
        }
        return countries.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @Cacheable("continents")
    public List<ContinentDto> getAllContinents() {
        log.info("Fetching all continents");
        return continentRepository.findAll().stream().map(mapper::toContinentDto).toList();
    }

    @Transactional(readOnly = true)
    @Cacheable("currencies")
    public List<CurrencyDto> getAllCurrencies() {
        log.info("Fetching all currencies");
        return currencyRepository.findAll().stream().map(mapper::toCurrencyDto).toList();
    }

    @Transactional(readOnly = true)
    @Cacheable("languages")
    public List<LanguageDto> getAllLanguages() {
        log.info("Fetching all languages");
        return languageRepository.findAll().stream().map(mapper::toLanguageDto).toList();
    }
}
