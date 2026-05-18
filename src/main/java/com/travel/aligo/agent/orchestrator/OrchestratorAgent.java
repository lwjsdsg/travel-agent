package com.travel.aligo.agent.orchestrator;

import com.travel.aligo.agent.executor.AgentExecutor;
import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.agent.model.Plan;
import com.travel.aligo.agent.model.Step;
import com.travel.aligo.memory.facade.MemoryFacade;
import com.travel.aligo.memory.summary.MemoryExtractService;
import com.travel.aligo.skill.model.SkillResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrchestratorAgent {

    private final AgentExecutor agentExecutor;
    private final MemoryFacade memoryFacade;

    //添加线程池
    private final ExecutorService parallelExecutor = Executors.newFixedThreadPool(6);

    /**
     * 总入口（按依赖关系调度步骤）
     */
    public ExecutionContext run(String userId, Plan plan, String userInput) {

        // 记录用户输入（短期记忆）
        memoryFacade.saveUserMessage(userId, userInput);

        if (plan == null || plan.getSteps() == null || plan.getSteps().isEmpty()) {
            throw new RuntimeException("没有可执行步骤");
        }

        // 获取 intentionAgent 里的记忆
        ExecutionContext context = plan.getExecutionContext();

        // 已完成 step 集合
        Set<String> completed = ConcurrentHashMap.newKeySet();

        while (completed.size() < plan.getSteps().size()) {

            // 获取可以执行的步骤（依赖关系已满足的步骤）
            List<Step> readySteps = getReadySteps(plan, completed);

            // 死锁检测（如果没有可执行的步骤）
            if (readySteps.isEmpty()) {
                throw new RuntimeException("执行失败：可能存在循环依赖");
            }

            // 按优先级排序步骤
            List<Step> sortedSteps = sortStepsByPriority(readySteps);

            //并行执行
            executeStepsWithParallel(sortedSteps, context, completed);

        }

           return context;
    }

    private void executeStepsWithParallel(List<Step> steps ,
      ExecutionContext context, Set<String> completed) {

        // 按优先级分组
        Map<Integer, List<Step>> priorityGroups = steps.stream()
                .collect(Collectors.groupingBy(Step::getPriority));

        // 按优先级从小到大执行（低优先级先执行）
        priorityGroups.keySet().stream().sorted().forEach(priority -> {

            List<Step> samePrioritySteps = priorityGroups.get(priority);

            if (samePrioritySteps.size() == 1) {
                // 单个步骤，直接执行
                Step step = samePrioritySteps.get(0);
                SkillResult result = agentExecutor.execute(step, context);
                if (!result.isSuccess()) {
                    throw new RuntimeException("执行失败: " + result.getMessage());
                }
                completed.add(step.getId());
            } else {
                // 多个步骤，并行执行！！
                //CompletableFuture可以理解成"一个正在执行的任务的凭证"，凭它可以：等待任务完成，获取任务返回的结果
                List<CompletableFuture<StepExecution>> futures = samePrioritySteps.stream()
                        //从parallelExecutor线程池里拿一个空闲的线程，在那个线程里执行 { ... } 里面的代码，
                        // 立即返回一个 CompletableFuture 对象（不会等代码执行完）
                        .map(step -> CompletableFuture.supplyAsync(() -> {
                            SkillResult result = agentExecutor.execute(step, context);
                            return new StepExecution(step, result);
                        }, parallelExecutor))
                        //把每个step对应的CompletableFuture都收集到futures列表里
                        .collect(Collectors.toList());

                // 主线程等待所有并行任务完成
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

                // 检查结果并标记完成
                for (CompletableFuture<StepExecution> future : futures) {
                    StepExecution se = future.join();
                    if (!se.result.isSuccess()) {
                        throw new RuntimeException("并行执行失败: " + se.result.getMessage());
                    }
                    completed.add(se.step.getId());
                }
            }
        });
    }

    // 内部类
    private static class StepExecution {
        final Step step;
        final SkillResult result;

        StepExecution(Step step, SkillResult result) {
            this.step = step;
            this.result = result;
        }
    }

    /**
     * 获取可以执行的步骤（依赖关系已满足的步骤）
     */
    private List<Step> getReadySteps(Plan plan, Set<String> completed) {

        List<Step> readySteps = new ArrayList<>();

        for (Step step : plan.getSteps()) {
            // 步骤如果还没有执行并且它的依赖步骤已经完成
            if (!completed.contains(step.getId()) && isReady(step, completed)) {
                readySteps.add(step);
            }
        }

        return readySteps;
    }

    /**
     * 判断步骤是否可以执行（依赖关系）
     */
    private boolean isReady(Step step, Set<String> completed) {
        if (step.getDependsOn() == null || step.getDependsOn().isEmpty()) {
            return true; // 如果没有依赖项，直接可以执行
        }

        // 判断所有依赖项是否都已完成
        return completed.containsAll(step.getDependsOn());
    }

    /**
     * 按优先级对步骤进行排序
     */
    private List<Step> sortStepsByPriority(List<Step> steps) {
        return steps.stream()
                .sorted(Comparator.comparingInt(Step::getPriority))  // 根据优先级排序
                .collect(Collectors.toList());
    }

}