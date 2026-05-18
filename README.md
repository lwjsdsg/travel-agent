# 企业差旅智能助手系统

一个面向企业差旅场景的智能 Agent 系统，支持用户登录、意图识别、任务编排、知识库检索、用户记忆、行程生成和自然语言总结。  
项目采用自研 Agent 编排架构，结合 Milvus 向量检索、Redis 记忆、JWT 登录认证以及 LLM 容错治理，面向差旅政策查询、报销规则解释和个性化出行规划等场景提供智能化支持。

## 项目亮点

- **双 Agent 编排**：将“计划生成”和“步骤执行”拆分为两个阶段，支持复杂任务拆解与多技能协同。
- **技能懒加载**：启动时仅扫描技能元数据，不一次性实例化全部 Skill，按需加载执行，减少无效 Bean 初始化，提升启动效率。
- **共享上下文机制**：通过 `ExecutionContext` 在技能之间传递中间结果，实现多步骤任务的连续流转。
- **RAG 知识库**：基于 Milvus 构建企业差旅知识库，支持差旅政策、报销标准、FAQ 等内容的语义检索和来源追溯。
- **用户记忆体系**：结合 Redis 和 MySQL 保存用户短期会话与长期偏好，让系统具备上下文连续性与个性化能力。
- **JWT 登录认证**：后端通过 JWT 识别用户身份，`userId` 自动写入上下文，不需要前端在每次请求中重复传递。
- **LLM 稳定性治理**：对大模型调用增加熔断、指数退避重试、健康检测和超时控制，提升系统可用性和容错能力。
- **文件驱动知识库**：知识内容从外部目录加载，不写死在代码中，便于后续维护和扩展。

## 技术栈

- **后端框架**：Spring Boot、Spring Web、Spring Security
- **认证鉴权**：JWT
- **数据库**：MySQL、Redis
- **向量检索**：Milvus
- **消息队列**：RabbitMQ
- **ORM**：MyBatis-Plus
- **并发与容错**：Redisson、熔断器、指数退避重试、健康检测
- **大模型调用**：OpenAI API
- **工具库**：Lombok、Jackson、Maven

## 系统架构

### 主流程图

```mermaid
flowchart TD
    A[用户请求 /auth/login] --> B[用户名密码校验]
    B --> C[签发 JWT Token]
    C --> D[前端携带 Authorization 头]
    D --> E[JwtAuthenticationFilter 解析 Token]
    E --> F[ChatController 获取 userId]
    F --> G[ChatApplicationService]

    G --> H[IntentionAgent 生成计划]
    H --> I[SkillRegistry 读取技能元数据]
    I --> J[OrchestratorAgent 调度步骤]
    J --> K[AgentExecutor 按需懒加载 Skill]
    K --> L[ExecutionContext 共享上下文]

    K --> M[RagKnowledgeSkill]
    M --> N[Milvus 向量检索]
    N --> O[知识来源追溯]

    L --> P[ItineraryPlanningSkill]
    L --> Q[AgentFinalizer]
    Q --> R[自然语言总结返回用户]
