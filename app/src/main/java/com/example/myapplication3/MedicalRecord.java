package com.example.myapplication3;

import java.util.Date;

public class MedicalRecord {
    private Date visitDate;
    private String condition;
    private String treatment;
    // 在 MedicalRecord.java 中添加
    private Double fee;

    public Double getFee() {
        return fee;
    }

    public void setFee(Double fee) {
        this.fee = fee;
    }
    public MedicalRecord(Date visitDate, String condition, String treatment) {
        this.visitDate = visitDate;
        this.condition = condition;
        this.treatment = treatment;
    }

    public Date getVisitDate() { return visitDate; }
    public void setVisitDate(Date visitDate) { this.visitDate = visitDate; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public String getTreatment() { return treatment; }
    public void setTreatment(String treatment) { this.treatment = treatment; }

    @Override
    public String toString() {
        return "MedicalRecord{" + "visitDate=" + visitDate + ", condition='" + condition + '\'' +
                ", treatment='" + treatment + '\'' + '}';
    }
}