package com.travel.aligo.infrastructure.external.openai;

import com.travel.aligo.ai.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * LLM 保护层

 * 作用：
 * 1. 在真正调用 LLM 前先检查熔断状态
 * 2. 对可重试错误进行指数退避重试
 * 3. 记录成功/失败，驱动熔断器状态变化
 * 4. 提供 health 探测能力

 * 说明：
 * - 这里不负责真正发请求，真正发请求的是 AiService 的实现类 OpenAiServiceImpl
 * - 这里是对 AiService 的“外层包装”
 */
@Service
@RequiredArgsConstructor
public class ResilientAiService {

    /**
     * 真实的 AI 调用实现
     */
    private final AiService delegate;

    /**
     * 熔断状态管理器
     */
    private final AiCircuitBreakerState circuitBreakerState;

    /**
     * 最大重试次数
     * 这里表示：第一次失败后，最多再重试 2 次
     * 总共最多 3 次尝试
     */
    private static final int MAX_RETRIES = 2;

    /**
     * 指数退避的基础等待时间
     * 第一次重试等待 200ms，第二次 400ms，第三次 800ms ...
     */
    private static final long BASE_BACKOFF_MILLIS = 200L;

    /**
     * 单次退避等待上限
     * 防止等待时间增长太夸张
     */
    private static final long MAX_BACKOFF_MILLIS = 2_000L;

    /**
     * 对外提供 chat 调用
     * 这里会自动走：
     * 熔断检查 -> 重试 -> 成功/失败记录
     */
    public String chat(String prompt) {
        //executeWithRetry(...) 先执行
        //()-> delegate.chat(prompt) 只是传入一个延迟执行的动作
        //delegate.chat(prompt) 要等到 supplier.get() 才执行
        return executeWithRetry(() -> delegate.chat(prompt));
    }

    /**
     * 对外提供 embedding 调用
     * 同样走熔断和重试
     */
    public List<Float> embedding(String text) {
        return executeWithRetry(() -> delegate.embedding(text));
    }

    /**
     * 健康探测

     * 逻辑：
     * 1. 先看熔断器是否允许一次请求
     * 2. 如果已经熔断，直接返回当前状态
     * 3. 如果允许，则发一个很轻量的探测请求
     * 4. 成功就恢复熔断器状态，失败就继续记录失败
     */
    public String healthProbe() {
        if (!circuitBreakerState.allowRequest()) {
            AiCircuitBreakerState.Snapshot snapshot = circuitBreakerState.snapshot();
            return buildUnavailableMessage(snapshot);
        }

        try {
            // 用一个极短 prompt 做探测
            String probePrompt = """
                    只回答OK，不要解释。
                    """;

            String result = executeWithoutRetry(() -> delegate.chat(probePrompt));
            //到这里说明请求成功，恢复熔断器状态
            circuitBreakerState.recordSuccess();
            return "LLM可达: " + abbreviate(result);
        } catch (Exception e) {
            //请求失败后的处理，决定是否熔断
            circuitBreakerState.recordFailure(isRetryable(e));
            AiCircuitBreakerState.Snapshot snapshot = circuitBreakerState.snapshot();
            return buildUnavailableMessage(snapshot) + "；探测失败: " + conciseMessage(e);
        }
    }

    /**
     * 返回当前熔断器快照
     * 主要给 health 接口使用
     */
    public AiCircuitBreakerState.Snapshot snapshot() {
        return circuitBreakerState.snapshot();
    }

    /**
     * 组装“不可用”提示
     */
    private String buildUnavailableMessage(AiCircuitBreakerState.Snapshot snapshot) {
        return "服务暂时不可用"
                + "，熔断状态=" + snapshot.getState()
                + "，连续失败=" + snapshot.getConsecutiveFailures()
                + (snapshot.getWaitMillis() > 0 ? "，剩余等待=" + snapshot.getWaitMillis() + "ms" : "");
    }

    /**
     * 带重试的执行入口

     * 执行流程：
     * 1. 先看熔断器是否允许请求
     * 2. 调用 delegate
     * 3. 如果成功，重置熔断器
     * 4. 如果失败且是可重试错误，按指数退避重试
     * 5. 超过最大次数后抛出异常
     */
    private <T> T executeWithRetry(Supplier<T> supplier) {
        //先看熔断器是否放行
        if (!circuitBreakerState.allowRequest()) {
            throw new AiException("服务暂时不可用", false);
        }

        int attempt = 0;

        //进入重试循环，直到成功返回、或者不允许重试、或者重试次数用完才会退出
        while (true) {
            try {
                //第一次真正调用 LLM
                T result = supplier.get();
                //成功就直接返回
                circuitBreakerState.recordSuccess();
                return result;
            } catch (Exception e) {
                //是不是“可重试错误”
                boolean retryable = isRetryable(e);
                //请求失败后的处理
                circuitBreakerState.recordFailure(retryable);

                // 非可重试错误，或者已经重试够了，直接抛出
                if (!retryable || attempt >= MAX_RETRIES) {
                    throw unwrap(e);
                }

                // 先等一会儿，再进行下一次尝试
                sleepBackoff(attempt);
                attempt++;

                // 等待后再次检查熔断器，在等待这段时间里，可能其他并发请求又失败了、熔断器已经被打成 OPEN
                //那就没必要继续重试了，直接停掉
                if (!circuitBreakerState.allowRequest()) {
                    throw new AiException("服务暂时不可用", false);
                }
            }
        }
    }

    /**
     * 不带重试的执行入口
     * 健康探测时用，避免探测本身再叠加重试
     */
    private <T> T executeWithoutRetry(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            throw unwrap(e);
        }
    }

    /**
     * 判断异常是否属于可重试错误

     * 只要满足以下之一就认为可以重试：
     * - 是 AiException 且标记为 retryable
     * - 底层是 IOException
     * - 异常信息里包含常见的网络/服务错误关键字
     */
    private boolean isRetryable(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof AiException aiException) {
                return aiException.isRetryable();
            }
            if (current instanceof java.io.IOException) {
                return true;
            }
            current = current.getCause();
        }

        String message = throwable.getMessage();
        if (message == null) {
            return false;
        }

        return message.contains("429")
                || message.contains("timeout")
                || message.contains("超时")
                || message.contains("连接")
                || message.contains("503")
                || message.contains("502")
                || message.contains("500");
    }

    /**
     * 把普通异常转换成 AiException，保留 retryable 属性
     */
    private AiException unwrap(Exception e) {
        if (e instanceof AiException aiException) {
            return aiException;
        }
        if (e.getCause() instanceof AiException aiException) {
            return aiException;
        }
        return new AiException(e.getMessage() == null ? "AI调用失败" : e.getMessage(), isRetryable(e), -1, e);
    }

    /**
     * 指数退避等待

     * attempt = 0 -> 200ms
     * attempt = 1 -> 400ms
     * attempt = 2 -> 800ms
     */
    private void sleepBackoff(int attempt) {
        long delay = Math.min(MAX_BACKOFF_MILLIS, BASE_BACKOFF_MILLIS * (1L << attempt));
        try {
            TimeUnit.MILLISECONDS.sleep(delay);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new AiException("重试等待被中断", true, -1, ie);
        }
    }

    /**
     * 生成简短错误信息
     */
    private String conciseMessage(Throwable e) {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName() : message;
    }

    /**
     * 把结果截短，避免 health 输出太长
     */
    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text.replaceAll("\\s+", " ").trim();
        return cleaned.length() <= 80 ? cleaned : cleaned.substring(0, 80) + "...";
    }
}
