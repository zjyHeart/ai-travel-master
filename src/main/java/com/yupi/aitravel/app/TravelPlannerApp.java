package com.yupi.aitravel.app;

import com.yupi.aitravel.model.TravelPlan;
import com.yupi.aitravel.model.TravelRequest;
import com.yupi.aitravel.model.PdfExportResult;
import com.yupi.aitravel.tools.TravelPdfTool;
import com.yupi.aitravel.rag.TravelKnowledgeTool;
import com.yupi.aitravel.memory.PersistentFileChatMemory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.ai.chat.client.ChatClient.ChatClientRequestSpec;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.nio.file.Path;

@Component
public class TravelPlannerApp {

    private static final String SYSTEM_PROMPT = """
            你是 AI 旅游规划大师。识别日期、人数、预算、偏好和节奏；缺失信息写入 assumptions。
            不得虚构实时票价、天气、营业时间或余票。按地理邻近安排，避免无效往返，预算必须可解释。
            输出简体中文、务实且可执行的建议；实时信息应提示用户使用地图、天气、交通和酒店工具核验。
            景点选择遵循质量优先：用户未提出相反偏好时，优先推荐国家 AAAAA 级旅游景区；
            只有在距离、开放时间、预算、用户兴趣或行程节奏不适合时，才选择非 5A 景点，并说明替代原因。
            每个推荐景点应标注“5A 景区”或“特色备选”，不要臆造景区等级；等级与开放信息需要出行前核验。
            """;
    private final ChatClient chatClient;
    private final ToolCallback[] travelTools;
    private final TravelPdfTool travelPdfTool;
    private final TravelKnowledgeTool travelKnowledgeTool;
    private final ToolCallbackProvider mcpToolCallbackProvider;

    public TravelPlannerApp(@Qualifier("openAiChatModel") ChatModel deepSeekChatModel, TravelPdfTool travelPdfTool,
                            TravelKnowledgeTool travelKnowledgeTool,
                            ObjectProvider<ToolCallbackProvider> mcpToolCallbackProvider) {
        ChatMemory memory = new PersistentFileChatMemory(Path.of("data", "chat-memory"));
        chatClient = ChatClient.builder(deepSeekChatModel).defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build()).build();
        this.travelPdfTool = travelPdfTool;
        this.travelKnowledgeTool = travelKnowledgeTool;
        this.travelTools = ToolCallbacks.from(travelPdfTool, travelKnowledgeTool);
        this.mcpToolCallbackProvider = mcpToolCallbackProvider.getIfAvailable();
    }

    public String chat(String message, String conversationId) {
        return createTravelRequest(message, conversationId).call().content();
    }

    public Flux<String> chatStream(String message, String conversationId) {
        return createTravelRequest(message, conversationId).stream().content();
    }

    public TravelPlan generatePlan(TravelRequest request, String conversationId) {
        return chatClient.prompt()
                .user(u -> u.text("根据以下旅行需求生成完整方案，并严格返回 TravelPlan 结构：{request}")
                        .param("request", travelKnowledgeTool.augment(request.toString())))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call().entity(TravelPlan.class);
    }

    public PdfExportResult exportConversationPdf(String conversationId) {
        String summary = chatClient.prompt()
                .system("基于当前会话记忆，输出一份可直接放入 PDF 的完整旅行总结。包含行程总览、逐日安排、预算、预订清单和待核验事项。只输出正文，不使用 Markdown 符号。")
                .user("请总结本次旅行规划并导出 PDF。")
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call().content();
        return travelPdfTool.export("旅行规划总结", summary);
    }

    public FileSystemResource findPdf(String fileName) {
        return travelPdfTool.find(fileName);
    }

    private ChatClientRequestSpec createTravelRequest(String message, String conversationId) {
        ChatClientRequestSpec request = chatClient.prompt().user(travelKnowledgeTool.augment(message))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .toolCallbacks(travelTools);
        return mcpToolCallbackProvider == null ? request : request.toolCallbacks(mcpToolCallbackProvider);
    }
}
