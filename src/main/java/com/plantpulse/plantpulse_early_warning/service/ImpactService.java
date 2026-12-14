package com.plantpulse.plantpulse_early_warning.service;

import com.plantpulse.plantpulse_early_warning.model.AlertEvent;
import com.plantpulse.plantpulse_early_warning.model.ShapDriver;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ImpactService {

    private final List<AlertEvent> alerts = new ArrayList<>();

    @PostConstruct
    public void loadScoredEvents() {
        try {
            ClassPathResource resource = new ClassPathResource("scored_events.json");
            String json = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            alerts.clear();

            // Split cleanly at each top-level alert object starting with "id":
            String[] parts = json.split("(?=\\\"id\\\"\\s*:)");
            for (int i = 1; i < parts.length; i++) {
                AlertEvent event = parseAlertEvent(parts[i]);
                recalculateBusinessImpact(event);
                alerts.add(event);
            }
            sortAlertsByPriority();
            System.out.println("✅ Loaded " + alerts.size() + " XGBoost+SHAP scored events into Layer 2 Engine.");
        } catch (Exception e) {
            System.err.println("❌ Failed to load scored_events.json: " + e.getMessage());
        }
    }

    private AlertEvent parseAlertEvent(String block) {
        AlertEvent e = new AlertEvent();
        e.setId(extractString(block, "id"));
        e.setLineId(extractString(block, "lineId"));
        e.setMachineId(extractString(block, "machineId"));
        e.setFailureProbability(extractDouble(block, "failureProbability"));
        e.setTemperatureC(extractNullableDouble(block, "temperatureC"));
        e.setVibrationMms(extractNullableDouble(block, "vibrationMms"));
        e.setRpm(extractDouble(block, "rpm"));
        e.setQualityDefectPct(extractDouble(block, "qualityDefectPct"));
        e.setMaterialStockPct(extractDouble(block, "materialStockPct"));
        e.setOperatorShortage((int) extractDouble(block, "operatorShortage"));
        e.setOrderPriorityWeight((int) extractDouble(block, "orderPriorityWeight"));
        e.setHourlyDowntimeCost(extractDouble(block, "hourlyDowntimeCost"));
        e.setCustomerOrder(extractString(block, "customerOrder"));
        e.setMaintenanceNote(extractString(block, "maintenanceNote"));
        e.setStatus("OPEN");

        // Parse nested shapDrivers array
        List<ShapDriver> drivers = new ArrayList<>();
        Matcher arrayMatcher = Pattern.compile("\"shapDrivers\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(block);
        if (arrayMatcher.find()) {
            String driversBlock = arrayMatcher.group(1);
            Matcher itemMatcher = Pattern.compile("\\{(.*?)\\}", Pattern.DOTALL).matcher(driversBlock);
            while (itemMatcher.find()) {
                String dStr = itemMatcher.group(1);
                ShapDriver d = new ShapDriver();
                d.setFeature(extractString(dStr, "feature"));
                String rawVal = extractRaw(dStr, "rawValue");
                d.setRawValue(rawVal.replace("\"", ""));
                d.setShapImpact(extractDouble(dStr, "shapImpact"));
                drivers.add(d);
            }
        }
        e.setShapDrivers(drivers);
        return e;
    }

    private String extractString(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"(.*?)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private String extractRaw(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*([^,\\n\\r\\}]+)").matcher(json);
        return m.find() ? m.group(1).trim() : "0";
    }

    private double extractDouble(String json, String key) {
        String val = extractRaw(json, key);
        if (val.equals("null") || val.isEmpty()) return 0.0;
        return Double.parseDouble(val);
    }

    private Double extractNullableDouble(String json, String key) {
        String val = extractRaw(json, key);
        if (val.equals("null") || val.isEmpty()) return null;
        return Double.parseDouble(val);
    }

    public void recalculateBusinessImpact(AlertEvent event) {
        double exposure = Math.round(event.getFailureProbability() * event.getHourlyDowntimeCost() * 100.0) / 100.0;
        event.setFinancialRiskExposure(exposure);

        double priority = Math.round(exposure * event.getOrderPriorityWeight() * 100.0) / 100.0;
        event.setPriorityScore(priority);

        if (priority >= 12000 || event.getFailureProbability() >= 0.75) {
            event.setSeverityLevel("CRITICAL");
        } else if (priority >= 5000 || event.getFailureProbability() >= 0.45) {
            event.setSeverityLevel("HIGH");
        } else {
            event.setSeverityLevel("NOMINAL");
        }
    }

    private void sortAlertsByPriority() {
        alerts.sort(Comparator.comparingDouble(AlertEvent::getPriorityScore).reversed());
    }

    public List<AlertEvent> getAlertsForRole(String role) {
        String normalizedRole = (role == null) ? "MANAGER" : role.toUpperCase();
        return alerts.stream().map(a -> {
            applyRoleLens(a, normalizedRole);
            return a;
        }).collect(Collectors.toList());
    }

    private void applyRoleLens(AlertEvent a, String role) {
        switch (role) {
            case "SUPERVISOR":
                a.setRoleInsight("Line " + a.getLineId() + " | Stock Buffer: " + a.getMaterialStockPct() + "% | Staffing: " + (a.getOperatorShortage() == 1 ? "SHORT-STAFFED" : "FULL"));
                a.setRecommendedAction(a.getMaterialStockPct() < 20 ? "Divert backup pallet from Line-A & throttle RPM by 12%." : "Rebalance shift operator & monitor cycle speed.");
                break;
            case "MAINTENANCE":
                String topDriver = (a.getShapDrivers() != null && !a.getShapDrivers().isEmpty())
                        ? a.getShapDrivers().get(0).getFeature() + " (" + a.getShapDrivers().get(0).getRawValue() + ")"
                        : "Telemetry Drift";
                a.setRoleInsight("Primary SHAP Driver: " + topDriver + " | Note: " + a.getMaintenanceNote());
                a.setRecommendedAction("Inspect " + a.getMachineId() + " sensors & execute preventive SOP calibration.");
                break;
            case "MANAGER":
            default:
                a.setRoleInsight("SLA Order: " + a.getCustomerOrder() + " | Exposure: $" + String.format("%.0f", a.getFinancialRiskExposure()) + "/hr");
                a.setRecommendedAction(a.getSeverityLevel().equals("CRITICAL") ? "Authorize immediate preventive stop to protect VIP SLA." : "Keep on watchlist; no immediate SLA penalty risk.");
                break;
        }
    }

    public AlertEvent escalateAlert(String id) {
        for (AlertEvent a : alerts) {
            if (a.getId().equalsIgnoreCase(id)) {
                a.setStatus("ESCALATED_TO_PLANT_LEAD");
                return a;
            }
        }
        return null;
    }

    public AlertEvent simulateMitigation(String id, double rpmReductionPct, boolean addBackupStaff, boolean replenishStock) {
        for (AlertEvent a : alerts) {
            if (a.getId().equalsIgnoreCase(id)) {
                double newProb = a.getFailureProbability();
                if (rpmReductionPct > 0) {
                    a.setRpm(Math.round(a.getRpm() * (1.0 - rpmReductionPct / 100.0)));
                    newProb -= (rpmReductionPct / 100.0) * 0.65;
                }
                if (addBackupStaff && a.getOperatorShortage() == 1) {
                    a.setOperatorShortage(0);
                    newProb -= 0.18;
                }
                if (replenishStock && a.getMaterialStockPct() < 25) {
                    a.setMaterialStockPct(65.0);
                    newProb -= 0.25;
                }
                a.setFailureProbability(Math.max(0.05, Math.round(newProb * 1000.0) / 1000.0));
                recalculateBusinessImpact(a);
                sortAlertsByPriority();
                return a;
            }
        }
        return null;
    }
}
