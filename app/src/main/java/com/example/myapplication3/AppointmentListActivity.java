package com.example.myapplication3;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView; // 修改：使用 androidx 的 SearchView
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppointmentListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AppointmentAdapter adapter;
    private AppointmentDao appointmentDao;
    private SearchView searchView; // 修改：使用 androidx 的 SearchView
    private MaterialButton btnAddAppointment, btnFilterPending, btnFilterToday, btnFilterConfirmed, btnFilterAll;
    private TextView textPendingCount, textConfirmedCount, textTodayCount;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointment_list);

        appointmentDao = AppDatabase.getInstance(this).appointmentDao();
        initViews();
        loadAppointments();
        loadAppointmentStats();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerViewAppointments);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        searchView = findViewById(R.id.searchView);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchAppointments(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    loadAppointments();
                } else {
                    searchAppointments(newText);
                }
                return true;
            }
        });

        // 初始化按钮
        btnAddAppointment = findViewById(R.id.btnAddAppointment);
        btnFilterPending = findViewById(R.id.btnFilterPending);
        btnFilterToday = findViewById(R.id.btnFilterToday);
        btnFilterConfirmed = findViewById(R.id.btnFilterConfirmed);
        btnFilterAll = findViewById(R.id.btnFilterAll);

        // 初始化统计文本
        textPendingCount = findViewById(R.id.textPendingCount);
        textConfirmedCount = findViewById(R.id.textConfirmedCount);
        textTodayCount = findViewById(R.id.textTodayCount);

        // 设置按钮点击事件
        btnAddAppointment.setOnClickListener(v -> {
            Intent intent = new Intent(AppointmentListActivity.this, AppointmentDetailActivity.class);
            startActivity(intent);
        });

        btnFilterPending.setOnClickListener(v -> filterByStatus("pending"));
        btnFilterToday.setOnClickListener(v -> filterTodayAppointments());
        btnFilterConfirmed.setOnClickListener(v -> filterByStatus("confirmed"));
        btnFilterAll.setOnClickListener(v -> {
            loadAppointments();
            Toast.makeText(AppointmentListActivity.this, "显示全部预约", Toast.LENGTH_SHORT).show();
        });

        // 返回按钮
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void loadAppointments() {
        executor.execute(() -> {
            try {
                List<Appointment> appointments = appointmentDao.getAllAppointments();
                runOnUiThread(() -> {
                    if (appointments != null) {
                        adapter = new AppointmentAdapter(appointments, createItemClickListener());
                    } else {
                        adapter = new AppointmentAdapter(new ArrayList<>(), createItemClickListener());
                    }
                    recyclerView.setAdapter(adapter);
                });
            } catch (Exception e) {
                Log.e("AppointmentList", "加载预约数据失败", e);
                runOnUiThread(() -> {
                    adapter = new AppointmentAdapter(new ArrayList<>(), createItemClickListener());
                    recyclerView.setAdapter(adapter);
                });
            }
        });
    }

    private void loadAppointmentStats() {
        executor.execute(() -> {
            try {
                int pendingCount = appointmentDao.getAppointmentCountByStatus("pending");
                int confirmedCount = appointmentDao.getAppointmentCountByStatus("confirmed");

                // 计算今日预约数量 - 使用 Long 类型
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                long startDate = calendar.getTimeInMillis();

                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
                calendar.set(Calendar.MILLISECOND, 999);
                long endDate = calendar.getTimeInMillis();

                List<Appointment> todayAppointments = appointmentDao.getAppointmentsByDateRange(startDate, endDate);
                int todayCount = todayAppointments != null ? todayAppointments.size() : 0;

                runOnUiThread(() -> {
                    textPendingCount.setText(String.valueOf(pendingCount));
                    textConfirmedCount.setText(String.valueOf(confirmedCount));
                    textTodayCount.setText(String.valueOf(todayCount));
                });
            } catch (Exception e) {
                Log.e("AppointmentList", "加载统计信息失败", e);
                runOnUiThread(() -> {
                    textPendingCount.setText("0");
                    textConfirmedCount.setText("0");
                    textTodayCount.setText("0");
                });
            }
        });
    }

    private void searchAppointments(String query) {
        executor.execute(() -> {
            try {
                List<Appointment> appointments = appointmentDao.searchAppointments(query);
                runOnUiThread(() -> {
                    if (adapter != null && appointments != null) {
                        adapter.updateAppointments(appointments);
                    }
                });
            } catch (Exception e) {
                Log.e("AppointmentList", "搜索预约数据失败", e);
            }
        });
    }

    private void filterByStatus(String status) {
        executor.execute(() -> {
            try {
                List<Appointment> appointments = appointmentDao.getAppointmentsByStatus(status);
                runOnUiThread(() -> {
                    if (adapter != null && appointments != null) {
                        adapter.updateAppointments(appointments);
                    }
                    Toast.makeText(AppointmentListActivity.this,
                            "显示" + getStatusDisplayName(status) + "的预约", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                Log.e("AppointmentList", "按状态筛选失败", e);
            }
        });
    }

    private void filterTodayAppointments() {
        executor.execute(() -> {
            try {
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                long startDate = calendar.getTimeInMillis();

                calendar.set(Calendar.HOUR_OF_DAY, 23);
                calendar.set(Calendar.MINUTE, 59);
                calendar.set(Calendar.SECOND, 59);
                calendar.set(Calendar.MILLISECOND, 999);
                long endDate = calendar.getTimeInMillis();

                List<Appointment> appointments = appointmentDao.getAppointmentsByDateRange(startDate, endDate);
                int appointmentCount = appointments != null ? appointments.size() : 0;
                runOnUiThread(() -> {
                    if (adapter != null && appointments != null) {
                        adapter.updateAppointments(appointments);
                    }
                    Toast.makeText(AppointmentListActivity.this,
                            "显示今日预约 (" + appointmentCount + "个)", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                Log.e("AppointmentList", "筛选今日预约失败", e);
            }
        });
    }

    private String getStatusDisplayName(String status) {
        switch (status) {
            case "pending": return "待确认";
            case "confirmed": return "已确认";
            case "cancelled": return "已取消";
            case "completed": return "已完成";
            default: return "未知";
        }
    }

    private AppointmentAdapter.OnItemClickListener createItemClickListener() {
        return new AppointmentAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Appointment appointment) {
                // 点击项进入编辑页面
                Intent intent = new Intent(AppointmentListActivity.this, AppointmentDetailActivity.class);
                intent.putExtra("appointment_id", appointment.getId());
                startActivity(intent);
            }

            @Override
            public void onStatusClick(Appointment appointment) {
                showStatusChangeDialog(appointment);
            }

            @Override
            public void onEditClick(Appointment appointment) {
                // 编辑按钮点击
                Intent intent = new Intent(AppointmentListActivity.this, AppointmentDetailActivity.class);
                intent.putExtra("appointment_id", appointment.getId());
                startActivity(intent);
            }

            @Override
            public void onCallClick(Appointment appointment) {
                // 呼叫按钮点击
                if (appointment.getPatientPhone() != null && !appointment.getPatientPhone().isEmpty()) {
                    String phoneNumber = appointment.getPatientPhone().replaceAll("[^\\d]", "");
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:" + phoneNumber));
                    startActivity(intent);
                } else {
                    Toast.makeText(AppointmentListActivity.this, "患者电话号码为空", Toast.LENGTH_SHORT).show();
                }
            }
        };
    }

    private void showStatusChangeDialog(Appointment appointment) {
        String[] statusOptions = {"待确认", "已确认", "已取消", "已完成"};
        String[] statusValues = {"pending", "confirmed", "cancelled", "completed"};

        int currentIndex = -1;
        for (int i = 0; i < statusValues.length; i++) {
            if (statusValues[i].equals(appointment.getStatus())) {
                currentIndex = i;
                break;
            }
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle("修改预约状态")
                .setSingleChoiceItems(statusOptions, currentIndex, (dialog, which) -> {
                    String newStatus = statusValues[which];
                    updateAppointmentStatus(appointment, newStatus);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void updateAppointmentStatus(Appointment appointment, String newStatus) {
        executor.execute(() -> {
            try {
                appointment.setStatus(newStatus);
                appointment.setUpdatedAt(new java.util.Date());
                appointmentDao.update(appointment);
                runOnUiThread(() -> {
                    loadAppointments(); // 刷新列表
                    loadAppointmentStats(); // 刷新统计
                    Toast.makeText(AppointmentListActivity.this,
                            "状态已更新为: " + appointment.getStatusDisplay(), Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                Log.e("AppointmentList", "更新状态失败", e);
                runOnUiThread(() ->
                        Toast.makeText(AppointmentListActivity.this, "更新失败", Toast.LENGTH_SHORT).show());
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAppointments();
        loadAppointmentStats();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}