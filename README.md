# 途灵 · AI 旅游规划大师

基于 Spring Boot 3、Spring AI 与 DeepSeek API 构建的 AI 旅游规划应用。用户可以通过多轮对话生成旅行方案、流式调整每日行程，并导出完整的 PDF 旅行计划。

![途灵 AI 旅游规划界面](docs/screenshots/travel-planner.png)

## 功能亮点

- **流式旅行对话**：通过 SSE 持续输出 DeepSeek 回复，支持在既有行程上继续追问和调整。
- **旅行需求表单**：收集出发地、目的地、日期、人数、预算、偏好与旅行节奏，生成初版方案。
- **5A 景区优先策略**：在符合行程、预算和兴趣的前提下优先推荐国家 AAAAA 级旅游景区，并明确提示实时信息核验。
- **Agent Harness 可观测流程**：展示约束解析、规划策略、模型生成与安全校验等执行阶段。
- **本地旅行知识检索（RAG）**：基于旅行知识文档检索相关内容，并作为上下文增强模型回答。
- **工具调用与 PDF 导出**：模型可调用旅行知识与 PDF 工具；可将当前多轮对话整理为 PDF 并直接下载。
- **MCP 扩展服务**：提供独立的旅行参考 MCP Server，可扩展景点、票务指引和出行清单等工具。
- **容器化部署**：提供 Docker Compose、后端 Dockerfile、前端 Nginx 反向代理与 SSE 配置。

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3、Spring AI 1.0 |
| 大模型 | DeepSeek OpenAI 兼容 API |
| 前端 | Vue 3、Vite、Markdown-it、DOMPurify |
| 流式传输 | Server-Sent Events（SSE） |
| 文档导出 | iText PDF |
| 扩展协议 | Model Context Protocol（MCP） |
| 部署 | Docker、Docker Compose、Nginx |

## 项目结构

```text
ai-travel-master/
├─ ai-travel-web/                 # Vue 3 前端
├─ travel-mcp-server/             # 可选旅行 MCP 服务
├─ src/main/java/com/yupi/aitravel/
│  ├─ app/                        # 对话与旅行规划编排
│  ├─ controller/                 # REST / SSE / PDF 接口
│  ├─ harness/                    # Agent 执行轨迹
│  ├─ rag/                        # 本地旅行知识检索
│  └─ tools/                      # PDF 与知识库工具
├─ src/main/resources/travel-knowledge/
├─ docker-compose.yml
└─ README.md
```

## 快速启动

### 1. 准备环境

- JDK 17+
- Node.js 18+（建议）
- DeepSeek API Key

### 2. 配置本地密钥

复制 `.env.example` 的内容到根目录 `.env.deploy`，或创建不会提交 Git 的 `src/main/resources/application-local.yml`：

```yaml
spring:
  ai:
    openai:
      api-key: sk-替换为你的-DeepSeek-Key
```

也可在 PowerShell 中临时设置：

```powershell
$env:DEEPSEEK_API_KEY = "sk-替换为你的-DeepSeek-Key"
```

> `.env.deploy`、`application-local.yml`、会话数据和生成的 PDF 已被 `.gitignore` 排除，请勿提交真实密钥。

### 3. 启动后端

```powershell
$env:JAVA_HOME = "D:\program files\Java"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

后端默认地址：`http://localhost:8124/api`

Swagger 地址：`http://localhost:8124/api/swagger-ui.html`

### 4. 启动前端

```powershell
cd ai-travel-web
npm install
npm run dev
```

打开：`http://localhost:5173`

## 接口概览

| 接口 | 说明 |
| --- | --- |
| `GET /api/travel/chat/stream` | 普通多轮对话的 SSE 流式输出 |
| `GET /api/travel/harness/stream` | 携带 Agent 执行阶段的初版行程流 |
| `POST /api/travel/plans` | 生成结构化旅行计划 |
| `POST /api/travel/conversations/{conversationId}/pdf` | 汇总当前会话并生成 PDF |
| `GET /api/travel/pdfs/{fileName}` | 下载已生成的 PDF |

## 可选：启动旅行 MCP 服务

```powershell
cd travel-mcp-server
..\mvnw.cmd spring-boot:run
```

然后以 `local,mcp` Profile 启动主服务：

```powershell
cd ..
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local,mcp"
```

## Docker 部署

在根目录创建 `.env.deploy` 并填入密钥后执行：

```bash
docker compose --env-file .env.deploy up --build
```

部署完成后访问：

- 前端：`http://localhost:8080`
- 后端：`http://localhost:8124/api`

## 后续规划

- 对接云端 RAG（阿里云百炼、Dify 等）并保留本地知识库降级能力。
- 接入地图、天气、交通与酒店等实时信息工具。
- 增加用户账户、历史行程管理与旅行计划分享。

## 致谢

本项目的 Agent 工程实践参考了 [liyupi/yu-ai-agent](https://github.com/liyupi/yu-ai-agent)，并在此基础上改造为独立的 AI 旅游规划应用。
