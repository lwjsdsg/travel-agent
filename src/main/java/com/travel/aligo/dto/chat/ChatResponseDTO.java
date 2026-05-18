package com.travel.aligo.dto.chat;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ChatResponseDTO {

    /**
     * AI回复内容
     */
    private String reply;

    /**
     * 总结
     */
    private Object itinerary;

    /**
     * 状态
     */
    private String status;
}