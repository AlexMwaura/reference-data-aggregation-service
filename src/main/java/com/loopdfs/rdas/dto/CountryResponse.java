package com.loopdfs.rdas.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CountryResponse {

    private String isoCode;
    private String name;
    private String capitalCity;
    private String phoneCode;
    private String flagUrl;
    private String continentCode;
    private String continentName;
    private String currencyCode;
    private String currencyName;
    private List<LanguageDto> languages;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;
}
