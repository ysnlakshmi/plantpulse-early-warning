package com.plantpulse.plantpulse_early_warning.model;

import java.util.List;

public class AlertEvent {
    private String id;
    private String lineId;
    private String machineId;
    private double failureProbability;
    private Double temperatureC;
    private Double vibrationMms;
    private double rpm;
    private double qualityDefectPct;
    private double materialStockPct;
    private int operatorShortage;
    private int orderPriorityWeight;
    private double hourlyDowntimeCost;
    private String customerOrder;
    private String maintenanceNote;
    private List<ShapDriver> shapDrivers;
    private String status;

    // Layer 2 Computed Business Impact Fields
    private double financialRiskExposure;
    private double priorityScore;
    private String severityLevel;
    private String roleInsight;
    private String recommendedAction;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLineId() { return lineId; }
    public void setLineId(String lineId) { this.lineId = lineId; }

    public String getMachineId() { return machineId; }
    public void setMachineId(String machineId) { this.machineId = machineId; }

    public double getFailureProbability() { return failureProbability; }
    public void setFailureProbability(double failureProbability) { this.failureProbability = failureProbability; }

    public Double getTemperatureC() { return temperatureC; }
    public void setTemperatureC(Double temperatureC) { this.temperatureC = temperatureC; }

    public Double getVibrationMms() { return vibrationMms; }
    public void setVibrationMms(Double vibrationMms) { this.vibrationMms = vibrationMms; }

    public double getRpm() { return rpm; }
    public void setRpm(double rpm) { this.rpm = rpm; }

    public double getQualityDefectPct() { return qualityDefectPct; }
    public void setQualityDefectPct(double qualityDefectPct) { this.qualityDefectPct = qualityDefectPct; }

    public double getMaterialStockPct() { return materialStockPct; }
    public void setMaterialStockPct(double materialStockPct) { this.materialStockPct = materialStockPct; }

    public int getOperatorShortage() { return operatorShortage; }
    public void setOperatorShortage(int operatorShortage) { this.operatorShortage = operatorShortage; }

    public int getOrderPriorityWeight() { return orderPriorityWeight; }
    public void setOrderPriorityWeight(int orderPriorityWeight) { this.orderPriorityWeight = orderPriorityWeight; }

    public double getHourlyDowntimeCost() { return hourlyDowntimeCost; }
    public void setHourlyDowntimeCost(double hourlyDowntimeCost) { this.hourlyDowntimeCost = hourlyDowntimeCost; }

    public String getCustomerOrder() { return customerOrder; }
    public void setCustomerOrder(String customerOrder) { this.customerOrder = customerOrder; }

    public String getMaintenanceNote() { return maintenanceNote; }
    public void setMaintenanceNote(String maintenanceNote) { this.maintenanceNote = maintenanceNote; }

    public List<ShapDriver> getShapDrivers() { return shapDrivers; }
    public void setShapDrivers(List<ShapDriver> shapDrivers) { this.shapDrivers = shapDrivers; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getFinancialRiskExposure() { return financialRiskExposure; }
    public void setFinancialRiskExposure(double financialRiskExposure) { this.financialRiskExposure = financialRiskExposure; }

    public double getPriorityScore() { return priorityScore; }
    public void setPriorityScore(double priorityScore) { this.priorityScore = priorityScore; }

    public String getSeverityLevel() { return severityLevel; }
    public void setSeverityLevel(String severityLevel) { this.severityLevel = severityLevel; }

    public String getRoleInsight() { return roleInsight; }
    public void setRoleInsight(String roleInsight) { this.roleInsight = roleInsight; }

    public String getRecommendedAction() { return recommendedAction; }
    public void setRecommendedAction(String recommendedAction) { this.recommendedAction = recommendedAction; }
}
