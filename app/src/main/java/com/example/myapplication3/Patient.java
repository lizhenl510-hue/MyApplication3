package com.example.myapplication3;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import java.util.Date;
import java.util.List;

@Entity(tableName = "patients")
public class Patient {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private String name;
    private String phone;
    private String gender;
    private Integer age;
    private String idCard;
    private String address;
    private String mainDisease;
    private String remarks;
    private Double feeAmount;
    private Long createdAt;

    private String drugAllergy;
    private String drugAllergyOthers;
    private String systemicAllergy;
    private String systemicAllergyOthers;
    private String emergencyContact;
    private String emergencyContactPhone;

    // 新增牙位信息字段
    private String toothPositions; // 存储牙位信息，如"16,26,36"
    private String toothTreatments; // 存储对应的治疗信息，如"补牙,拔牙,根管治疗"

    // 新增X光图片字段
    private String xrayImageBase64; // 存储X光图片的Base64编码

    @TypeConverters(MedicalRecordConverter.class)
    private List<MedicalRecord> medicalRecords;

    public Patient(String name, String phone) {
        this.name = name;
        this.phone = phone;
        this.gender = "";
        this.age = null;
        this.idCard = "";
        this.address = "";
        this.mainDisease = "";
        this.remarks = "";
        this.feeAmount = null;
        this.createdAt = System.currentTimeMillis();

        this.drugAllergy = "none";
        this.drugAllergyOthers = "";
        this.systemicAllergy = "none";
        this.systemicAllergyOthers = "";
        this.emergencyContact = "";
        this.emergencyContactPhone = "";

        // 初始化牙位信息
        this.toothPositions = "";
        this.toothTreatments = "";
        this.xrayImageBase64 = ""; // 初始化X光图片
    }

    // Getter 和 Setter 方法
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public String getIdCard() { return idCard; }
    public void setIdCard(String idCard) { this.idCard = idCard; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getMainDisease() { return mainDisease; }
    public void setMainDisease(String mainDisease) { this.mainDisease = mainDisease; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public Double getFeeAmount() { return feeAmount; }
    public void setFeeAmount(Double feeAmount) { this.feeAmount = feeAmount; }
    public Long getCreatedAt() { return createdAt; }
    public void setCreatedAt(Long createdAt) { this.createdAt = createdAt; }
    public String getDrugAllergy() { return drugAllergy != null ? drugAllergy : "none"; }
    public void setDrugAllergy(String drugAllergy) { this.drugAllergy = drugAllergy; }
    public String getDrugAllergyOthers() { return drugAllergyOthers != null ? drugAllergyOthers : ""; }
    public void setDrugAllergyOthers(String drugAllergyOthers) { this.drugAllergyOthers = drugAllergyOthers; }
    public String getSystemicAllergy() { return systemicAllergy != null ? systemicAllergy : "none"; }
    public void setSystemicAllergy(String systemicAllergy) { this.systemicAllergy = systemicAllergy; }
    public String getSystemicAllergyOthers() { return systemicAllergyOthers != null ? systemicAllergyOthers : ""; }
    public void setSystemicAllergyOthers(String systemicAllergyOthers) { this.systemicAllergyOthers = systemicAllergyOthers; }
    public String getEmergencyContact() { return emergencyContact != null ? emergencyContact : ""; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }
    public String getEmergencyContactPhone() { return emergencyContactPhone != null ? emergencyContactPhone : ""; }
    public void setEmergencyContactPhone(String emergencyContactPhone) { this.emergencyContactPhone = emergencyContactPhone; }
    public List<MedicalRecord> getMedicalRecords() { return medicalRecords; }
    public void setMedicalRecords(List<MedicalRecord> medicalRecords) { this.medicalRecords = medicalRecords; }

    // 新增牙位信息的getter和setter
    public String getToothPositions() {
        return toothPositions != null ? toothPositions : "";
    }

    public void setToothPositions(String toothPositions) {
        this.toothPositions = toothPositions;
    }

    public String getToothTreatments() {
        return toothTreatments != null ? toothTreatments : "";
    }

    public void setToothTreatments(String toothTreatments) {
        this.toothTreatments = toothTreatments;
    }

    // 新增X光图片的getter和setter
    public String getXrayImageBase64() {
        return xrayImageBase64 != null ? xrayImageBase64 : "";
    }

    public void setXrayImageBase64(String xrayImageBase64) {
        this.xrayImageBase64 = xrayImageBase64;
    }

    public boolean hasXrayImage() {
        return xrayImageBase64 != null && !xrayImageBase64.isEmpty();
    }

    // 显示方法
    public String getAgeDisplay() { return age != null ? age + "岁" : "未知"; }
    public String getGenderDisplay() {
        if (gender == null || gender.isEmpty()) return "未选择";
        switch (gender) {
            case "male": return "男";
            case "female": return "女";
            default: return gender;
        }
    }
    public String getFeeAmountDisplay() { return feeAmount != null ? "¥" + String.format("%.2f", feeAmount) : "未收费"; }
    public String getDrugAllergyDisplay() {
        switch (getDrugAllergy()) {
            case "none": return "无";
            case "penicillin": return "青霉素过敏";
            case "anesthetic": return "麻醉药过敏";
            case "other": return getDrugAllergyOthers().isEmpty() ? "其他过敏" : getDrugAllergyOthers();
            default: return "未知";
        }
    }
    public String getSystemicAllergyDisplay() {
        switch (getSystemicAllergy()) {
            case "none": return "无";
            case "hypertension": return "高血压";
            case "diabetes": return "糖尿病";
            case "heart_disease": return "心脏病";
            case "hepatitis": return "肝炎";
            case "other": return getSystemicAllergyOthers().isEmpty() ? "其他疾病" : getSystemicAllergyOthers();
            default: return "未知";
        }
    }
    public boolean hasDrugAllergy() { return !"none".equals(getDrugAllergy()); }
    public boolean hasSystemicAllergy() { return !"none".equals(getSystemicAllergy()); }
    public String getEmergencyContactDisplay() {
        if (getEmergencyContact().isEmpty() && getEmergencyContactPhone().isEmpty()) return "未填写";
        if (getEmergencyContact().isEmpty()) return getEmergencyContactPhone();
        if (getEmergencyContactPhone().isEmpty()) return getEmergencyContact();
        return getEmergencyContact() + " (" + getEmergencyContactPhone() + ")";
    }

    // 新增牙位信息显示方法
    public String getToothInfoDisplay() {
        if ((toothPositions == null || toothPositions.isEmpty()) &&
                (toothTreatments == null || toothTreatments.isEmpty())) {
            return "无牙位记录";
        }

        StringBuilder display = new StringBuilder();
        String[] positions = toothPositions.split(",");
        String[] treatments = toothTreatments.split(",");

        for (int i = 0; i < positions.length; i++) {
            if (!positions[i].trim().isEmpty()) {
                if (display.length() > 0) {
                    display.append("; ");
                }
                display.append(positions[i].trim());
                if (i < treatments.length && !treatments[i].trim().isEmpty()) {
                    display.append("(").append(treatments[i].trim()).append(")");
                }
            }
        }

        return display.toString();
    }

    public boolean hasToothInfo() {
        return (toothPositions != null && !toothPositions.isEmpty()) ||
                (toothTreatments != null && !toothTreatments.isEmpty());
    }

    @Override
    public String toString() {
        return "Patient{" + "id=" + id + ", name='" + name + '\'' + ", phone='" + phone + '\'' +
                ", gender='" + gender + '\'' + ", age=" + age + ", medicalRecords=" +
                (medicalRecords != null ? medicalRecords.size() : 0) + " records" +
                ", toothPositions='" + toothPositions + '\'' + ", toothTreatments='" + toothTreatments + '\'' +
                ", hasXrayImage=" + hasXrayImage() + "}";
    }
}