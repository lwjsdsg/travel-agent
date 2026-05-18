package com.travel.aligo.controller;

import com.travel.aligo.application.service.ChatService;
import com.travel.aligo.auth.security.AuthenticatedUser;
import com.travel.aligo.dto.chat.ChatRequestDTO;
import com.travel.aligo.dto.chat.ChatResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    public ChatResponseDTO chat(@RequestBody ChatRequestDTO request, HttpServletRequest httpServletRequest) {
        AuthenticatedUser user = (AuthenticatedUser) httpServletRequest.getAttribute("authenticatedUser");
        if (user == null) {
            ChatResponseDTO response = new ChatResponseDTO();
            response.setReply("未登录或登录已过期");
            response.setStatus("error");
            return response;
        }

        return chatService.chat(user.getUserId(), request);
    }
}
