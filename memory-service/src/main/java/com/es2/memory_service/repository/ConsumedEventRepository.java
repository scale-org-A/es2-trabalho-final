package com.es2.memory_service.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.es2.memory_service.model.ConsumedEvent;

public interface ConsumedEventRepository extends JpaRepository<ConsumedEvent, UUID> {
}
