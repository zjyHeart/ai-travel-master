package com.yupi.travelmcp.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.Map;

/** 不依赖个人账户的旅游参考工具，适合作为 MCP 服务示例。 */
@Service
public class TravelReferenceTool {

    private static final Map<String, String> FIVE_A_REFERENCES = Map.of(
            "成都", "成都及周边可优先评估都江堰—青城山国家 AAAAA 级景区；请结合通勤、预约和开放状态安排。",
            "杭州", "杭州可优先评估西湖风景名胜区等高品质目的地；景区等级与开放信息请通过官方渠道核验。",
            "北京", "北京可优先评估故宫博物院、八达岭长城等代表性目的地；预约规则与客流需实时核验。"
    );

    @Tool(description = "查询城市及周边的高品质景点参考，优先给出 5A 景区线索；结果不是实时开放、票价或预约数据。")
    public String findAttractionReference(@ToolParam(description = "城市名称") String city) {
        return FIVE_A_REFERENCES.getOrDefault(city,
                "暂无该城市的内置景点资料。请使用地图或官方文旅渠道检索，并优先筛选国家 AAAAA 级旅游景区。");
    }

    @Tool(description = "获取合规的火车票查询与购票指引。不提供自动登录、代购、抢票或非公开 12306 接口调用。")
    public String getTrainTicketGuidance(@ToolParam(description = "出发地和目的地，例如 北京到上海") String route) {
        return "针对“" + route + "”，请在铁路 12306 官方网站或 App 查询实时车次和余票： https://www.12306.cn 。"
                + "本工具仅提供官方跳转指引，实时票价、余票和购票操作必须由用户在官方渠道完成。";
    }

    @Tool(description = "返回出行前应核验的安全与预约事项。")
    public String getPreDepartureChecklist() {
        return "出发前请核验：交通班次和退改规则、天气预警、景点开放及预约、酒店入住条件、证件与保险。";
    }
}
