package com.loopdfs.rdas.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Tracks the last successful data synchronization from the SOAP provider.
 * Used by the resilience layer to determine data freshness and by
 * the scheduler to decide whether a new sync is needed.
 */
@Entity
@Table(name = "sync_metadata")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SyncMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime lastSyncTime;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private SyncStatus status;

    private int countriesSynced;

    private String errorMessage;

    private long durationMs;

    public enum SyncStatus {
        SUCCESS, FAILED, IN_PROGRESS
    }
}
