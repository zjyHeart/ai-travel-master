# AI 旅游规划大师

本项目以 `yu-ai-agent` 为参考，改造为基于 Java、Spring Boot、Spring AI 和 DeepSeek 的旅游规划应用。

## 已实现

- DeepSeek OpenAI 兼容 API 接入：`spring.ai.openai.base-url=https://api.deepseek.com`
- 多轮旅游顾问聊天和内存会话记忆
- SSE 流式聊天
- `TravelRequest` 到结构化 `TravelPlan` 的生成接口
- 明确的防幻觉提示：实时票价、营业时间、天气和余票必须由后续工具核验

## 启动

需要 JDK 17 和 Maven Wrapper。设置环境变量后启动：

```powershell
$env:DEEPSEEK_API_KEY = "sk-your-key"
.\mvnw.cmd spring-boot:run
```

服务默认地址为 `http://localhost:8123/api`。

## 接口

`POST /api/travel/plans?conversationId=demo`：生成结构化行程。

```json
{
  "departureCity": "上海",
  "destinationCity": "成都",
  "departureDate": "2026-10-02",
  "returnDate": "2026-10-05",
  "travelers": 2,
  "budget": 7000,
  "preferences": "美食、人文",
  "pace": "轻松"
}
```

`GET /api/travel/chat?message=帮我把第三天安排轻松一点&conversationId=demo`：多轮调整。

`GET /api/travel/chat/stream?...`：SSE 流式聊天。

## 后续模块

下一阶段将在这个独立模块中实现高德地图/天气工具、pgvector 旅游知识库、MCP 旅游工具服务、行程持久化和 PDF 导出。参考工程保持在同级 `yu-ai-agent-reference`，不混入运行时扫描范围。

## Docker 部署

安装 Docker Desktop 后，将 `.env.deploy.example` 复制为 `.env.deploy`，填入 `DEEPSEEK_API_KEY`，然后在项目根目录执行：

```powershell
docker compose --env-file .env.deploy up --build -d
```

前端访问 `http://localhost:8080`，Swagger 访问 `http://localhost:8124/api/swagger-ui.html`。前端 Nginx 会将 `/api`（包括 SSE 流）代理到后端，无需浏览器跨域配置。

## RAG 与 MCP

旅行主服务内置本地旅游知识库，默认将检索结果注入对话；知识文档位于 `src/main/resources/travel-knowledge/`。当前使用轻量级词法检索，适合演示和小规模资料；生产环境可替换为 pgvector。

独立 MCP 服务位于 `travel-mcp-server/`，运行后可向主服务提供景点参考、官方票务查询指引和出发前清单。先启动 MCP 服务，再以 `local,mcp` profile 启动主服务：

```powershell
cd travel-mcp-server
..\mvnw.cmd spring-boot:run

cd ..
..\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local,mcp"
```
