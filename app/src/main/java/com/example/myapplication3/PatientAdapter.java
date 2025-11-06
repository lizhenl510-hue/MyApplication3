package com.example.myapplication3;

import android.graphics.Color;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    private List<Patient> patients;
    private OnItemClickListener listener;
    private OnItemLongClickListener longClickListener;
    private String currentQuery = "";

    // 新增中文日期格式化器
    private SimpleDateFormat chineseDateFormat = new SimpleDateFormat("yyyy年MM月dd日 E HH:mm:ss", Locale.CHINA);

    public interface OnItemClickListener {
        void onItemClick(Patient patient);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Patient patient);
    }

    public PatientAdapter(List<Patient> patients, OnItemClickListener listener, OnItemLongClickListener longClickListener) {
        this.patients = patients;
        this.listener = listener;
        this.longClickListener = longClickListener;
    }

    public void updatePatients(List<Patient> patients) {
        this.patients = patients;
        notifyDataSetChanged();
    }

    public void setSearchQuery(String query) {
        this.currentQuery = query != null ? query : "";
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient patient = patients.get(position);
        holder.bind(patient, listener, longClickListener, currentQuery);
    }

    @Override
    public int getItemCount() {
        return patients.size();
    }

    class PatientViewHolder extends RecyclerView.ViewHolder {
        private TextView textPatientName;
        private TextView textPatientInfo;
        private TextView textLastVisit;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            textPatientName = itemView.findViewById(R.id.textPatientName);
            textPatientInfo = itemView.findViewById(R.id.textPatientInfo);
            textLastVisit = itemView.findViewById(R.id.textLastVisit);
        }

        public void bind(final Patient patient, final OnItemClickListener listener,
                         final OnItemLongClickListener longClickListener, String searchQuery) {
            // 处理患者姓名的高亮显示
            if (searchQuery != null && !searchQuery.isEmpty()) {
                textPatientName.setText(highlightText(patient.getName(), searchQuery));
            } else {
                textPatientName.setText(patient.getName());
            }

            // 构建患者信息字符串
            StringBuilder patientInfoBuilder = new StringBuilder();

            // 性别和电话信息
            String genderPhoneInfo = patient.getGenderDisplay() + " | " + patient.getPhone();
            if (patient.getAge() != null) {
                genderPhoneInfo = patient.getAge() + "岁 | " + genderPhoneInfo;
            }

            // 处理信息的高亮显示
            if (searchQuery != null && !searchQuery.isEmpty()) {
                patientInfoBuilder.append(highlightText(genderPhoneInfo, searchQuery));
            } else {
                patientInfoBuilder.append(genderPhoneInfo);
            }

            // 紧急联系人信息
            if (!patient.getEmergencyContact().isEmpty() || !patient.getEmergencyContactPhone().isEmpty()) {
                String emergencyInfo = " | 紧急:" + patient.getEmergencyContactDisplay();
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    patientInfoBuilder.append(highlightText(emergencyInfo, searchQuery));
                } else {
                    patientInfoBuilder.append(emergencyInfo);
                }
            }

            // 过敏史信息
            if (patient.hasDrugAllergy()) {
                String allergyInfo = " | 药物过敏:" + patient.getDrugAllergyDisplay();
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    patientInfoBuilder.append(highlightText(allergyInfo, searchQuery));
                } else {
                    patientInfoBuilder.append(allergyInfo);
                }
            }

            if (patient.hasSystemicAllergy()) {
                String systemicInfo = " | 系统性疾病:" + patient.getSystemicAllergyDisplay();
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    patientInfoBuilder.append(highlightText(systemicInfo, searchQuery));
                } else {
                    patientInfoBuilder.append(systemicInfo);
                }
            }

            // 牙位信息
            if (patient.hasToothInfo()) {
                String toothInfo = " | 牙位:" + patient.getToothInfoDisplay();
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    patientInfoBuilder.append(highlightText(toothInfo, searchQuery));
                } else {
                    patientInfoBuilder.append(toothInfo);
                }
            }

            // 治疗方案
            if (patient.getMainDisease() != null && !patient.getMainDisease().isEmpty()) {
                String diseaseInfo = " | " + patient.getMainDisease();
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    patientInfoBuilder.append(highlightText(diseaseInfo, searchQuery));
                } else {
                    patientInfoBuilder.append(diseaseInfo);
                }
            }

            // 收费信息
            if (patient.getFeeAmount() != null) {
                String feeInfo = " | ¥" + String.format("%.2f", patient.getFeeAmount());
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    patientInfoBuilder.append(highlightText(feeInfo, searchQuery));
                } else {
                    patientInfoBuilder.append(feeInfo);
                }
            }

            textPatientInfo.setText(patientInfoBuilder);

            // 最后就诊时间 - 使用中文格式
            if (patient.getMedicalRecords() != null && !patient.getMedicalRecords().isEmpty()) {
                Date lastVisitDate = patient.getMedicalRecords()
                        .get(patient.getMedicalRecords().size() - 1)
                        .getVisitDate();

                if (lastVisitDate != null) {
                    String formattedDate = formatChineseDate(lastVisitDate);
                    textLastVisit.setText("最后就诊: " + formattedDate);
                } else {
                    textLastVisit.setText("最后就诊: 时间未知");
                }
            } else {
                textLastVisit.setText("暂无就诊记录");
            }

            // 设置点击事件
            itemView.setOnClickListener(v -> listener.onItemClick(patient));

            // 设置长按事件 - 只有在有患者数据时才启用
            if (patient != null) {
                itemView.setOnLongClickListener(v -> {
                    if (longClickListener != null) {
                        longClickListener.onItemLongClick(patient);
                        return true; // 消费事件，防止触发点击事件
                    }
                    return false;
                });
            } else {
                itemView.setOnLongClickListener(null);
            }
        }

        // 新增：中文日期格式化方法
        private String formatChineseDate(Date date) {
            try {
                return chineseDateFormat.format(date);
            } catch (Exception e) {
                // 如果格式化失败，使用备选方案
                try {
                    // 备选格式：年月日 时分秒
                    SimpleDateFormat backupFormat = new SimpleDateFormat("yyyy年MM月dd日 HH:mm:ss", Locale.CHINA);
                    return backupFormat.format(date);
                } catch (Exception ex) {
                    return "日期格式错误";
                }
            }
        }

        // 高亮显示文本方法
        private SpannableStringBuilder highlightText(String text, String query) {
            SpannableStringBuilder spannable = new SpannableStringBuilder(text);

            if (query == null || query.isEmpty() || text == null || text.isEmpty()) {
                return spannable;
            }

            String lowerText = text.toLowerCase();
            String lowerQuery = query.toLowerCase();

            int startIndex = 0;
            while (startIndex < text.length()) {
                int foundIndex = lowerText.indexOf(lowerQuery, startIndex);
                if (foundIndex == -1) {
                    break;
                }

                int endIndex = foundIndex + query.length();

                // 设置高亮背景色和文字颜色
                BackgroundColorSpan backgroundColorSpan = new BackgroundColorSpan(Color.YELLOW);
                ForegroundColorSpan foregroundColorSpan = new ForegroundColorSpan(Color.BLACK);

                spannable.setSpan(backgroundColorSpan, foundIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                spannable.setSpan(foregroundColorSpan, foundIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

                startIndex = endIndex;
            }

            return spannable;
        }
    }
}