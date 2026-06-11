package com.loopdfs.rdas.service;

import com.loopdfs.rdas.entity.Continent;
import com.loopdfs.rdas.entity.Country;
import com.loopdfs.rdas.entity.Currency;
import com.loopdfs.rdas.entity.Language;
import com.loopdfs.rdas.entity.SyncMetadata;
import com.loopdfs.rdas.integration.CountryInfoSoapClient;
import com.loopdfs.rdas.integration.generated.TContinent;
import com.loopdfs.rdas.integration.generated.TCountryCodeAndName;
import com.loopdfs.rdas.integration.generated.TCountryInfo;
import com.loopdfs.rdas.integration.generated.TCurrency;
import com.loopdfs.rdas.integration.generated.TLanguage;
import com.loopdfs.rdas.repository.ContinentRepository;
import com.loopdfs.rdas.repository.CountryRepository;
import com.loopdfs.rdas.repository.CurrencyRepository;
import com.loopdfs.rdas.repository.LanguageRepository;
import com.loopdfs.rdas.repository.SyncMetadataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Orchestrates bulk data synchronization from the SOAP provider into the local database.
 * Runs on startup and on a configurable schedule. Uses the local database as the
 * primary data store so that all REST API queries are served without SOAP calls,
 * keeping well within the 100 requests/minute rate limit.
 */
@Service
public class DataSyncService {

    private static final Logger log = LoggerFactory.getLogger(DataSyncService.class);

    private final CountryInfoSoapClient soapClient;
    private final CountryRepository countryRepository;
    private final ContinentRepository continentRepository;
    private final CurrencyRepository currencyRepository;
    private final LanguageRepository languageRepository;
    private final SyncMetadataRepository syncMetadataRepository;
    private final CacheManager cacheManager;
    private final AtomicBoolean syncInProgress = new AtomicBoolean(false);

    public DataSyncService(CountryInfoSoapClient soapClient,
                           CountryRepository countryRepository,
                           ContinentRepository continentRepository,
                           CurrencyRepository currencyRepository,
                           LanguageRepository languageRepository,
                           SyncMetadataRepository syncMetadataRepository,
                           CacheManager cacheManager) {
        this.soapClient = soapClient;
        this.countryRepository = countryRepository;
        this.continentRepository = continentRepository;
        this.currencyRepository = currencyRepository;
        this.languageRepository = languageRepository;
        this.syncMetadataRepository = syncMetadataRepository;
        this.cacheManager = cacheManager;
    }

    /**
     * Performs a full data synchronization from the SOAP provider.
     * Steps:
     * 1. Fetch continent, currency, and language reference lists (3 SOAP calls)
     * 2. Fetch all country codes (1 SOAP call)
     * 3. For each country, fetch full details (N SOAP calls, throttled)
     *
     * Total SOAP calls: ~4 + N (where N = number of countries, ~250)
     * At 100 req/min, full sync completes in ~3 minutes.
     */
    @Transactional
    public SyncMetadata synchronize() {
        if (!syncInProgress.compareAndSet(false, true)) {
            log.warn("Data sync already in progress, skipping");
            return getLastSyncStatus();
        }

        long startTime = System.currentTimeMillis();
        log.info("Starting full data synchronization from SOAP provider");

        SyncMetadata metadata = SyncMetadata.builder()
                .lastSyncTime(LocalDateTime.now())
                .status(SyncMetadata.SyncStatus.IN_PROGRESS)
                .build();
        syncMetadataRepository.save(metadata);

        try {
            Map<String, Continent> continents = syncContinents();
            Map<String, Currency> currencies = syncCurrencies();
            Map<String, Language> languages = syncLanguages();
            int countryCount = syncCountries(continents, currencies, languages);

            long duration = System.currentTimeMillis() - startTime;
            metadata.setStatus(SyncMetadata.SyncStatus.SUCCESS);
            metadata.setCountriesSynced(countryCount);
            metadata.setDurationMs(duration);
            syncMetadataRepository.save(metadata);

            evictAllCaches();
            log.info("Data sync completed: {} countries synced in {}ms", countryCount, duration);
            return metadata;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            metadata.setStatus(SyncMetadata.SyncStatus.FAILED);
            metadata.setErrorMessage(e.getMessage());
            metadata.setDurationMs(duration);
            syncMetadataRepository.save(metadata);
            log.error("Data sync failed after {}ms: {}", duration, e.getMessage(), e);
            return metadata;

        } finally {
            syncInProgress.set(false);
        }
    }

    public SyncMetadata getLastSyncStatus() {
        return syncMetadataRepository.findTopByOrderByLastSyncTimeDesc().orElse(null);
    }

    public boolean isSyncInProgress() {
        return syncInProgress.get();
    }

    private Map<String, Continent> syncContinents() {
        List<TContinent> soapContinents = soapClient.listContinents();
        Map<String, Continent> map = new HashMap<>();
        for (TContinent tc : soapContinents) {
            Continent c = Continent.builder().code(tc.getSCode()).name(tc.getSName()).build();
            continentRepository.save(c);
            map.put(c.getCode(), c);
        }
        log.info("Synced {} continents", map.size());
        return map;
    }

    private Map<String, Currency> syncCurrencies() {
        List<TCurrency> soapCurrencies = soapClient.listCurrencies();
        Map<String, Currency> map = new HashMap<>();
        for (TCurrency tc : soapCurrencies) {
            Currency c = Currency.builder().isoCode(tc.getSISOCode()).name(tc.getSName()).build();
            currencyRepository.save(c);
            map.put(c.getIsoCode(), c);
        }
        log.info("Synced {} currencies", map.size());
        return map;
    }

    private Map<String, Language> syncLanguages() {
        List<TLanguage> soapLanguages = soapClient.listLanguages();
        Map<String, Language> map = new HashMap<>();
        for (TLanguage tl : soapLanguages) {
            Language l = Language.builder().isoCode(tl.getSISOCode()).name(tl.getSName()).build();
            languageRepository.save(l);
            map.put(l.getIsoCode(), l);
        }
        log.info("Synced {} languages", map.size());
        return map;
    }

    private int syncCountries(Map<String, Continent> continents,
                              Map<String, Currency> currencies,
                              Map<String, Language> languages) {
        List<TCountryCodeAndName> countryCodes = soapClient.listAllCountries();
        int count = 0;

        for (TCountryCodeAndName entry : countryCodes) {
            String isoCode = entry.getSISOCode();
            if (isoCode == null || isoCode.isBlank()) continue;

            try {
                TCountryInfo info = soapClient.getFullCountryInfo(isoCode);
                if (info == null || info.getSName() == null || info.getSName().isBlank()) continue;

                Country country = Country.builder()
                        .isoCode(isoCode)
                        .name(info.getSName())
                        .capitalCity(info.getSCapitalCity())
                        .phoneCode(info.getSPhoneCode())
                        .flagUrl(info.getSCountryFlag())
                        .continent(continents.get(info.getSContinentCode()))
                        .currency(currencies.get(info.getSCurrencyISOCode()))
                        .languages(new HashSet<>())
                        .build();

                if (info.getLanguages() != null && info.getLanguages().getTLanguage() != null) {
                    for (TLanguage tl : info.getLanguages().getTLanguage()) {
                        Language lang = languages.get(tl.getSISOCode());
                        if (lang != null) {
                            country.getLanguages().add(lang);
                        }
                    }
                }

                countryRepository.save(country);
                count++;

                if (count % 50 == 0) {
                    log.info("Sync progress: {}/{} countries processed", count, countryCodes.size());
                }

            } catch (Exception e) {
                log.warn("Failed to sync country isoCode={}: {}", isoCode, e.getMessage());
            }
        }
        return count;
    }

    private void evictAllCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });
        log.info("All caches evicted after data sync");
    }
}
