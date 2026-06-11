package com.loopdfs.rdas.scheduler;

import com.loopdfs.rdas.service.DataSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Triggers data synchronization on application startup and on a recurring schedule.
 * The default schedule is every 24 hours, which keeps reference data fresh
 * while using only ~254 SOAP calls per sync cycle (well within the 100/min limit
 * since the sync is throttled over ~3 minutes).
 */
@Component
public class DataSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(DataSyncScheduler.class);

    private final DataSyncService dataSyncService;

    public DataSyncScheduler(DataSyncService dataSyncService) {
        this.dataSyncService = dataSyncService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("Application started — triggering initial data synchronization");
        dataSyncService.synchronize();
    }

    @Scheduled(cron = "${rdas.sync.cron:0 0 2 * * ?}")
    public void scheduledSync() {
        log.info("Scheduled data sync triggered");
        dataSyncService.synchronize();
    }
}
