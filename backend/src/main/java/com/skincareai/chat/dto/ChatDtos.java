package com.skincareai.chat.dto;

import java.time.Instant;

import com.skincareai.chat.ChatConversation;
import com.skincareai.chat.ChatMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record CreateConversationRequest(@Size(max = 100) String title) {
    }

    public record SendMessageRequest(@NotBlank @Size(max = 4000) String content) {
    }

    public record ConversationResponse(Long id, String title, Instant createdAt, Instant updatedAt) {

        public static ConversationResponse from(ChatConversation c) {
            return new ConversationResponse(c.getId(), c.getTitle(), c.getCreatedAt(), c.getUpdatedAt());
        }
    }

    public record MessageResponse(Long id, ChatMessage.Role role, String content, Instant createdAt) {

        public static MessageResponse from(ChatMessage m) {
            return new MessageResponse(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt());
        }
    }

    public record ExchangeResponse(MessageResponse userMessage, MessageResponse assistantMessage) {
    }
}
