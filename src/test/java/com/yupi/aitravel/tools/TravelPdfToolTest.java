package com.yupi.aitravel.tools;

import com.yupi.aitravel.model.PdfExportResult;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TravelPdfToolTest {

    @Test
    void shouldGenerateReadableChineseTravelPdf() {
        TravelPdfTool tool = new TravelPdfTool();
        PdfExportResult result = tool.export("成都旅行规划", "行程总览\n第一天：宽窄巷子与川菜\n\n待核验事项：车票、天气、景点营业时间。");
        assertTrue(Files.isRegularFile(Path.of("output", "pdf", result.fileName())));
    }
}
