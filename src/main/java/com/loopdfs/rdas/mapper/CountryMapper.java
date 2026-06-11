package com.loopdfs.rdas.mapper;

import com.loopdfs.rdas.dto.*;
import com.loopdfs.rdas.entity.*;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class CountryMapper {

    public CountryResponse toResponse(Country entity) {
        return CountryResponse.builder()
                .isoCode(entity.getIsoCode())
                .name(entity.getName())
                .capitalCity(entity.getCapitalCity())
                .phoneCode(entity.getPhoneCode())
                .flagUrl(entity.getFlagUrl())
                .continentCode(entity.getContinent() != null ? entity.getContinent().getCode() : null)
                .continentName(entity.getContinent() != null ? entity.getContinent().getName() : null)
                .currencyCode(entity.getCurrency() != null ? entity.getCurrency().getIsoCode() : null)
                .currencyName(entity.getCurrency() != null ? entity.getCurrency().getName() : null)
                .languages(mapLanguages(entity))
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public ContinentDto toContinentDto(Continent entity) {
        return ContinentDto.builder().code(entity.getCode()).name(entity.getName()).build();
    }

    public CurrencyDto toCurrencyDto(Currency entity) {
        return CurrencyDto.builder().isoCode(entity.getIsoCode()).name(entity.getName()).build();
    }

    public LanguageDto toLanguageDto(Language entity) {
        return LanguageDto.builder().isoCode(entity.getIsoCode()).name(entity.getName()).build();
    }

    private List<LanguageDto> mapLanguages(Country entity) {
        if (entity.getLanguages() == null || entity.getLanguages().isEmpty()) {
            return Collections.emptyList();
        }
        return entity.getLanguages().stream()
                .map(this::toLanguageDto)
                .toList();
    }
}
