// 在 MainActivity.java 中添加长按删除功能
package com.example.myapplication3;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.material.button.MaterialButton;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private PatientAdapter adapter;
    private PatientDao patientDao;
    private SearchView searchView;
    private Button btnExport, btnImport;
    private MaterialButton fabPaymentQr;
    private static final int FILE_PICKER_REQUEST_CODE = 200;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        patientDao = AppDatabase.getInstance(this).patientDao();
        initViews();
        loadPatients();
        resetBackupTimeForTesting();
        checkAutoBackup();

        new android.os.Handler().postDelayed(() -> {
            checkBackupFiles();
        }, 2000);
    }

    private void resetBackupTimeForTesting() {
        SharedPreferences prefs = getSharedPreferences("backup_prefs", Context.MODE_PRIVATE);
        prefs.edit().putLong("last_auto_backup", 0).apply();
        Log.d("MainActivity", "已重置备份时间，强制下次备份");
    }

    private void checkAutoBackup() {
        executor.execute(() -> {
            try {
                Log.d("MainActivity", "开始检查自动备份...");
                List<Patient> patients = patientDao.getAllPatients();
                Log.d("MainActivity", "获取到患者数据: " + (patients != null ? patients.size() : 0) + " 条");

                if (patients != null && !patients.isEmpty()) {
                    DatabaseBackupUtils.autoHourlyBackup(MainActivity.this, patients);
                } else {
                    Log.d("MainActivity", "没有患者数据，跳过备份");
                }
            } catch (Exception e) {
                Log.e("MainActivity", "备份检查失败", e);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerViewPatients);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        searchView = findViewById(R.id.searchView);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchPatients(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    loadPatients();
                } else {
                    searchPatients(newText);
                }
                return true;
            }
        });

        MaterialButton fabAddPatient = findViewById(R.id.fabAddPatient);
        fabAddPatient.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, PatientDetailActivity.class);
            startActivity(intent);
        });

        MaterialButton fabPaymentQr = findViewById(R.id.fabPaymentQr);
        fabPaymentQr.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, QrDisplayActivity.class);
            startActivity(intent);
        });

        MaterialButton btnStatistics = findViewById(R.id.btnStatistics);
        btnStatistics.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, StatisticsActivity.class);
            startActivity(intent);
        });

        MaterialButton btnAppointment = findViewById(R.id.btnAppointment);
        btnAppointment.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AppointmentListActivity.class);
            startActivity(intent);
        });

        btnExport = findViewById(R.id.btnExport);
        btnImport = findViewById(R.id.btnImport);

        btnExport.setOnClickListener(v -> exportData());
        btnImport.setOnClickListener(v -> importData());
    }

    private void exportData() {
        executor.execute(() -> {
            List<Patient> patients = patientDao.getAllPatients();
            runOnUiThread(() -> {
                if (patients.isEmpty()) {
                    Toast.makeText(MainActivity.this, "没有数据可以导出", Toast.LENGTH_SHORT).show();
                } else {
                    boolean success = DatabaseBackupUtils.exportData(MainActivity.this, patients);
                    if (success) {
                        // 导出成功
                    }
                }
            });
        });
    }

    private void importData() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        try {
            startActivityForResult(Intent.createChooser(intent, "选择备份文件"), FILE_PICKER_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICKER_REQUEST_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                Uri uri = data.getData();
                new android.app.AlertDialog.Builder(this)
                        .setTitle("确认导入")
                        .setMessage("导入数据将覆盖现有所有数据，确定要继续吗？")
                        .setPositiveButton("确定", (dialog, which) -> {
                            Toast.makeText(MainActivity.this, "正在导入数据...", Toast.LENGTH_SHORT).show();
                            boolean success = DatabaseBackupUtils.importDataFromUri(MainActivity.this, uri);
                            if (success) {
                                new android.os.Handler().postDelayed(() -> {
                                    loadPatients();
                                    Toast.makeText(MainActivity.this, "数据导入完成", Toast.LENGTH_SHORT).show();
                                }, 500);
                            } else {
                                Toast.makeText(MainActivity.this, "导入失败", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        }
    }

    private void loadPatients() {
        executor.execute(() -> {
            try {
                List<Patient> patients = patientDao.getAllPatients();
                if (patients == null || patients.isEmpty()) {
                    runOnUiThread(() -> {
                        // 当没有患者时，不设置长按监听器
                        adapter = new PatientAdapter(new ArrayList<>(), createItemClickListener(), null);
                        recyclerView.setAdapter(adapter);
                        adapter.setSearchQuery("");
                    });
                    return;
                }

                Collections.sort(patients, new Comparator<Patient>() {
                    @Override
                    public int compare(Patient p1, Patient p2) {
                        Long time1 = p1.getCreatedAt() != null ? p1.getCreatedAt() : 0L;
                        Long time2 = p2.getCreatedAt() != null ? p2.getCreatedAt() : 0L;
                        return Long.compare(time2, time1);
                    }
                });

                final List<Patient> finalPatients = patients;
                runOnUiThread(() -> {
                    // 有患者时设置长按监听器
                    adapter = new PatientAdapter(finalPatients, createItemClickListener(), createItemLongClickListener());
                    recyclerView.setAdapter(adapter);
                    adapter.setSearchQuery("");
                });
            } catch (Exception e) {
                Log.e("MainActivity", "加载患者数据失败", e);
                runOnUiThread(() -> {
                    adapter = new PatientAdapter(new ArrayList<>(), createItemClickListener(), null);
                    recyclerView.setAdapter(adapter);
                    adapter.setSearchQuery("");
                });
            }
        });
    }

    private void searchPatients(String query) {
        executor.execute(() -> {
            try {
                List<Patient> patients = patientDao.searchPatients(query);
                if (patients == null) {
                    patients = new ArrayList<>();
                }

                Collections.sort(patients, new Comparator<Patient>() {
                    @Override
                    public int compare(Patient p1, Patient p2) {
                        Long time1 = p1.getCreatedAt() != null ? p1.getCreatedAt() : 0L;
                        Long time2 = p2.getCreatedAt() != null ? p2.getCreatedAt() : 0L;
                        return Long.compare(time2, time1);
                    }
                });

                final List<Patient> finalPatients = patients;
                final String finalQuery = query;
                runOnUiThread(() -> {
                    if (adapter != null) {
                        // 搜索时也设置长按监听器
                        PatientAdapter.OnItemLongClickListener longClickListener =
                                finalPatients.isEmpty() ? null : createItemLongClickListener();

                        adapter = new PatientAdapter(finalPatients, createItemClickListener(), longClickListener);
                        recyclerView.setAdapter(adapter);
                        adapter.setSearchQuery(finalQuery);
                    }
                });
            } catch (Exception e) {
                Log.e("MainActivity", "搜索患者数据失败", e);
                runOnUiThread(() -> {
                    if (adapter != null) {
                        adapter.updatePatients(new ArrayList<>());
                        adapter.setSearchQuery(query);
                    }
                });
            }
        });
    }

    private PatientAdapter.OnItemClickListener createItemClickListener() {
        return new PatientAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Patient patient) {
                Intent intent = new Intent(MainActivity.this, PatientDetailActivity.class);
                intent.putExtra("patient_id", patient.getId());
                startActivity(intent);
            }
        };
    }

    // 新增：创建长按监听器
    private PatientAdapter.OnItemLongClickListener createItemLongClickListener() {
        return new PatientAdapter.OnItemLongClickListener() {
            @Override
            public void onItemLongClick(final Patient patient) {
                // 显示删除确认对话框
                showDeleteConfirmationDialog(patient);
            }
        };
    }

    // 新增：显示删除确认对话框
    private void showDeleteConfirmationDialog(final Patient patient) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("删除患者")
                .setMessage("确定要删除患者 \"" + patient.getName() + "\" 的所有信息吗？\n此操作不可撤销！")
                .setPositiveButton("删除", (dialog, which) -> {
                    deletePatient(patient);
                })
                .setNegativeButton("取消", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    // 新增：删除患者方法
    private void deletePatient(final Patient patient) {
        executor.execute(() -> {
            try {
                // 删除患者
                patientDao.delete(patient);

                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this,
                            "患者 \"" + patient.getName() + "\" 已删除",
                            Toast.LENGTH_SHORT).show();

                    // 重新加载患者列表
                    loadPatients();
                });
            } catch (Exception e) {
                Log.e("MainActivity", "删除患者失败", e);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this,
                            "删除失败: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void checkBackupFiles() {
        executor.execute(() -> {
            try {
                File backupDir = new File(getFilesDir(), "HourlyBackup");
                Log.d("MainActivity", "备份目录路径: " + backupDir.getAbsolutePath());
                Log.d("MainActivity", "备份目录是否存在: " + backupDir.exists());

                if (backupDir.exists()) {
                    File[] files = backupDir.listFiles();
                    if (files != null) {
                        Log.d("MainActivity", "找到 " + files.length + " 个备份文件:");
                        for (File file : files) {
                            Log.d("MainActivity", "文件: " + file.getName() + ", 大小: " + file.length() + " 字节");
                        }
                    } else {
                        Log.d("MainActivity", "备份目录为空");
                    }
                } else {
                    Log.d("MainActivity", "备份目录不存在");
                }
            } catch (Exception e) {
                Log.e("MainActivity", "检查备份文件失败", e);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPatients();
        checkAutoBackup();
    }
}