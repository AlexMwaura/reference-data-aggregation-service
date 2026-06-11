package com.loopdfs.rdas.integration;

import com.loopdfs.rdas.integration.generated.*;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SOAP client wrapping all CountryInfoService operations used during data synchronization.
 * Protected by circuit breaker and retry to handle upstream instability.
 */
@Component
public class CountryInfoSoapClient {

    private static final Logger log = LoggerFactory.getLogger(CountryInfoSoapClient.class);
    private static final String CB_NAME = "soapService";

    private final CountryInfoServiceSoapType soapPort;

    public CountryInfoSoapClient(CountryInfoServiceSoapType soapPort) {
        this.soapPort = soapPort;
    }

    @CircuitBreaker(name = CB_NAME, fallbackMethod = "listCountriesFallback")
    @Retry(name = CB_NAME)
    public List<TCountryCodeAndName> listAllCountries() {
        log.info("SOAP: fetching all country codes and names");
        ArrayOftCountryCodeAndName result = soapPort.listOfCountryNamesByName();
        return result != null ? result.getTCountryCodeAndName() : List.of();
    }

    @CircuitBreaker(name = CB_NAME, fallbackMethod = "fullCountryInfoFallback")
    @Retry(name = CB_NAME)
    public TCountryInfo getFullCountryInfo(String isoCode) {
        log.debug("SOAP: fetching full info for isoCode={}", isoCode);
        return soapPort.fullCountryInfo(isoCode);
    }

    @CircuitBreaker(name = CB_NAME, fallbackMethod = "listContinentsFallback")
    @Retry(name = CB_NAME)
    public List<TContinent> listContinents() {
        log.info("SOAP: fetching continent list");
        return soapPort.listOfContinentsByName().getTContinent();
    }

    @CircuitBreaker(name = CB_NAME, fallbackMethod = "listCurrenciesFallback")
    @Retry(name = CB_NAME)
    public List<TCurrency> listCurrencies() {
        log.info("SOAP: fetching currency list");
        return soapPort.listOfCurrenciesByName().getTCurrency();
    }

    @CircuitBreaker(name = CB_NAME, fallbackMethod = "listLanguagesFallback")
    @Retry(name = CB_NAME)
    public List<TLanguage> listLanguages() {
        log.info("SOAP: fetching language list");
        return soapPort.listOfLanguagesByName().getTLanguage();
    }

    @SuppressWarnings("unused")
    private List<TCountryCodeAndName> listCountriesFallback(Throwable t) {
        log.error("SOAP fallback: listAllCountries failed - {}", t.getMessage());
        return List.of();
    }

    @SuppressWarnings("unused")
    private TCountryInfo fullCountryInfoFallback(String isoCode, Throwable t) {
        log.error("SOAP fallback: fullCountryInfo failed for isoCode={} - {}", isoCode, t.getMessage());
        return null;
    }

    @SuppressWarnings("unused")
    private List<TContinent> listContinentsFallback(Throwable t) {
        log.error("SOAP fallback: listContinents failed - {}", t.getMessage());
        return List.of();
    }

    @SuppressWarnings("unused")
    private List<TCurrency> listCurrenciesFallback(Throwable t) {
        log.error("SOAP fallback: listCurrencies failed - {}", t.getMessage());
        return List.of();
    }

    @SuppressWarnings("unused")
    private List<TLanguage> listLanguagesFallback(Throwable t) {
        log.error("SOAP fallback: listLanguages failed - {}", t.getMessage());
        return List.of();
    }
}
