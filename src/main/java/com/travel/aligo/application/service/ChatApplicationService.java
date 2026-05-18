package com.travel.aligo.application.service;

import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.agent.finalizer.AgentFinalizer;
import com.travel.aligo.agent.model.AgentResponse;
import com.travel.aligo.agent.model.Plan;
import com.travel.aligo.agent.orchestrator.OrchestratorAgent;
import com.travel.aligo.agent.planner.IntentionAgent;
import com.travel.aligo.dto.chat.ChatRequestDTO;
import com.travel.aligo.dto.chat.ChatResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatApplicationService implements ChatService {

    private final OrchestratorAgent orchestratorAgent;
    private final IntentionAgent intentionAgent;
    private final AgentFinalizer agentFinalizer;
    private final AiHealthService aiHealthService;

    @Override
    public ChatResponseDTO chat(String userId, ChatRequestDTO request) {

        ChatResponseDTO response = new ChatResponseDTO();

        String message = request.getMessage();

        if (message != null && "health".equalsIgnoreCase(message.trim())) {
            response.setReply(aiHealthService.healthReport());
            response.setStatus("success");
            return response;
        }

        if (userId == null || userId.isBlank()) {
            response.setReply("userId不能为空");
            response.setStatus("error");
            return response;
        }
        if (message == null || message.isBlank()) {
            response.setReply("message不能为空");
            response.setStatus("error");
            return response;
        }

        try {
            //生成执行计划
            Plan plan = intentionAgent.decide(userId, message);
            //执行
            ExecutionContext context = orchestratorAgent.run(userId, plan, message);
            //返回结果
            AgentResponse finalize = agentFinalizer.finalize(userId, message, context);

            response.setReply(finalize.getAnswer());
            response.setItinerary(finalize.getItinerary());
            response.setStatus("success");

        } catch (Exception e) {
            response.setReply("系统异常: " + e.getMessage());
            response.setStatus("error");
        }

        return response;
    }
}
