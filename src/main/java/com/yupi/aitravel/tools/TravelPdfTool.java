package com.yupi.aitravel.tools;

import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.yupi.aitravel.model.PdfExportResult;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 旅行 Agent 可调用的受限 PDF 导出工具。 */
@Component
public class TravelPdfTool {

    private static final Path PDF_DIRECTORY = Path.of("output", "pdf").toAbsolutePath().normalize();

    @Tool(description = "将已经整理好的旅游行程或对话总结导出为中文 PDF。仅在用户明确要求导出、下载或生成 PDF 时调用。")
    public String generateTravelPdf(
            @ToolParam(description = "简短的 PDF 标题，不要包含路径或扩展名") String title,
            @ToolParam(description = "完整的旅行规划正文，使用纯文本和换行") String content) {
        PdfExportResult result = export(title, content);
        return "PDF 已生成，可通过以下地址下载：" + result.downloadUrl();
    }

    public PdfExportResult export(String title, String content) {
        String safeTitle = sanitizeTitle(title);
        // 下载 URL 使用 ASCII 文件名，避免不同浏览器、代理和路径变量对中文编码的兼容问题。
        String fileName = "travel-plan-" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now()) + ".pdf";
        Path target = PDF_DIRECTORY.resolve(fileName).normalize();
        if (!target.startsWith(PDF_DIRECTORY)) {
            throw new IllegalArgumentException("非法 PDF 文件名");
        }
        try {
            Files.createDirectories(PDF_DIRECTORY);
            try (PdfWriter writer = new PdfWriter(target.toString());
                 PdfDocument pdf = new PdfDocument(writer);
                 Document document = new Document(pdf)) {
                PdfFont font = PdfFontFactory.createFont("STSongStd-Light", "UniGB-UCS2-H");
                document.setFont(font);
                document.add(new Paragraph(safeTitle).setFontSize(18));
                document.add(new Paragraph("生成时间：" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).setFontSize(9));
                document.add(new Paragraph("\n" + (content == null ? "" : content)).setFontSize(11));
            }
            return new PdfExportResult(fileName, "/travel/pdfs/" + fileName);
        } catch (IOException exception) {
            throw new IllegalStateException("PDF 生成失败：" + exception.getMessage(), exception);
        }
    }

    public FileSystemResource find(String fileName) {
        if (fileName == null || !fileName.matches("[a-zA-Z0-9_-]+-\\d{14}\\.pdf")) {
            throw new IllegalArgumentException("非法 PDF 文件名");
        }
        Path target = PDF_DIRECTORY.resolve(fileName).normalize();
        if (!target.startsWith(PDF_DIRECTORY) || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("PDF 不存在或已过期");
        }
        return new FileSystemResource(target);
    }

    private String sanitizeTitle(String title) {
        String normalized = title == null ? "travel-plan" : title.replaceAll("[^\\p{IsHan}a-zA-Z0-9_-]", "-");
        normalized = normalized.replaceAll("-+", "-").replaceAll("^-|-$", "");
        return normalized.isBlank() ? "travel-plan" : normalized.substring(0, Math.min(normalized.length(), 40));
    }
}
