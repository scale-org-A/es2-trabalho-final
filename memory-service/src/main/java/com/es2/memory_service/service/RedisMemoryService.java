package com.es2.memory_service.service;

import java.util.List;
import java.util.UUID;
import java.time.Duration;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisMemoryService {

    private final RedisTemplate<String, String> redisTemplate;

    public RedisMemoryService(
            RedisTemplate<String, String> redisTemplate) {

        this.redisTemplate = redisTemplate;
    }

    public void saveMessage(
            UUID conversationId,
            String message) {

        String key =
                "memory:" + conversationId;

        redisTemplate
                .opsForList()
                .rightPush(key, message);
        redisTemplate.expire(key, Duration.ofHours(24));
    }

    public List<String> getMessages(
            UUID conversationId) {

        String key =
                "memory:" + conversationId;

        return redisTemplate
                .opsForList()
                .range(key, 0, -1);
    }

    public void clearMemory(
            UUID conversationId) {

        redisTemplate.delete(
                "memory:" + conversationId);
    }
}
