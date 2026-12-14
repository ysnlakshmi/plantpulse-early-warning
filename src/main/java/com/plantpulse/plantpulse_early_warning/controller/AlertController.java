package com.plantpulse.plantpulse_early_warning.controller;

import com.plantpulse.plantpulse_early_warning.model.AlertEvent;
import com.plantpulse.plantpulse_early_warning.service.GeminiReasoningService;
import com.plantpulse.plantpulse_early_warning.service.ImpactService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final ImpactService impactService;
    private final GeminiReasoningService geminiService;

    public AlertController(ImpactService impactService, GeminiReasoningService geminiService) {
        this.impactService = impactService;
        this.geminiService = geminiService;
    }

    @GetMapping
    public List<AlertEvent> getAlerts(@RequestParam(defaultValue = "MANAGER") String role) {
        return impactService.getAlertsForRole(role);
    }

    @PostMapping("/{id}/analyze")
    public Map<String, String> analyzeRootCause(@PathVariable String id, @RequestParam(defaultValue = "MANAGER") String role) {
        AlertEvent target = impactService.getAlertsForRole(role).stream()
                .filter(a -> a.getId().equalsIgnoreCase(id))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Alert not found: " + id));

        String analysis = geminiService.generateRootCauseAnalysis(target);
        return Map.of("id", id, "analysis", analysis);
    }

    @PostMapping("/{id}/escalate")
    public AlertEvent escalate(@PathVariable String id) {
        return impactService.escalateAlert(id);
    }

    @PostMapping("/{id}/simulate")
    public AlertEvent simulate(
            @PathVariable String id,
            @RequestParam(defaultValue = "15") double rpmReductionPct,
            @RequestParam(defaultValue = "true") boolean addBackupStaff,
            @RequestParam(defaultValue = "true") boolean replenishStock) {
        return impactService.simulateMitigation(id, rpmReductionPct, addBackupStaff, replenishStock);
    }
}
