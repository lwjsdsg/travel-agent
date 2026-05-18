package com.travel.aligo.application.service;

import com.travel.aligo.infrastructure.external.openai.AiCircuitBreakerState;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiHealthService {

    private final ResilientAiService resilientAiService;

    public String healthReport() {
        //获取当前熔断器快照
        AiCircuitBreakerState.Snapshot snapshot = resilientAiService.snapshot();
        //健康探测
        String probe = resilientAiService.healthProbe();

        return """
                AI健康检查：
                - 熔断状态：%s
                - 连续失败：%d
                - 半开恢复时间：%s
                - 探测结果：%s
                """.formatted(
                snapshot.getState(),
                snapshot.getConsecutiveFailures(),
                snapshot.getOpenUntil(),
                probe
        );
    }
}
