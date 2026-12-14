package com.plantpulse.plantpulse_early_warning.service;

import com.plantpulse.plantpulse_early_warning.model.AlertEvent;
import com.plantpulse.plantpulse_early_warning.model.ShapDriver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class GeminiReasoningService {

    @Value("${gemini.api.key:}")
    private String apiKey;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    // Lightweight In-Memory SOP Knowledge Base (RAG Retriever)
    private static final Map<String, String> SOP_KNOWLEDGE_BASE = Map.of(
        "CNC-Mill", "[SOP-CNC-04] If spindle vibration > 2.2 mm/s or temp > 88°C, reduce spindle RPM by 15%, verify coolant pressure, and inspect front bearing race.",
        "Conveyor-Drive", "[SOP-CNV-02] When material buffer < 20% or belt motor temp > 82°C, divert reserve pallet from Line-A staging and check drive belt tension.",
        "Thermal-Curing", "[SOP-THM-07] Dual-station junior coverage requires capping oven ramp rate at 85% and enabling automated thermal interlock.",
        "Stamping-Press", "[SOP-STP-03] Surface tolerance drift > 3.5% indicates die alignment wear; schedule 10-minute shim calibration between batches.",
        "Packaging-Unit", "[SOP-PKG-05] On T-05 sensor packet drop + high vibration, switch to manual optical pyrometer check and load backup wrapper film roll."
    );

    private String retrieveRelevantSop(String machineId) {
        return SOP_KNOWLEDGE_BASE.entrySet().stream()
                .filter(entry -> machineId != null && machineId.startsWith(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("[SOP-GEN-01] Execute standard LOTO diagnostic inspection and verify telemetry sensor calibration.");
    }

    public String generateRootCauseAnalysis(AlertEvent event) {
        String retrievedSop = retrieveRelevantSop(event.getMachineId());
        String shapSummary = (event.getShapDrivers() == null || event.getShapDrivers().isEmpty()) ? "Telemetry drift" :
                event.getShapDrivers().stream()
                        .map(d -> d.getFeature() + " = " + d.getRawValue() + " (SHAP +" + d.getShapImpact() + ")")
                        .collect(Collectors.joining(", "));

        String prompt = String.format(
                "You are a Manufacturing Reliability AI Copilot using RAG over plant SOPs. Respond in 3 crisp bullet points (1: Root Cause Synthesis, 2: SLA & Financial Impact, 3: SOP-Grounded Action Plan). " +
                "Machine: %s (%s) | Failure Prob: %.1f%% | Order: %s ($%.0f/hr downtime) | " +
                "SHAP Drivers: %s | Shift Note: %s | Retrieved Plant Manual: %s. " +
                "Cite the SOP code explicitly. Keep under 95 words.",
                event.getMachineId(), event.getLineId(), event.getFailureProbability() * 100,
                event.getCustomerOrder(), event.getHourlyDowntimeCost(), shapSummary, event.getMaintenanceNote(), retrievedSop
        ).replace("\"", "'");

        if (apiKey != null && !apiKey.isBlank() && !apiKey.equals("YOUR_GEMINI_API_KEY")) {
            try {
                String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey;
                String jsonBody = "{\"contents\":[{\"parts\":[{\"text\":\"" + prompt + "\"}]}]}";

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                Matcher m = Pattern.compile("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(response.body());
                if (m.find()) {
                    return m.group(1).replace("\\n", "\n").replace("\\\"", "\"");
                }
            } catch (Exception e) {
                System.err.println("⚠️ Gemini API fallback triggered: " + e.getMessage());
            }
        }

        // SOP-Grounded Fallback (Zero-hallucination deterministic synthesis)
        ShapDriver top = (event.getShapDrivers() != null && !event.getShapDrivers().isEmpty())
                ? event.getShapDrivers().get(0) : null;
        String driverText = (top != null) ? top.getFeature() + " (" + top.getRawValue() + ")" : "Sensor Anomaly";

        return "• **Root Cause Synthesis:** Driven by " + driverText + ", matching shift log: \"" + event.getMaintenanceNote() + "\"\n" +
               "• **SLA & Financial Impact:** Threatens " + event.getCustomerOrder() + " with $" + String.format("%.0f", event.getFinancialRiskExposure()) + "/hr downtime exposure.\n" +
               "• **SOP Action Plan:** " + retrievedSop;
    }
}
