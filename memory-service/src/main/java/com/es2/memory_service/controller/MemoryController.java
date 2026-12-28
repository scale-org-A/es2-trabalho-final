package com.es2.memory_service.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.es2.memory_service.dto.ConversationMessageDTO;
import com.es2.memory_service.dto.ConversationResponse;
import com.es2.memory_service.dto.MemoryMessageRequest;
import com.es2.memory_service.dto.MemoryMessageResponse;
import com.es2.memory_service.model.Message;
import com.es2.memory_service.service.ConversationService;
import com.es2.memory_service.service.MessageService;
import com.es2.memory_service.service.RedisMemoryService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/memory")
public class MemoryController {

    private final ConversationService conversationService;
    private final MessageService messageService;
    private final RedisMemoryService redisMemoryService;

    public MemoryController(
            ConversationService conversationService,
            MessageService messageService,
            RedisMemoryService redisMemoryService) {

        this.conversationService = conversationService;
        this.messageService = messageService;
        this.redisMemoryService = redisMemoryService;
    }

    @PostMapping("/messages")
    public MemoryMessageResponse saveMessage(

            @RequestHeader(
                    value = "X-Correlation-Id",
                    required = false)
            String correlationId,

            @RequestHeader(
                    value = "X-User-Id",
                    required = false)
            String userHeader,

            @Valid @RequestBody
            MemoryMessageRequest request) {

        UUID conversationId =
                UUID.fromString(
                        request.getConversationId());

        conversationService
                .getOrCreateConversation(
                        conversationId,
                        request.getUserId());

        Message message =
                messageService.addMessage(
                        conversationId,
                        request.getRole(),
                        request.getContent());

        return new MemoryMessageResponse(
                message.getId().toString(),
                "SAVED");
    }

    @GetMapping("/conversations/{conversationId}")
    public ConversationResponse getConversation(

            @RequestHeader(
                    value = "X-Correlation-Id",
                    required = false)
            String correlationId,

            @RequestHeader(
                    value = "X-User-Id",
                    required = false)
            String userHeader,

            @PathVariable
            UUID conversationId) {

        List<ConversationMessageDTO> messages =
                messageService
                        .getMessages(conversationId)
                        .stream()
                        .map(ConversationMessageDTO::from)
                        .toList();

        return new ConversationResponse(
                conversationId.toString(),
                messages);
    }

    @GetMapping("/conversations/{conversationId}/short-term")
    public List<String> getShortTermMemory(@PathVariable UUID conversationId) {
        return redisMemoryService.getMessages(conversationId);
    }
}
