package com.travel.aligo.infrastructure.external.openai;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LLM 熔断器状态管理器

 * 作用：
 * 1. 统计连续失败次数
 * 2. 达到阈值后自动熔断
 * 3. 到达恢复时间后进入半开状态
 * 4. 半开状态只允许一次探测请求

 * 注意：
 * - 这是内存态，应用重启后状态会重置
 * - 适合单机或单实例场景
 */
@Component
public class AiCircuitBreakerState {

    /**
     * 熔断器状态：
     * CLOSED   = 正常放行
     * OPEN     = 熔断中，直接拒绝请求
     * HALF_OPEN = 半开，允许一次探测请求
     */
    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    /**
     * 连续失败达到这个次数后，进入熔断
     */
    private static final int FAILURE_THRESHOLD = 3;

    /**
     * 熔断持续时间
     * 这里是 30 秒，30 秒后允许进入半开状态试探恢复
     */
    private static final long OPEN_DURATION_MILLIS = 30_000L;

    /**
     * 连续失败计数器
     * 用 AtomicInteger 是为了在并发场景下更安全
     */
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);

    /**
     * 当前熔断状态
     */
    private volatile State state = State.CLOSED;

    /**
     * 熔断结束时间点（时间戳）
     * state = OPEN 时有效
     */
    private volatile long openUntilMillis = 0L;

    /**
     * 半开状态下是否已经放行过一次探测请求
     * true 表示这次半开名额已经用掉了
     */
    private volatile boolean halfOpenProbeInFlight = false;

    /**
     * 判断当前是否允许发起请求

     * 逻辑：
     * 1. CLOSED -> 永远允许
     * 2. OPEN   -> 如果还没到恢复时间，拒绝；到了就切到 HALF_OPEN
     * 3. HALF_OPEN -> 只允许一次探测请求
     */
    public synchronized boolean allowRequest() {
        long now = System.currentTimeMillis();

        // 正常状态，直接放行
        if (state == State.CLOSED) {
            return true;
        }

        // 熔断状态：如果还没到恢复时间，拒绝请求
        if (state == State.OPEN) {
            if (now < openUntilMillis) {
                return false;
            }

            // 熔断时间到了，切换到半开状态
            state = State.HALF_OPEN;
            halfOpenProbeInFlight = false;
        }

        // 半开状态：只允许一次请求探测
        if (state == State.HALF_OPEN) {
            if (halfOpenProbeInFlight) {
                return false;
            }

            // 抢到这次探测资格
            halfOpenProbeInFlight = true;
            return true;
        }

        return true;
    }

    /**
     * 请求成功后的处理

     * 作用：
     * 1. 清空连续失败计数
     * 2. 熔断器恢复到 CLOSED
     */
    public synchronized void recordSuccess() {
        consecutiveFailures.set(0);
        state = State.CLOSED;
        openUntilMillis = 0L;
        halfOpenProbeInFlight = false;
    }

    /**
     * 请求失败后的处理
     *
     * @param retryable 这次失败是否属于可重试/可计入熔断的错误

     * 逻辑：
     * 1. 非 retryable 错误不计入熔断
     * 2. retryable 错误累加失败次数
     * 3. 如果失败次数达到阈值，或者半开探测失败，直接进入 OPEN
     */
    public synchronized void recordFailure(boolean retryable) {
        if (!retryable) {
            return;
        }

        //失败次数
        int failures = consecutiveFailures.incrementAndGet();

        // 半开状态下一旦失败，立即重新熔断
        // 或者连续失败达到阈值，也进入熔断
        if (state == State.HALF_OPEN || failures >= FAILURE_THRESHOLD) {
            state = State.OPEN;
            openUntilMillis = System.currentTimeMillis() + OPEN_DURATION_MILLIS;
            halfOpenProbeInFlight = false;
        }

    }

    /**
     * 获取当前熔断器快照

     * 用于 health 接口或日志输出
     */
    public synchronized Snapshot snapshot() {
        long now = System.currentTimeMillis();
        long waitMillis = state == State.OPEN ? Math.max(0L, openUntilMillis - now) : 0L;

        return new Snapshot(
                state,
                consecutiveFailures.get(),
                Instant.ofEpochMilli(openUntilMillis),
                waitMillis
        );
    }

    /**
     * 熔断状态快照
     * 只读对象，方便外部查看当前状态
     */
    public static final class Snapshot {
        private final State state;
        private final int consecutiveFailures;
        private final Instant openUntil;
        private final long waitMillis;

        public Snapshot(State state, int consecutiveFailures, Instant openUntil, long waitMillis) {
            this.state = state;
            this.consecutiveFailures = consecutiveFailures;
            this.openUntil = openUntil;
            this.waitMillis = waitMillis;
        }

        public State getState() {
            return state;
        }

        public int getConsecutiveFailures() {
            return consecutiveFailures;
        }

        public Instant getOpenUntil() {
            return openUntil;
        }

        public long getWaitMillis() {
            return waitMillis;
        }
    }
}
