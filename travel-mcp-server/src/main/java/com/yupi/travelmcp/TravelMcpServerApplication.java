package com.yupi.travelmcp;

import com.yupi.travelmcp.tools.TravelReferenceTool;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TravelMcpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TravelMcpServerApplication.class, args);
    }

    @Bean
    ToolCallbackProvider travelTools(TravelReferenceTool travelReferenceTool) {
        return MethodToolCallbackProvider.builder().toolObjects(travelReferenceTool).build();
    }
}
