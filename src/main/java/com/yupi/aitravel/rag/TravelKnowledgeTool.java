package com.yupi.aitravel.rag;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 本地旅游知识库检索工具。当前采用轻量级词法检索，后续可无缝替换为 pgvector 向量检索。
 */
@Component
public class TravelKnowledgeTool {

    private final List<KnowledgeDocument> documents;

    public TravelKnowledgeTool(ResourcePatternResolver resolver) throws IOException {
        this.documents = Arrays.stream(resolver.getResources("classpath*:travel-knowledge/*.md"))
                .map(this::read)
                .toList();
    }

    @Tool(description = "检索本地旅游知识库，获取 5A 景区、目的地玩法、出行安全和行程约束。仅返回知识库已有内容，不代表实时票价、天气或营业状态。")
    public String searchTravelKnowledge(@ToolParam(description = "目的地、景点或旅行问题") String query) {
        List<KnowledgeDocument> matches = retrieve(query);
        if (matches.isEmpty()) {
            return "知识库未找到直接资料。请说明该信息需要在出行前通过官方渠道或地图服务核验。";
        }
        return matches.stream()
                .map(document -> "【来源：" + document.name() + "】\n" + document.content())
                .reduce((left, right) -> left + "\n\n" + right)
                .orElse("");
    }

    public String augment(String query) {
        List<KnowledgeDocument> matches = retrieve(query);
        if (matches.isEmpty()) {
            return query;
        }
        String context = matches.stream()
                .map(document -> "[知识来源：" + document.name() + "]\n" + document.content())
                .reduce((left, right) -> left + "\n\n" + right)
                .orElse("");
        return query + "\n\n以下是本地旅游知识库检索到的参考资料。优先基于资料回答；无法确认的实时信息必须标记为待核验：\n" + context;
    }

    private List<KnowledgeDocument> retrieve(String query) {
        String normalized = query == null ? "" : query.toLowerCase(Locale.ROOT);
        return documents.stream()
                .map(document -> new ScoredDocument(document, score(document, normalized)))
                .filter(scored -> scored.score() > 0)
                .sorted(Comparator.comparingInt(ScoredDocument::score).reversed())
                .limit(3)
                .map(ScoredDocument::document)
                .toList();
    }

    private int score(KnowledgeDocument document, String query) {
        String searchable = (document.name() + "\n" + document.content()).toLowerCase(Locale.ROOT);
        int score = 0;
        for (String keyword : query.split("[\\s，。！？、；;,.]+")) {
            if (keyword.length() >= 2 && searchable.contains(keyword)) {
                score += keyword.length();
            }
        }
        return score;
    }

    private KnowledgeDocument read(Resource resource) {
        try {
            return new KnowledgeDocument(resource.getFilename(), resource.getContentAsString(StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new IllegalStateException("读取旅游知识库失败：" + resource.getFilename(), exception);
        }
    }

    private record KnowledgeDocument(String name, String content) {
    }

    private record ScoredDocument(KnowledgeDocument document, int score) {
    }
}
