package com.loopdfs.rdas.controller;

import com.loopdfs.rdas.dto.CountryResponse;
import com.loopdfs.rdas.service.CountryService;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/countries")
public class CountryController {

    private final CountryService countryService;

    public CountryController(CountryService countryService) {
        this.countryService = countryService;
    }

    /**
     * Search countries with optional filters, pagination, and sorting.
     *
     * @param name      partial country name (case-insensitive)
     * @param continent continent code filter (e.g., "AF", "EU")
     * @param currency  currency ISO code filter (e.g., "KES", "USD")
     * @param language  language ISO code filter (e.g., "swa", "eng")
     * @param pageable  pagination and sorting (default: page=0, size=20, sort=name,asc)
     */
    @GetMapping
    public ResponseEntity<Page<CountryResponse>> searchCountries(
            @RequestParam(required = false) @Size(min = 1, max = 100) String name,
            @RequestParam(required = false) @Size(min = 1, max = 10) String continent,
            @RequestParam(required = false) @Size(min = 1, max = 10) String currency,
            @RequestParam(required = false) @Size(min = 1, max = 10) String language,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {

        Page<CountryResponse> result = countryService.searchCountries(name, continent, currency, language, pageable);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{isoCode}")
    public ResponseEntity<CountryResponse> getCountryByIsoCode(@PathVariable String isoCode) {
        return ResponseEntity.ok(countryService.getCountryByIsoCode(isoCode));
    }

    @GetMapping("/currency/{currencyCode}")
    public ResponseEntity<List<CountryResponse>> getCountriesByCurrency(@PathVariable String currencyCode) {
        return ResponseEntity.ok(countryService.getCountriesByCurrency(currencyCode));
    }
}
