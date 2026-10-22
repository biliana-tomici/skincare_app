package com.skincareai.chat;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.skincareai.chat.dto.ChatDtos.ConversationResponse;
import com.skincareai.chat.dto.ChatDtos.CreateConversationRequest;
import com.skincareai.chat.dto.ChatDtos.ExchangeResponse;
import com.skincareai.chat.dto.ChatDtos.MessageResponse;
import com.skincareai.chat.dto.ChatDtos.SendMessageRequest;
import com.skincareai.common.PageResponse;
import com.skincareai.security.UserPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/chat/conversations")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse create(@AuthenticationPrincipal UserPrincipal principal,
                                       @Valid @RequestBody(required = false) CreateConversationRequest request) {
        return chatService.create(principal.id(), request == null ? null : request.title());
    }

    @GetMapping
    public PageResponse<ConversationResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PageableDefault(size = 20) Pageable pageable) {
        return chatService.list(principal.id(), pageable);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        chatService.delete(principal.id(), id);
    }

    @GetMapping("/{id}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return chatService.messages(principal.id(), id);
    }

    @PostMapping("/{id}/messages")
    public ExchangeResponse send(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                 @Valid @RequestBody SendMessageRequest request) {
        return chatService.send(principal.id(), id, request.content());
    }
}
