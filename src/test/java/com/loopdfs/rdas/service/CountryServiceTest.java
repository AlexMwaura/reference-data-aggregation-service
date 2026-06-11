package com.loopdfs.rdas.service;

import com.loopdfs.rdas.dto.CountryResponse;
import com.loopdfs.rdas.entity.Continent;
import com.loopdfs.rdas.entity.Country;
import com.loopdfs.rdas.entity.Currency;
import com.loopdfs.rdas.entity.Language;
import com.loopdfs.rdas.exception.CountryNotFoundException;
import com.loopdfs.rdas.mapper.CountryMapper;
import com.loopdfs.rdas.repository.ContinentRepository;
import com.loopdfs.rdas.repository.CountryRepository;
import com.loopdfs.rdas.repository.CurrencyRepository;
import com.loopdfs.rdas.repository.LanguageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CountryServiceTest {

    @Mock
    private CountryRepository countryRepository;
    @Mock
    private ContinentRepository continentRepository;
    @Mock
    private CurrencyRepository currencyRepository;
    @Mock
    private LanguageRepository languageRepository;
    @Spy
    private CountryMapper mapper;

    @InjectMocks
    private CountryService service;

    private Country sampleCountry;

    @BeforeEach
    void setUp() {
        Continent africa = Continent.builder().code("AF").name("Africa").build();
        Currency kes = Currency.builder().isoCode("KES").name("Kenyan Shilling").build();
        Language swahili = Language.builder().isoCode("swa").name("Swahili").build();

        sampleCountry = Country.builder()
                .isoCode("KE")
                .name("Kenya")
                .capitalCity("Nairobi")
                .phoneCode("254")
                .flagUrl("http://example.com/KE.jpg")
                .continent(africa)
                .currency(kes)
                .languages(Set.of(swahili))
                .build();
    }

    @Test
    @DisplayName("Should search countries with pagination")
    @SuppressWarnings("unchecked")
    void searchCountries_returnsPagedResults() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Country> page = new PageImpl<>(List.of(sampleCountry), pageable, 1);
        when(countryRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        Page<CountryResponse> result = service.searchCountries(null, null, null, null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Kenya");
        assertThat(result.getContent().get(0).getContinentCode()).isEqualTo("AF");
    }

    @Test
    @DisplayName("Should return country by ISO code")
    void getCountryByIsoCode_found() {
        when(countryRepository.findByIsoCodeWithLanguages("KE")).thenReturn(Optional.of(sampleCountry));

        CountryResponse result = service.getCountryByIsoCode("KE");

        assertThat(result.getIsoCode()).isEqualTo("KE");
        assertThat(result.getCapitalCity()).isEqualTo("Nairobi");
        assertThat(result.getLanguages()).hasSize(1);
    }

    @Test
    @DisplayName("Should throw CountryNotFoundException for unknown ISO code")
    void getCountryByIsoCode_notFound() {
        when(countryRepository.findByIsoCodeWithLanguages("XX")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCountryByIsoCode("XX"))
                .isInstanceOf(CountryNotFoundException.class);
    }

    @Test
    @DisplayName("Should return countries sharing the same currency")
    void getCountriesByCurrency_found() {
        when(countryRepository.findByCurrencyIsoCode("KES")).thenReturn(List.of(sampleCountry));

        var result = service.getCountriesByCurrency("KES");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCurrencyCode()).isEqualTo("KES");
    }

    @Test
    @DisplayName("Should throw when no countries found for currency")
    void getCountriesByCurrency_notFound() {
        when(countryRepository.findByCurrencyIsoCode("XXX")).thenReturn(List.of());

        assertThatThrownBy(() -> service.getCountriesByCurrency("XXX"))
                .isInstanceOf(CountryNotFoundException.class);
    }
}
