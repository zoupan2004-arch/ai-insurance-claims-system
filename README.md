# AI 智能理赔系统

这是一个可在 IDEA 中直接导入运行的 Java 微服务示例项目，包含：

- `service-registry`：Eureka 注册中心
- `api-gateway`：Spring Cloud Gateway 网关
- `user-service`：用户与登录、Redis token 缓存
- `claim-service`：理赔申请、审核、进度、统计，MySQL 持久化
- `ai-chat-service`：AI 客服对话、千问大模型、RAG 检索增强、MongoDB 聊天记录
- `frontend-service`：简单前端页面，演示理赔和 AI 客服联动

## 技术栈

- Java 8+
- Spring Boot 2.7.18
- Spring Cloud 2021.0.8
- Spring Data JPA + MySQL
- Spring Data MongoDB
- Spring Data Redis
- Qwen / DashScope API
- 本地内存向量检索
- Spring Cloud Netflix Eureka
- Spring Cloud Gateway
- OpenFeign

## 业务模块

- 用户注册/登录
- 理赔申请创建
- 理赔列表与详情查询
- 理赔状态流转
- AI 风险评估建议
- 千问大模型问答
- 向量检索增强回答（RAG）
- MongoDB 聊天记录归档
- Redis 登录 token 与热点数据缓存
- 前端工作台、理赔提交、智能客服界面

## 运行步骤

1. 启动基础中间件：

```bash
docker-compose up -d
```

2. 启动前为 `ai-chat-service` 配置千问 API Key：

```powershell
$env:DASHSCOPE_API_KEY="请替换成你自己的Key"
```

3. 依次在 IDEA 运行以下启动类：

- `com.insurance.registry.ServiceRegistryApplication`
- `com.insurance.gateway.ApiGatewayApplication`
- `com.insurance.user.UserServiceApplication`
- `com.insurance.claim.ClaimServiceApplication`
- `com.insurance.aichat.AiChatServiceApplication`
- `com.insurance.frontend.FrontendServiceApplication`

4. 打开前端：

- 推荐通过网关访问：[http://localhost:8080](http://localhost:8080)
- 也可以直接访问前端服务：[http://localhost:8085](http://localhost:8085)

## 中间件端口

- MySQL：`localhost:3306`
- Redis：`localhost:6379`
- MongoDB：`localhost:27017`

## 数据说明

- MySQL：
  - `insurance_user`：用户表
  - `insurance_claim`：理赔单、进度、审核备注
- MongoDB：
  - `insurance_chat`：客服会话与消息记录
- Redis：
  - 登录 token
  - 会话上下文
  - 缓存统计

## 知识库与 RAG

- 专业知识文档位于 `ai-chat-service/src/main/resources/knowledge/`
- 服务启动时会自动切片、调用千问向量模型生成 embedding，并构建本地内存向量索引
- 如未配置 `DASHSCOPE_API_KEY`，系统仍可启动，但不会完成向量化索引
- 可调用 `POST /api/chat/knowledge/reindex` 手动重建知识库
- 当前无需安装或启动 Qdrant

## 防重复提交

- 项目新增了可插拔模块 `common-repeat-guard`
- 实现方式：`Redis + 注解 + AOP`
- 已接入接口：
  - 用户注册
  - 用户登录
  - 理赔申请提交
  - 理赔状态更新
  - AI 聊天消息发送
  - 知识库重建
- 使用方式：

```java
@PreventRepeatSubmit(key = "claim:create", expireSeconds = 5, message = "理赔申请已在处理中，请勿重复提交")
```

- 只要目标服务已接入 Redis，并引入 `common-repeat-guard` 依赖，就可以在任意方法上复用该注解

## IDEA 建议

1. 将 Project SDK 设置为 JDK 8 或 JDK 17
2. Maven 也指向同一 JDK，而不是 JRE
3. 打开 Maven 面板执行 `Reload All Maven Projects`
4. 等依赖下载完成后再按顺序启动各服务
