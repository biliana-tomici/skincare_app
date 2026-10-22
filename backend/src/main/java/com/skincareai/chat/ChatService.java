package com.skincareai.chat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.skincareai.ai.AiClient;
import com.skincareai.ai.AiDtos;
import com.skincareai.analysis.SkinAnalysisService;
import com.skincareai.chat.dto.ChatDtos.ConversationResponse;
import com.skincareai.chat.dto.ChatDtos.ExchangeResponse;
import com.skincareai.chat.dto.ChatDtos.MessageResponse;
import com.skincareai.common.PageResponse;
import com.skincareai.common.exception.ApiException;
import com.skincareai.config.AppProperties;
import com.skincareai.user.UserRepository;

@Service
public class ChatService {

    private static final int TITLE_MAX_LENGTH = 60;

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final SkinAnalysisService analysisService;
    private final AiClient aiClient;
    private final TransactionTemplate tx;
    private final int historyLimit;

    public ChatService(ConversationRepository conversationRepository, MessageRepository messageRepository,
                       UserRepository userRepository, SkinAnalysisService analysisService, AiClient aiClient,
                       TransactionTemplate transactionTemplate, AppProperties appProperties) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.analysisService = analysisService;
        this.aiClient = aiClient;
        this.tx = transactionTemplate;
        this.historyLimit = Math.max(1, appProperties.ai().chatHistoryLimit());
    }

    @Transactional
    public ConversationResponse create(Long userId, String title) {
        ChatConversation conversation = new ChatConversation();
        conversation.setUser(userRepository.getReferenceById(userId));
        if (title != null && !title.isBlank()) {
            conversation.setTitle(title.trim());
        }
        return ConversationResponse.from(conversationRepository.save(conversation));
    }

    @Transactional(readOnly = true)
    public PageResponse<ConversationResponse> list(Long userId, Pageable pageable) {
        return PageResponse.of(conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId, pageable),
                ConversationResponse::from);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> messages(Long userId, Long conversationId) {
        find(userId, conversationId);
        return messageRepository.findByConversationIdOrderByCreatedAtAscIdAsc(conversationId).stream()
                .map(MessageResponse::from)
                .toList();
    }

    @Transactional
    public void delete(Long userId, Long conversationId) {
        conversationRepository.delete(find(userId, conversationId));
    }

    /**
     * Stores the user's message, asks the assistant for a reply and stores it. The AI call happens outside any
     * transaction; if it fails, the user's message is removed so the client can simply retry.
     */
    public ExchangeResponse send(Long userId, Long conversationId, String content) {
        String text = content.trim();
        record Prepared(ChatMessage userMessage, List<AiDtos.ChatMessage> history) {
        }

        Prepared prepared = tx.execute(status -> {
            ChatConversation conversation = find(userId, conversationId);
            if (ChatConversation.DEFAULT_TITLE.equals(conversation.getTitle())) {
                conversation.setTitle(text.length() > TITLE_MAX_LENGTH
                        ? text.substring(0, TITLE_MAX_LENGTH - 3) + "..." : text);
            }
            conversation.setUpdatedAt(Instant.now());
            ChatMessage userMessage = messageRepository.save(
                    new ChatMessage(conversation, ChatMessage.Role.USER, text));

            List<ChatMessage> recent = new ArrayList<>(messageRepository
                    .findByConversationIdOrderByCreatedAtDescIdDesc(conversationId, PageRequest.of(0, historyLimit)));
            Collections.reverse(recent);
            List<AiDtos.ChatMessage> history = recent.stream()
                    .map(m -> new AiDtos.ChatMessage(m.getRole().name().toLowerCase(Locale.ROOT), m.getContent()))
                    .toList();
            return new Prepared(userMessage, history);
        });

        String reply;
        try {
            reply = aiClient.chat(prepared.history(), analysisService.latestContext(userId).orElse(null));
        } catch (RuntimeException ex) {
            tx.executeWithoutResult(status -> messageRepository.deleteById(prepared.userMessage().getId()));
            throw ex;
        }

        ChatMessage assistantMessage = tx.execute(status -> {
            ChatConversation conversation = find(userId, conversationId);
            conversation.setUpdatedAt(Instant.now());
            return messageRepository.save(new ChatMessage(conversation, ChatMessage.Role.ASSISTANT, reply));
        });
        return new ExchangeResponse(MessageResponse.from(prepared.userMessage()),
                MessageResponse.from(assistantMessage));
    }

    private ChatConversation find(Long userId, Long conversationId) {
        return conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> ApiException.notFound("Conversation not found"));
    }
}
