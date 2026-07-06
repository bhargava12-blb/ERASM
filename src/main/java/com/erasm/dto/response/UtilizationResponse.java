package com.erasm.dto.response;

public class UtilizationResponse {

    private Long employeeId;
    private String employeeName;
    private double billablePercentage;
    private double benchPercentage;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public double getBillablePercentage() {
        return billablePercentage;
    }

    public void setBillablePercentage(double billablePercentage) {
        this.billablePercentage = billablePercentage;
    }

    public double getBenchPercentage() {
        return benchPercentage;
    }

    public void setBenchPercentage(double benchPercentage) {
        this.benchPercentage = benchPercentage;
    }
}
