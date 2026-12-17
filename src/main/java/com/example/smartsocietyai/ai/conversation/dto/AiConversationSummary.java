package com.example.smartsocietyai.ai.conversation.dto;
import java.time.LocalDateTime;
public record AiConversationSummary(String conversationId, Long societyId, String title, String lastMessage, LocalDateTime createdAt, LocalDateTime updatedAt) {}