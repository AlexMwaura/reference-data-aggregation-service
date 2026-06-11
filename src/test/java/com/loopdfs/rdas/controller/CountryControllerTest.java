package com.loopdfs.rdas.controller;

import com.loopdfs.rdas.dto.CountryResponse;
import com.loopdfs.rdas.dto.LanguageDto;
import com.loopdfs.rdas.exception.CountryNotFoundException;
import com.loopdfs.rdas.exception.GlobalExceptionHandler;
import com.loopdfs.rdas.service.CountryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CountryController.class)
@Import(GlobalExceptionHandler.class)
class CountryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CountryService countryService;

    private CountryResponse buildSample() {
        return CountryResponse.builder()
                .isoCode("KE")
                .name("Kenya")
                .capitalCity("Nairobi")
                .phoneCode("254")
                .continentCode("AF")
                .continentName("Africa")
                .currencyCode("KES")
                .currencyName("Kenyan Shilling")
                .languages(List.of(LanguageDto.builder().isoCode("swa").name("Swahili").build()))
                .build();
    }

    @Test
    @DisplayName("GET /api/v1/countries - should return paginated results")
    void searchCountries_returns200() throws Exception {
        var page = new PageImpl<>(List.of(buildSample()));
        when(countryService.searchCountries(any(), any(), any(), any(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/countries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Kenya"))
                .andExpect(jsonPath("$.content[0].isoCode").value("KE"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /api/v1/countries?name=ken - should filter by name")
    void searchCountries_withNameFilter() throws Exception {
        var page = new PageImpl<>(List.of(buildSample()));
        when(countryService.searchCountries(eq("ken"), any(), any(), any(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/countries").param("name", "ken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Kenya"));
    }

    @Test
    @DisplayName("GET /api/v1/countries/{isoCode} - should return country detail")
    void getCountryByIsoCode_returns200() throws Exception {
        when(countryService.getCountryByIsoCode("KE")).thenReturn(buildSample());

        mockMvc.perform(get("/api/v1/countries/KE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isoCode").value("KE"))
                .andExpect(jsonPath("$.capitalCity").value("Nairobi"))
                .andExpect(jsonPath("$.languages[0].name").value("Swahili"));
    }

    @Test
    @DisplayName("GET /api/v1/countries/{isoCode} - should return 404 for unknown code")
    void getCountryByIsoCode_returns404() throws Exception {
        when(countryService.getCountryByIsoCode("XX")).thenThrow(new CountryNotFoundException("XX"));

        mockMvc.perform(get("/api/v1/countries/XX"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/v1/countries/currency/{code} - should return countries sharing currency")
    void getCountriesByCurrency_returns200() throws Exception {
        when(countryService.getCountriesByCurrency("KES")).thenReturn(List.of(buildSample()));

        mockMvc.perform(get("/api/v1/countries/currency/KES"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currencyCode").value("KES"));
    }
}
