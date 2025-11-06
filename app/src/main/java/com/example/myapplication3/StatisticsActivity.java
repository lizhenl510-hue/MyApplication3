package com.example.myapplication3;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.text.DecimalFormat;

public class StatisticsActivity extends AppCompatActivity {

    private TextView textTotalPatients, textMaleCount, textFemaleCount, textTodayVisits;
    private TextView textWithXray, textWithAllergy, textAvgAge, textSystemicDisease;
    private TextView textTotalRevenue, textAvgRevenue; // 新增收费金额统计

    private PatientDao patientDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private DecimalFormat decimalFormat = new DecimalFormat("#,##0.00"); // 金额格式化

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        patientDao = AppDatabase.getInstance(this).patientDao();
        initViews();
        loadStatistics();
    }

    private void initViews() {
        textTotalPatients = findViewById(R.id.textTotalPatients);
        textMaleCount = findViewById(R.id.textMaleCount);
        textFemaleCount = findViewById(R.id.textFemaleCount);
        textTodayVisits = findViewById(R.id.textTodayVisits);
        textWithXray = findViewById(R.id.textWithXray);
        textWithAllergy = findViewById(R.id.textWithAllergy);
        textAvgAge = findViewById(R.id.textAvgAge);
        textSystemicDisease = findViewById(R.id.textSystemicDisease);

        // 新增收费金额统计的TextView
        textTotalRevenue = findViewById(R.id.textTotalRevenue);
        textAvgRevenue = findViewById(R.id.textAvgRevenue);

        // 返回按钮
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void loadStatistics() {
        executor.execute(() -> {
            try {
                List<Patient> allPatients = patientDao.getAllPatients();

                runOnUiThread(() -> {
                    if (allPatients == null || allPatients.isEmpty()) {
                        showEmptyStatistics();
                        return;
                    }

                    calculateAndDisplayStatistics(allPatients);
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> showEmptyStatistics());
            }
        });
    }

    private void calculateAndDisplayStatistics(List<Patient> patients) {
        // 总患者数
        int totalPatients = patients.size();
        textTotalPatients.setText(String.valueOf(totalPatients));

        // 性别统计
        int maleCount = 0, femaleCount = 0, unknownGender = 0;
        // 系统性疾病统计
        int hypertensionCount = 0, diabetesCount = 0, heartDiseaseCount = 0;
        int hepatitisCount = 0, otherSystemicCount = 0, noSystemicCount = 0;
        // 收费金额统计
        double totalRevenue = 0.0;
        int revenueRecordCount = 0;

        for (Patient patient : patients) {
            // 性别统计
            String gender = patient.getGender();
            if ("male".equals(gender)) {
                maleCount++;
            } else if ("female".equals(gender)) {
                femaleCount++;
            } else {
                unknownGender++;
            }

            // 系统性疾病统计
            String systemicAllergy = patient.getSystemicAllergy();
            if (systemicAllergy != null) {
                switch (systemicAllergy) {
                    case "hypertension":
                        hypertensionCount++;
                        break;
                    case "diabetes":
                        diabetesCount++;
                        break;
                    case "heart_disease":
                        heartDiseaseCount++;
                        break;
                    case "hepatitis":
                        hepatitisCount++;
                        break;
                    case "other":
                        otherSystemicCount++;
                        break;
                    case "none":
                        noSystemicCount++;
                        break;
                }
            } else {
                noSystemicCount++;
            }

            // 收费金额统计 - 假设Patient类有getFee()方法返回收费金额
            // 如果您的Patient类中没有这个方法，请根据实际情况调整
            Double fee = getPatientFee(patient);
            if (fee != null && fee > 0) {
                totalRevenue += fee;
                revenueRecordCount++;
            }
        }

        textMaleCount.setText(maleCount + "人");
        textFemaleCount.setText(femaleCount + "人");

        // 今日就诊（简化：统计有就诊记录的患者）
        int todayVisits = 0;
        for (Patient patient : patients) {
            if (patient.getMedicalRecords() != null && !patient.getMedicalRecords().isEmpty()) {
                todayVisits++;
            }
        }
        textTodayVisits.setText(String.valueOf(todayVisits));

        // 有X光图片的患者
        int withXray = 0;
        for (Patient patient : patients) {
            if (patient.hasXrayImage()) {
                withXray++;
            }
        }
        textWithXray.setText(withXray + "人");

        // 有过敏史的患者（包括药物过敏和系统性疾病）
        int withAllergy = 0;
        for (Patient patient : patients) {
            if (patient.hasDrugAllergy() || patient.hasSystemicAllergy()) {
                withAllergy++;
            }
        }
        textWithAllergy.setText(withAllergy + "人");

        // 平均年龄
        int totalAge = 0;
        int ageCount = 0;
        for (Patient patient : patients) {
            if (patient.getAge() != null) {
                totalAge += patient.getAge();
                ageCount++;
            }
        }
        if (ageCount > 0) {
            int avgAge = totalAge / ageCount;
            textAvgAge.setText(avgAge + "岁");
        } else {
            textAvgAge.setText("无数据");
        }

        // 收费金额统计显示
        displayRevenueStatistics(totalRevenue, revenueRecordCount, todayVisits);

        // 系统性疾病统计显示
        textSystemicDisease.setText(getSystemicDiseaseSummary(hypertensionCount, diabetesCount,
                heartDiseaseCount, hepatitisCount, otherSystemicCount, noSystemicCount, totalPatients));
    }

    // 新增方法：获取患者收费金额
    private Double getPatientFee(Patient patient) {
        // 这里需要根据您的Patient类的实际结构来获取收费金额
        // 以下是几种可能的实现方式：

        // 方式1：如果Patient类有直接的fee字段
        return patient.getFeeAmount();
    }

    // 新增方法：显示收费金额统计
    private void displayRevenueStatistics(double totalRevenue, int revenueRecordCount, int todayVisits) {
        // 总收费金额
        if (totalRevenue > 0) {
            textTotalRevenue.setText("¥" + decimalFormat.format(totalRevenue));
        } else {
            textTotalRevenue.setText("¥0");
        }

        // 平均收费 - 这里有两种计算方式，您可以选择一种：

        // 方式1：按有收费记录的患者计算平均
        if (revenueRecordCount > 0) {
            double avgRevenue = totalRevenue / revenueRecordCount;
            textAvgRevenue.setText("¥" + decimalFormat.format(avgRevenue));
        }
        // 方式2：按今日就诊人数计算平均（如果今日就诊人数>0）
        else if (todayVisits > 0) {
            double avgRevenue = totalRevenue / todayVisits;
            textAvgRevenue.setText("¥" + decimalFormat.format(avgRevenue));
        }
        // 方式3：按总患者数计算平均
        else {
            textAvgRevenue.setText("¥0");
        }
    }

    // 新增方法：生成系统性疾病统计摘要
    private String getSystemicDiseaseSummary(int hypertension, int diabetes, int heartDisease,
                                             int hepatitis, int other, int noSystemic, int totalPatients) {
        if (totalPatients == 0) {
            return "无患者数据";
        }

        StringBuilder summary = new StringBuilder();

        if (hypertension > 0) {
            summary.append("高血压: ").append(hypertension).append("人\n");
        }
        if (diabetes > 0) {
            summary.append("糖尿病: ").append(diabetes).append("人\n");
        }
        if (heartDisease > 0) {
            summary.append("心脏病: ").append(heartDisease).append("人\n");
        }
        if (hepatitis > 0) {
            summary.append("肝炎: ").append(hepatitis).append("人\n");
        }
        if (other > 0) {
            summary.append("其他疾病: ").append(other).append("人\n");
        }
        if (noSystemic > 0) {
            summary.append("无系统性疾病: ").append(noSystemic).append("人");
        }

        if (summary.length() == 0) {
            return "无系统性疾病数据";
        }

        // 移除最后一个换行符
        if (summary.charAt(summary.length() - 1) == '\n') {
            summary.deleteCharAt(summary.length() - 1);
        }

        return summary.toString();
    }

    private void showEmptyStatistics() {
        textTotalPatients.setText("0");
        textMaleCount.setText("0人");
        textFemaleCount.setText("0人");
        textTodayVisits.setText("0");
        textWithXray.setText("0人");
        textWithAllergy.setText("0人");
        textAvgAge.setText("无数据");
        textTotalRevenue.setText("¥0"); // 新增
        textAvgRevenue.setText("¥0");   // 新增
        textSystemicDisease.setText("无患者数据");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}