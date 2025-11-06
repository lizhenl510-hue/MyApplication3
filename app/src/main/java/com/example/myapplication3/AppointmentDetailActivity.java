package com.example.myapplication3;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppointmentDetailActivity extends AppCompatActivity {

    private TextInputEditText editPatientName, editPatientPhone, editTreatmentType, editNotes;
    private Button btnSelectPatient, btnSelectDate, btnSelectTime, btnSave, btnDelete;

    private AppointmentDao appointmentDao;
    private PatientDao patientDao;
    private long appointmentId = -1;
    private Appointment existingAppointment;
    private Patient selectedPatient;

    private Calendar appointmentCalendar;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointment_detail);

        appointmentDao = AppDatabase.getInstance(this).appointmentDao();
        patientDao = AppDatabase.getInstance(this).patientDao();
        appointmentCalendar = Calendar.getInstance();

        initViews();

        appointmentId = getIntent().getLongExtra("appointment_id", -1);
        if (appointmentId != -1) {
            loadAppointmentData();
        } else {
            // 新建预约，设置默认时间为当前时间+1小时
            appointmentCalendar.add(Calendar.HOUR_OF_DAY, 1);
            updateDateTimeDisplay();
        }

        setupClickListeners();
    }

    private void initViews() {
        editPatientName = findViewById(R.id.editPatientName);
        editPatientPhone = findViewById(R.id.editPatientPhone);
        editTreatmentType = findViewById(R.id.editTreatmentType);
        editNotes = findViewById(R.id.editNotes);

        btnSelectPatient = findViewById(R.id.btnSelectPatient);
        btnSelectDate = findViewById(R.id.btnSelectDate);
        btnSelectTime = findViewById(R.id.btnSelectTime);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);

        // 新建预约时隐藏删除按钮
        if (appointmentId == -1) {
            btnDelete.setVisibility(android.view.View.GONE);
        }

        // 允许直接编辑患者姓名和电话
        editPatientName.setFocusable(true);
        editPatientName.setFocusableInTouchMode(true);
        editPatientPhone.setFocusable(true);
        editPatientPhone.setFocusableInTouchMode(true);
    }

    private void setupClickListeners() {
        btnSelectPatient.setOnClickListener(v -> showPatientSelectionDialog());
        btnSelectDate.setOnClickListener(v -> showDatePicker());
        btnSelectTime.setOnClickListener(v -> showTimePicker());
        btnSave.setOnClickListener(v -> saveAppointment());
        btnDelete.setOnClickListener(v -> deleteAppointment());

        // 返回按钮
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // 患者姓名区域也可点击选择患者（可选功能）
        editPatientName.setOnClickListener(v -> {
            // 可选：保持可编辑状态，不强制选择
            // showPatientSelectionDialog();
        });
    }

    private void showPatientSelectionDialog() {
        executor.execute(() -> {
            try {
                List<Patient> patients = patientDao.getAllPatients();

                // 添加"新建患者"选项
                String[] patientOptions = new String[patients.size() + 1];
                for (int i = 0; i < patients.size(); i++) {
                    patientOptions[i] = patients.get(i).getName() + " - " + patients.get(i).getPhone();
                }
                patientOptions[patients.size()] = "➕ 新建患者";

                runOnUiThread(() -> {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("选择患者")
                            .setItems(patientOptions, (dialog, which) -> {
                                if (which == patients.size()) {
                                    // 选择"新建患者"
                                    clearPatientSelection();
                                    Toast.makeText(this, "请直接输入患者信息", Toast.LENGTH_SHORT).show();
                                } else {
                                    // 选择现有患者
                                    selectedPatient = patients.get(which);
                                    editPatientName.setText(selectedPatient.getName());
                                    editPatientPhone.setText(selectedPatient.getPhone());
                                    Toast.makeText(this, "已选择患者: " + selectedPatient.getName(), Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                });
            } catch (Exception e) {
                Log.e("AppointmentDetail", "加载患者列表失败", e);
                runOnUiThread(() ->
                        Toast.makeText(this, "加载患者列表失败", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void clearPatientSelection() {
        selectedPatient = null;
        editPatientName.setText("");
        editPatientPhone.setText("");
        editPatientName.requestFocus();
    }

    private void showDatePicker() {
        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    appointmentCalendar.set(Calendar.YEAR, year);
                    appointmentCalendar.set(Calendar.MONTH, month);
                    appointmentCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateTimeDisplay();
                },
                appointmentCalendar.get(Calendar.YEAR),
                appointmentCalendar.get(Calendar.MONTH),
                appointmentCalendar.get(Calendar.DAY_OF_MONTH)
        );
        // 设置最小日期为今天
        datePicker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePicker.show();
    }

    private void showTimePicker() {
        TimePickerDialog timePicker = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    appointmentCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    appointmentCalendar.set(Calendar.MINUTE, minute);
                    updateDateTimeDisplay();
                },
                appointmentCalendar.get(Calendar.HOUR_OF_DAY),
                appointmentCalendar.get(Calendar.MINUTE),
                true
        );
        timePicker.show();
    }

    private void updateDateTimeDisplay() {
        String date = dateFormat.format(appointmentCalendar.getTime());
        String time = timeFormat.format(appointmentCalendar.getTime());
        btnSelectDate.setText("日期: " + date);
        btnSelectTime.setText("时间: " + time);
    }

    private void saveAppointment() {
        String patientName = editPatientName.getText().toString().trim();
        String patientPhone = editPatientPhone.getText().toString().trim();
        String treatmentType = editTreatmentType.getText().toString().trim();
        String notes = editNotes.getText().toString().trim();

        if (TextUtils.isEmpty(patientName)) {
            Toast.makeText(this, "请输入患者姓名", Toast.LENGTH_SHORT).show();
            editPatientName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(patientPhone)) {
            Toast.makeText(this, "请输入患者电话", Toast.LENGTH_SHORT).show();
            editPatientPhone.requestFocus();
            return;
        }

        // 验证手机号格式
        String digitsOnly = patientPhone.replaceAll("[^\\d]", "");
        if (!isValidPhone(digitsOnly)) {
            Toast.makeText(this, "请输入正确的11位手机号", Toast.LENGTH_SHORT).show();
            editPatientPhone.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(treatmentType)) {
            Toast.makeText(this, "请输入治疗类型", Toast.LENGTH_SHORT).show();
            editTreatmentType.requestFocus();
            return;
        }

        if (appointmentCalendar.getTime().before(new Date())) {
            Toast.makeText(this, "预约时间不能早于当前时间", Toast.LENGTH_SHORT).show();
            return;
        }

        // 检查是否需要创建新患者
        final boolean shouldCreatePatient = (selectedPatient == null);

        Appointment appointment;
        if (existingAppointment != null) {
            appointment = existingAppointment;
        } else {
            appointment = new Appointment();
        }

        appointment.setPatientName(patientName);
        appointment.setPatientPhone(patientPhone);
        appointment.setAppointmentDate(appointmentCalendar.getTime());
        appointment.setTreatmentType(treatmentType);
        appointment.setNotes(notes);
        appointment.setUpdatedAt(new Date());

        executor.execute(() -> {
            try {
                // 如果需要创建新患者
                if (shouldCreatePatient) {
                    // 检查是否已存在相同电话的患者
                    List<Patient> existingPatients = patientDao.searchPatients(digitsOnly);
                    if (existingPatients != null && !existingPatients.isEmpty()) {
                        // 使用已存在的患者
                        selectedPatient = existingPatients.get(0);
                    } else {
                        // 创建新患者
                        Patient newPatient = new Patient(patientName, digitsOnly);
                        patientDao.insert(newPatient);
                        selectedPatient = newPatient;
                        Log.d("AppointmentDetail", "创建新患者: " + patientName);
                    }
                }

                // 关联患者ID
                if (selectedPatient != null) {
                    appointment.setPatientId((long) selectedPatient.getId());
                }

                if (existingAppointment != null) {
                    appointmentDao.update(appointment);
                } else {
                    appointmentDao.insert(appointment);
                }

                runOnUiThread(() -> {
                    String message = "预约保存成功";
                    if (shouldCreatePatient) {
                        message += "，并已创建患者档案";
                    }
                    Toast.makeText(AppointmentDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                    finish();
                });
            } catch (Exception e) {
                Log.e("AppointmentDetail", "保存预约失败", e);
                runOnUiThread(() ->
                        Toast.makeText(AppointmentDetailActivity.this, "保存失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private boolean isValidPhone(String phone) {
        if (TextUtils.isEmpty(phone)) return false;
        return phone.matches("^1[3-9][0-9]{9}$");
    }

    private void deleteAppointment() {
        if (existingAppointment == null) return;

        new android.app.AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("确定要删除这个预约吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    executor.execute(() -> {
                        try {
                            appointmentDao.delete(existingAppointment);
                            runOnUiThread(() -> {
                                Toast.makeText(AppointmentDetailActivity.this,
                                        "预约已删除", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        } catch (Exception e) {
                            Log.e("AppointmentDetail", "删除预约失败", e);
                            runOnUiThread(() ->
                                    Toast.makeText(AppointmentDetailActivity.this, "删除失败", Toast.LENGTH_SHORT).show());
                        }
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void loadAppointmentData() {
        executor.execute(() -> {
            try {
                existingAppointment = appointmentDao.getAppointmentById(appointmentId);
                if (existingAppointment != null) {
                    if (existingAppointment.getPatientId() != null) {
                        selectedPatient = patientDao.getPatientById(existingAppointment.getPatientId().intValue());
                    }

                    runOnUiThread(() -> populateAppointmentData());
                }
            } catch (Exception e) {
                Log.e("AppointmentDetail", "加载预约数据失败", e);
            }
        });
    }

    private void populateAppointmentData() {
        if (existingAppointment == null) return;

        editPatientName.setText(existingAppointment.getPatientName());
        editPatientPhone.setText(existingAppointment.getPatientPhone());
        editTreatmentType.setText(existingAppointment.getTreatmentType());
        editNotes.setText(existingAppointment.getNotes());

        appointmentCalendar.setTime(existingAppointment.getAppointmentDate());
        updateDateTimeDisplay();

        btnDelete.setVisibility(android.view.View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}