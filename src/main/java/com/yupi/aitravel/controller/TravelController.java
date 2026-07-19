package com.yupi.aitravel.controller;

import com.yupi.aitravel.app.TravelPlannerApp;
import com.yupi.aitravel.harness.TravelPlanningHarness;
import com.yupi.aitravel.model.HarnessEvent;
import com.yupi.aitravel.model.PdfExportResult;
import com.yupi.aitravel.model.TravelPlan;
import com.yupi.aitravel.model.TravelRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import java.util.UUID;

@RestController
@RequestMapping("/travel")
public class TravelController {
    private final TravelPlannerApp travelPlannerApp;
    private final TravelPlanningHarness travelPlanningHarness;

    public TravelController(TravelPlannerApp travelPlannerApp, TravelPlanningHarness travelPlanningHarness) {
        this.travelPlannerApp = travelPlannerApp;
        this.travelPlanningHarness = travelPlanningHarness;
    }

    @PostMapping("/plans")
    public TravelPlan generatePlan(@Valid @RequestBody TravelRequest request,
                                   @RequestParam(required = false) String conversationId) {
        return travelPlannerApp.generatePlan(request, conversationId(conversationId));
    }

    @GetMapping("/chat")
    public String chat(@RequestParam String message, @RequestParam(required = false) String conversationId) {
        return travelPlannerApp.chat(message, conversationId(conversationId));
    }

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestParam String message, @RequestParam(required = false) String conversationId) {
        return travelPlannerApp.chatStream(message, conversationId(conversationId));
    }

    @GetMapping(value = "/harness/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<HarnessEvent> runHarness(@RequestParam String message,
                                         @RequestParam(required = false) String conversationId) {
        return travelPlanningHarness.run(message, conversationId(conversationId));
    }

    @PostMapping("/conversations/{conversationId}/pdf")
    public PdfExportResult exportConversation(@PathVariable String conversationId) {
        return travelPlannerApp.exportConversationPdf(conversationId);
    }

    @GetMapping("/pdfs/{fileName:.+}")
    public ResponseEntity<Resource> downloadPdf(@PathVariable String fileName) {
        Resource resource = travelPlannerApp.findPdf(fileName);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=travel-plan.pdf")
                .body(resource);
    }

    private String conversationId(String value) { return value == null || value.isBlank() ? UUID.randomUUID().toString() : value; }
}
