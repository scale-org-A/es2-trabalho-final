package com.es2.memory_service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "consumed_events")
public class ConsumedEvent {

    @Id
    private UUID eventId;

    @Column(nullable = false)
    private LocalDateTime consumedAt;

    protected ConsumedEvent() {
    }

    public ConsumedEvent(UUID eventId, LocalDateTime consumedAt) {
        this.eventId = eventId;
        this.consumedAt = consumedAt;
    }
}
