package com.loopdfs.rdas.controller;

import com.loopdfs.rdas.dto.ContinentDto;
import com.loopdfs.rdas.dto.CurrencyDto;
import com.loopdfs.rdas.dto.LanguageDto;
import com.loopdfs.rdas.service.CountryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ReferenceDataController {

    private final CountryService countryService;

    public ReferenceDataController(CountryService countryService) {
        this.countryService = countryService;
    }

    @GetMapping("/continents")
    public ResponseEntity<List<ContinentDto>> getAllContinents() {
        return ResponseEntity.ok(countryService.getAllContinents());
    }

    @GetMapping("/currencies")
    public ResponseEntity<List<CurrencyDto>> getAllCurrencies() {
        return ResponseEntity.ok(countryService.getAllCurrencies());
    }

    @GetMapping("/languages")
    public ResponseEntity<List<LanguageDto>> getAllLanguages() {
        return ResponseEntity.ok(countryService.getAllLanguages());
    }
}
