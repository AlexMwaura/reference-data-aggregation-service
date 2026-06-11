package com.loopdfs.rdas.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Caffeine cache for API responses. Country reference data changes infrequently,
 * so a 1-hour TTL provides strong read performance while the scheduled sync
 * ensures eventual consistency with the SOAP provider.
 */
@Configuration
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cm = new CaffeineCacheManager(
                "countries", "countryDetail", "continents", "currencies", "languages", "countriesByCurrency");
        cm.setCaffeine(Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(1, TimeUnit.HOURS)
                .recordStats());
        return cm;
    }
}
