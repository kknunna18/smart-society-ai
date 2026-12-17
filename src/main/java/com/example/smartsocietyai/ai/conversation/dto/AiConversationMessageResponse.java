package com.example.smartsocietyai.ai.conversation.dto;
import java.time.LocalDateTime;
public record AiConversationMessageResponse(String role, String content, LocalDateTime createdAt) {}