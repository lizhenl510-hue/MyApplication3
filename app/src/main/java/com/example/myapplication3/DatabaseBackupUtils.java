package com.example.myapplication3;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.List;

public class DatabaseBackupUtils {
    private static final String TAG = "DatabaseBackupUtils";
    private static final String BACKUP_FOLDER = "PatientBackup";

    private static boolean hasStoragePermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        } else {
            return ContextCompat.checkSelfPermission(context,
                    "android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
        }
    }

    public static boolean importData(Context context, String filePath) {
        try {
            Log.d(TAG, "开始导入数据，文件路径: " + filePath);
            File importFile = new File(filePath);

            if (!importFile.exists()) {
                Log.e(TAG, "文件不存在: " + filePath);
                Toast.makeText(context, "备份文件不存在: " + filePath, Toast.LENGTH_LONG).show();
                return false;
            }

            if (!importFile.canRead()) {
                Log.e(TAG, "文件不可读: " + filePath);
                Toast.makeText(context, "文件不可读，请检查权限", Toast.LENGTH_LONG).show();
                return false;
            }

            if (importFile.length() == 0) {
                Log.e(TAG, "文件为空: " + filePath);
                Toast.makeText(context, "备份文件为空", Toast.LENGTH_SHORT).show();
                return false;
            }

            Log.d(TAG, "文件大小: " + importFile.length() + " 字节");
            String fileContent = readFileContent(importFile);
            if (fileContent == null || fileContent.isEmpty()) {
                Toast.makeText(context, "无法读取文件内容", Toast.LENGTH_SHORT).show();
                return false;
            }

            Log.d(TAG, "文件内容长度: " + fileContent.length());
            String jsonData = extractJsonFromText(fileContent);
            if (jsonData == null || jsonData.isEmpty()) {
                Toast.makeText(context, "文件中没有找到有效的数据", Toast.LENGTH_SHORT).show();
                return false;
            }

            Log.d(TAG, "提取的JSON数据长度: " + jsonData.length());
            Gson gson = new Gson();
            Type patientListType = new TypeToken<List<Patient>>(){}.getType();
            List<Patient> patients = gson.fromJson(jsonData, patientListType);

            if (patients == null || patients.isEmpty()) {
                Toast.makeText(context, "备份文件中没有有效数据", Toast.LENGTH_SHORT).show();
                return false;
            }

            Log.d(TAG, "成功解析出 " + patients.size() + " 条记录");

            // 检查第一条数据的结构，确保包含新增字段
            if (!patients.isEmpty()) {
                Patient firstPatient = patients.get(0);
                Log.d(TAG, "第一条数据检查 - 姓名: " + firstPatient.getName() +
                        ", 电话: " + firstPatient.getPhone() +
                        ", 牙位: " + firstPatient.getToothPositions() +
                        ", 治疗: " + firstPatient.getToothTreatments());
            }

            long baseTime = System.currentTimeMillis();
            for (int i = 0; i < patients.size(); i++) {
                Patient patient = patients.get(i);
                if (patient.getCreatedAt() == null) {
                    patient.setCreatedAt(baseTime - (patients.size() - i - 1) * 1000);
                }

                if (patient.getDrugAllergy() == null) {
                    patient.setDrugAllergy("none");
                    patient.setDrugAllergyOthers("");
                }

                if (patient.getSystemicAllergy() == null) {
                    patient.setSystemicAllergy("none");
                    patient.setSystemicAllergyOthers("");
                }

                // 确保新增的牙位信息字段有默认值
                if (patient.getToothPositions() == null) {
                    patient.setToothPositions("");
                    Log.d(TAG, "为患者 " + patient.getName() + " 设置默认牙位信息");
                }
                if (patient.getToothTreatments() == null) {
                    patient.setToothTreatments("");
                }
            }

            // 使用新的线程执行数据库操作
            new Thread(() -> {
                try {
                    AppDatabase database = AppDatabase.getInstance(context);
                    Log.d(TAG, "数据库实例获取成功，开始清空现有数据");

                    // 先清空现有数据
                    database.patientDao().deleteAllPatients();
                    Log.d(TAG, "现有数据清空完成");

                    int successCount = 0;
                    int totalCount = patients.size();

                    // 逐条插入数据，避免批量插入的问题
                    for (int i = 0; i < patients.size(); i++) {
                        Patient patient = patients.get(i);
                        try {
                            // 重置ID，让数据库自动生成
                            patient.setId(0);
                            database.patientDao().insert(patient);
                            successCount++;
                            Log.d(TAG, "成功插入第 " + (i + 1) + " 条记录: " + patient.getName());
                        } catch (Exception e) {
                            Log.e(TAG, "插入第 " + (i + 1) + " 条记录失败: " + e.getMessage(), e);
                            Log.e(TAG, "失败的患者数据: " + patient.toString());
                        }
                    }

                    final int finalSuccessCount = successCount;
                    Log.d(TAG, "数据插入完成，成功: " + successCount + "/" + totalCount);

                    // 确保在主线程更新UI
                    if (context instanceof android.app.Activity) {
                        ((android.app.Activity) context).runOnUiThread(() -> {
                            String message = "数据导入成功！共导入 " + finalSuccessCount + " 条记录";
                            if (finalSuccessCount < totalCount) {
                                message += " (部分记录导入失败)";
                            }
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show();
                        });
                    } else {
                        // 如果不是Activity上下文，直接显示Toast
                        Toast.makeText(context, "数据导入完成，成功导入 " + finalSuccessCount + " 条记录", Toast.LENGTH_LONG).show();
                    }

                } catch (Exception e) {
                    Log.e(TAG, "数据库操作失败: " + e.getMessage(), e);
                    e.printStackTrace();

                    // 在主线程显示错误信息
                    if (context instanceof android.app.Activity) {
                        ((android.app.Activity) context).runOnUiThread(() -> {
                            Toast.makeText(context, "数据库操作失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
                    } else {
                        Toast.makeText(context, "数据库操作失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }
            }).start();

            return true;

        } catch (Exception e) {
            Log.e(TAG, "导入数据失败: " + e.getMessage(), e);
            e.printStackTrace();
            Toast.makeText(context, "导入数据失败: " + e.getClass().getSimpleName() + ": " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private static String readFileContent(File file) {
        try {
            StringBuilder content = new StringBuilder();
            BufferedReader reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            reader.close();
            return content.toString();
        } catch (Exception e) {
            Log.e(TAG, "读取文件失败: " + e.getMessage());
            return null;
        }
    }

    private static String extractJsonFromText(String text) {
        try {
            int startIndex = text.indexOf('[');
            if (startIndex == -1) {
                Log.e(TAG, "未找到JSON数组起始符");
                return null;
            }

            int endIndex = text.lastIndexOf(']');
            if (endIndex == -1) {
                Log.e(TAG, "未找到JSON数组结束符");
                return null;
            }

            if (endIndex <= startIndex) {
                Log.e(TAG, "JSON格式错误");
                return null;
            }

            String jsonData = text.substring(startIndex, endIndex + 1);
            Log.d(TAG, "提取的JSON数据: " + jsonData.substring(0, Math.min(200, jsonData.length())) + "...");

            // 验证JSON格式
            try {
                Gson gson = new Gson();
                Type patientListType = new TypeToken<List<Patient>>(){}.getType();
                List<Patient> testPatients = gson.fromJson(jsonData, patientListType);
                Log.d(TAG, "JSON格式验证通过，包含 " + (testPatients != null ? testPatients.size() : 0) + " 条记录");
            } catch (Exception e) {
                Log.e(TAG, "JSON格式验证失败: " + e.getMessage());
                return null;
            }

            return jsonData;
        } catch (Exception e) {
            Log.e(TAG, "提取JSON数据失败: " + e.getMessage());
            return null;
        }
    }

    public static boolean importDataFromUri(Context context, Uri uri) {
        try {
            Log.d(TAG, "从Uri导入数据: " + uri.toString());
            File tempFile = new File(context.getCacheDir(), "import_temp.json");

            try (InputStream in = context.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(tempFile)) {

                byte[] buffer = new byte[1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }

            Log.d(TAG, "临时文件创建成功: " + tempFile.getAbsolutePath());
            boolean result = importData(context, tempFile.getAbsolutePath());

            if (tempFile.exists()) {
                tempFile.delete();
            }

            return result;

        } catch (Exception e) {
            Log.e(TAG, "从Uri导入失败: " + e.getMessage());
            Toast.makeText(context, "导入失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    public static boolean exportData(Context context, List<Patient> patients) {
        try {
            Log.d(TAG, "导出数据开始，记录数: " + patients.size());
            File backupDir = new File(context.getExternalFilesDir(null), BACKUP_FOLDER);
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }

            File backupFile = new File(backupDir, "患者数据备份.txt");
            Gson gson = new Gson();
            String jsonData = gson.toJson(patients);

            String readableContent = "患者信息管理系统数据备份\n" +
                    "导出时间: " + new java.util.Date() + "\n" +
                    "记录数量: " + patients.size() + "\n" +
                    "数据版本: 包含药物过敏史和系统性过敏史\n" +
                    "包含牙位信息: 是\n" +
                    "========================\n" +
                    jsonData;

            FileOutputStream fos = new FileOutputStream(backupFile);
            fos.write(readableContent.getBytes("UTF-8"));
            fos.close();

            String message = "导出成功！正在分享文件...";
            Toast.makeText(context, message, Toast.LENGTH_LONG).show();
            shareBackupFileAsText(context, backupFile);

            return true;

        } catch (Exception e) {
            Log.e(TAG, "导出失败", e);
            Toast.makeText(context, "导出失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private static void shareBackupFileAsText(Context context, File backupFile) {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");

            Uri fileUri = FileProvider.getUriForFile(
                    context,
                    "com.example.myapplication3.fileprovider",
                    backupFile
            );

            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "患者数据备份");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "患者信息管理系统的数据备份文件（包含过敏史信息和牙位信息）");

            Intent chooser = Intent.createChooser(shareIntent, "分享到微信或其他应用");

            if (shareIntent.resolveActivity(context.getPackageManager()) != null) {
                context.startActivity(chooser);
            } else {
                Toast.makeText(context, "没有找到可以分享的应用", Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Log.e(TAG, "分享文件失败: " + e.getMessage());
            showFileLocation(context, backupFile);
        }
    }

    private static void showFileLocation(Context context, File backupFile) {
        new android.app.AlertDialog.Builder(context)
                .setTitle("导出成功")
                .setMessage("文件已保存到:\n" + backupFile.getAbsolutePath() + "\n\n请选择操作：")
                .setPositiveButton("分享文件", (dialog, which) -> {
                    shareBackupFileUniversal(context, backupFile);
                })
                .setNeutralButton("分享到微信", (dialog, which) -> {
                    shareToWeChat(context, backupFile);
                })
                .setNegativeButton("知道了", null)
                .show();
    }

    private static void shareBackupFileUniversal(Context context, File backupFile) {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            String mimeType = "application/octet-stream";
            shareIntent.setType(mimeType);

            Uri fileUri = FileProvider.getUriForFile(
                    context,
                    "com.example.myapplication3.fileprovider",
                    backupFile
            );

            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Intent chooser = Intent.createChooser(shareIntent, "选择分享方式");
            if (context.getPackageManager().queryIntentActivities(chooser, 0).size() > 0) {
                context.startActivity(chooser);
            } else {
                Toast.makeText(context, "没有找到可以分享的应用", Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Log.e(TAG, "分享失败: " + e.getMessage());
            Toast.makeText(context, "分享失败，文件已保存到应用目录", Toast.LENGTH_LONG).show();
        }
    }

    private static void shareToWeChat(Context context, File backupFile) {
        try {
            Intent wechatIntent = context.getPackageManager().getLaunchIntentForPackage("com.tencent.mm");
            if (wechatIntent == null) {
                Toast.makeText(context, "未安装微信", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setPackage("com.tencent.mm");
            shareIntent.setType("*/*");

            Uri fileUri = FileProvider.getUriForFile(
                    context,
                    "com.example.myapplication3.fileprovider",
                    backupFile
            );

            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            shareIntent.putExtra(Intent.EXTRA_TEXT, "患者数据备份文件（包含过敏史信息和牙位信息）");

            context.startActivity(shareIntent);

        } catch (Exception e) {
            Log.e(TAG, "分享到微信失败: " + e.getMessage());
            Toast.makeText(context, "分享到微信失败", Toast.LENGTH_SHORT).show();
        }
    }

    public static void autoHourlyBackup(Context context, List<Patient> patients) {
        try {
            Log.d(TAG, "开始检查自动备份...");
            SharedPreferences prefs = context.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE);
            long lastBackupTime = prefs.getLong("last_auto_backup", 0);
            long currentTime = System.currentTimeMillis();

            Log.d(TAG, "上次备份时间: " + lastBackupTime + ", 当前时间: " + currentTime);
            Log.d(TAG, "时间差: " + (currentTime - lastBackupTime) + " 毫秒");

            long oneHourInMillis = 60 * 60 * 1000;

            if (currentTime - lastBackupTime > oneHourInMillis) {
                Log.d(TAG, "满足备份条件，开始备份...");

                if (patients != null && !patients.isEmpty()) {
                    Log.d(TAG, "患者数据数量: " + patients.size());
                    File backupDir = new File(context.getExternalFilesDir(null), "HourlyBackup");
                    Log.d(TAG, "备份目录路径: " + backupDir.getAbsolutePath());

                    if (!backupDir.exists()) {
                        boolean created = backupDir.mkdirs();
                        Log.d(TAG, "创建备份目录: " + (created ? "成功" : "失败"));
                    }

                    File backupFile = new File(backupDir, "hourly_backup_" + System.currentTimeMillis() + ".txt");
                    Log.d(TAG, "备份文件路径: " + backupFile.getAbsolutePath());

                    Gson gson = new Gson();
                    String jsonData = gson.toJson(patients);

                    String backupContent = "患者信息管理系统自动备份\n" +
                            "备份时间: " + new java.util.Date() + "\n" +
                            "记录数量: " + patients.size() + "\n" +
                            "数据版本: 包含药物过敏史和系统性过敏史\n" +
                            "包含牙位信息: 是\n" +
                            "========================\n" +
                            jsonData;

                    FileOutputStream fos = new FileOutputStream(backupFile);
                    fos.write(backupContent.getBytes("UTF-8"));
                    fos.close();

                    prefs.edit().putLong("last_auto_backup", currentTime).apply();
                    Log.d(TAG, "自动备份完成: " + backupFile.getAbsolutePath() + ", 文件大小: " + backupFile.length() + " 字节");
                    cleanupOldBackups(backupDir, 5);
                } else {
                    Log.d(TAG, "没有患者数据可以备份");
                }
            } else {
                Log.d(TAG, "未满足备份条件，跳过备份");
            }
        } catch (Exception e) {
            Log.e(TAG, "自动备份失败", e);
        }
    }

    private static void cleanupOldBackups(File backupDir, int keepCount) {
        try {
            if (!backupDir.exists()) {
                return;
            }

            File[] backupFiles = backupDir.listFiles();
            if (backupFiles == null || backupFiles.length <= keepCount) {
                Log.d(TAG, "备份文件数量(" + (backupFiles != null ? backupFiles.length : 0) + ")未超过保留限制(" + keepCount + ")，无需清理");
                return;
            }

            Log.d(TAG, "开始清理备份文件，当前有 " + backupFiles.length + " 个文件，将保留最近 " + keepCount + " 个");
            java.util.Arrays.sort(backupFiles, (f1, f2) -> {
                return Long.compare(f2.lastModified(), f1.lastModified());
            });

            int deletedCount = 0;
            for (int i = keepCount; i < backupFiles.length; i++) {
                File oldFile = backupFiles[i];
                if (oldFile.delete()) {
                    Log.d(TAG, "删除旧备份文件: " + oldFile.getName());
                    deletedCount++;
                } else {
                    Log.w(TAG, "删除旧备份文件失败: " + oldFile.getName());
                }
            }

            Log.d(TAG, "备份文件清理完成，共删除 " + deletedCount + " 个旧文件");

        } catch (Exception e) {
            Log.e(TAG, "清理备份文件失败", e);
        }
    }
}