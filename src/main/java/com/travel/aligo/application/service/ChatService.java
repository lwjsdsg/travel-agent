package com.travel.aligo.application.service;

import com.travel.aligo.dto.chat.ChatRequestDTO;
import com.travel.aligo.dto.chat.ChatResponseDTO;

public interface ChatService {
    ChatResponseDTO chat(String userId, ChatRequestDTO request);
}
