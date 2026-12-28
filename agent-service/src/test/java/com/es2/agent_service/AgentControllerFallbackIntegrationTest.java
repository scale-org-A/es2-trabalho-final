package com.es2.agent_service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"agent.llm-available=false", "eureka.client.enabled=false"})
@AutoConfigureMockMvc
class AgentControllerFallbackIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturnFallbackWhenMockLlmIsUnavailable() throws Exception {
        String body = """
                {
                  "conversationId": "4fd4e06a-2b50-45b1-9d80-fd4a56ef9911",
                  "userId": "af5e26aa-93a9-4f6b-80df-85f3be925f2d",
                  "message": "Calcule 2 + 2 e explique o resultado.",
                  "useMemory": false,
                  "useRetrieval": false
                }
                """;

        mockMvc.perform(post("/v1/agents/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Correlation-Id", "9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa")
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.degraded").value(true))
                .andExpect(jsonPath("$.errorCode").value("LLM_UNAVAILABLE"))
                .andExpect(jsonPath("$.steps[0].type").value("TOOL_CALL"))
                .andExpect(jsonPath("$.steps[1].type").value("LLM_CALL"))
                .andExpect(jsonPath("$.steps[1].status").value("FAILED"))
                .andExpect(jsonPath("$.steps[2].type").value("FALLBACK"))
                .andExpect(jsonPath("$.steps[2].service").value("agent-service"));
    }
}
