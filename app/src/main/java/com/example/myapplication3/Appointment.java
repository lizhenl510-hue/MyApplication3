package com.example.myapplication3;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import java.util.Date;

@Entity(tableName = "appointments")
@TypeConverters({Converters.class})
public class Appointment {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private Long patientId; // 关联的患者ID
    private String patientName; // 患者姓名（冗余存储，方便显示）
    private String patientPhone; // 患者电话

    private Date appointmentDate; // 预约日期时间
    private String status; // 状态：pending, confirmed, cancelled, completed
    private String treatmentType; // 治疗类型
    private String notes; // 备注
    private Date createdAt; // 创建时间
    private Date updatedAt; // 更新时间

    public Appointment() {
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.status = "pending";
    }

    // Getter 和 Setter 方法
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getPatientPhone() { return patientPhone; }
    public void setPatientPhone(String patientPhone) { this.patientPhone = patientPhone; }

    public Date getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(Date appointmentDate) { this.appointmentDate = appointmentDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getTreatmentType() { return treatmentType; }
    public void setTreatmentType(String treatmentType) { this.treatmentType = treatmentType; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    // 状态显示方法
    public String getStatusDisplay() {
        switch (status) {
            case "pending": return "待确认";
            case "confirmed": return "已确认";
            case "cancelled": return "已取消";
            case "completed": return "已完成";
            default: return "未知";
        }
    }

    // 状态颜色
    public int getStatusColor() {
        switch (status) {
            case "pending": return 0xFFFFA000; // 橙色
            case "confirmed": return 0xFF4CAF50; // 绿色
            case "cancelled": return 0xFFF44336; // 红色
            case "completed": return 0xFF2196F3; // 蓝色
            default: return 0xFF9E9E9E; // 灰色
        }
    }
}