package com.yupi.aitravel.harness;

import com.yupi.aitravel.app.TravelPlannerApp;
import com.yupi.aitravel.model.HarnessEvent;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 可观测的旅行规划 Harness：将模型调用放进受控、可追踪的规划链路。
 * 后续地图、天气、票务等工具会在此处作为独立阶段接入，而不是让模型直接访问外部系统。
 */
@Component
public class TravelPlanningHarness {

    private final TravelPlannerApp travelPlannerApp;

    public TravelPlanningHarness(TravelPlannerApp travelPlannerApp) {
        this.travelPlannerApp = travelPlannerApp;
    }

    public Flux<HarnessEvent> run(String request, String conversationId) {
        return Flux.concat(
                Flux.just(HarnessEvent.of("stage", "初始化", "创建本次旅行规划任务与会话上下文")),
                Flux.just(HarnessEvent.of("stage", "约束解析", "提取出发地、目的地、日期、预算、人数和偏好")),
                Flux.just(HarnessEvent.of("stage", "规划策略", "按地理邻近性、旅行节奏和预算约束组织候选路线")),
                Flux.just(HarnessEvent.of("stage", "模型生成", "调用 DeepSeek 生成可继续调整的初版行程")),
                travelPlannerApp.chatStream(request, conversationId)
                        .map(chunk -> HarnessEvent.of("token", "模型生成", chunk)),
                Flux.just(HarnessEvent.of("stage", "安全校验", "标记需要在出行前核验的票价、天气和营业状态")),
                Flux.just(HarnessEvent.of("complete", "已完成", "规划任务完成，可继续通过对话局部调整行程"))
        );
    }
}
