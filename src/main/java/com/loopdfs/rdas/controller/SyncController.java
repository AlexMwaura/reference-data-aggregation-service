package com.loopdfs.rdas.controller;

import com.loopdfs.rdas.dto.SyncStatusResponse;
import com.loopdfs.rdas.entity.SyncMetadata;
import com.loopdfs.rdas.service.DataSyncService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class SyncController {

    private final DataSyncService dataSyncService;

    public SyncController(DataSyncService dataSyncService) {
        this.dataSyncService = dataSyncService;
    }

    @PostMapping("/sync")
    public ResponseEntity<SyncStatusResponse> triggerSync() {
        SyncMetadata result = dataSyncService.synchronize();
        return ResponseEntity.ok(toResponse(result));
    }

    @GetMapping("/sync/status")
    public ResponseEntity<SyncStatusResponse> getSyncStatus() {
        SyncMetadata metadata = dataSyncService.getLastSyncStatus();
        if (metadata == null) {
            return ResponseEntity.ok(SyncStatusResponse.builder()
                    .status("NEVER_RUN")
                    .syncInProgress(dataSyncService.isSyncInProgress())
                    .build());
        }
        return ResponseEntity.ok(toResponse(metadata));
    }

    private SyncStatusResponse toResponse(SyncMetadata metadata) {
        return SyncStatusResponse.builder()
                .status(metadata.getStatus().name())
                .countriesSynced(metadata.getCountriesSynced())
                .durationMs(metadata.getDurationMs())
                .errorMessage(metadata.getErrorMessage())
                .lastSyncTime(metadata.getLastSyncTime())
                .syncInProgress(dataSyncService.isSyncInProgress())
                .build();
    }
}
