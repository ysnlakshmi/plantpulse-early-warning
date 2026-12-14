package com.plantpulse.plantpulse_early_warning.model;

public class ShapDriver {
    private String feature;
    private Object rawValue;
    private double shapImpact;

    public String getFeature() { return feature; }
    public void setFeature(String feature) { this.feature = feature; }

    public Object getRawValue() { return rawValue; }
    public void setRawValue(Object rawValue) { this.rawValue = rawValue; }

    public double getShapImpact() { return shapImpact; }
    public void setShapImpact(double shapImpact) { this.shapImpact = shapImpact; }
}
