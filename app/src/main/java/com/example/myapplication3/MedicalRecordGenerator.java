package com.example.myapplication3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.graphics.BitmapFactory;

public class MedicalRecordGenerator {

    private static final String TAG = "MedicalRecordGenerator";

    public static boolean generateAndSaveMedicalRecord(Context context, Patient patient) {
        try {
            // 创建病历单Bitmap
            Bitmap bitmap = createMedicalRecordBitmap(context, patient);
            if (bitmap == null) {
                // 使用 Handler 在主线程显示 Toast
                android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
                mainHandler.post(() -> Toast.makeText(context, "生成病历单失败", Toast.LENGTH_SHORT).show());
                return false;
            }

            // 保存到相册
            boolean saved = saveBitmapToGallery(context, bitmap, patient.getName());

            // 使用 Handler 在主线程显示结果
            android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
            if (saved) {
                mainHandler.post(() -> Toast.makeText(context, "病历单已保存到相册", Toast.LENGTH_LONG).show());
                return true;
            } else {
                mainHandler.post(() -> Toast.makeText(context, "保存到相册失败", Toast.LENGTH_SHORT).show());
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            // 使用 Handler 在主线程显示错误
            android.os.Handler mainHandler = new android.os.Handler(context.getMainLooper());
            mainHandler.post(() -> Toast.makeText(context, "生成病历单时发生错误", Toast.LENGTH_SHORT).show());
            return false;
        }
    }
    private static Bitmap createMedicalRecordBitmap(Context context, Patient patient) {
        try {
            // 设置病历单尺寸 - 增加高度以容纳X光图片
            int width = 800;
            int height = patient.hasXrayImage() ? 2000 : 1400; // 如果有X光图片，增加高度
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);

            // 设置背景色
            canvas.drawColor(Color.WHITE);

            Paint paint = new Paint();
            paint.setAntiAlias(true);

            // 标题
            paint.setColor(Color.BLACK);
            paint.setTextSize(36);
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText("患者病历单", 50, 80, paint);

            // 分隔线
            paint.setStrokeWidth(2);
            canvas.drawLine(50, 100, width - 50, 100, paint);

            // 患者基本信息
            paint.setTextSize(24);
            paint.setTypeface(Typeface.DEFAULT);
            int yPos = 150;

            canvas.drawText("姓名: " + patient.getName(), 50, yPos, paint);
            yPos += 40;

            canvas.drawText("性别: " + patient.getGenderDisplay(), 50, yPos, paint);
            yPos += 40;

            canvas.drawText("年龄: " + patient.getAgeDisplay(), 50, yPos, paint);
            yPos += 40;

            canvas.drawText("电话: " + patient.getPhone(), 50, yPos, paint);
            yPos += 40;

            if (patient.getIdCard() != null && !patient.getIdCard().isEmpty()) {
                canvas.drawText("身份证: " + patient.getIdCard(), 50, yPos, paint);
                yPos += 40;
            }

            if (patient.getAddress() != null && !patient.getAddress().isEmpty()) {
                canvas.drawText("地址: " + patient.getAddress(), 50, yPos, paint);
                yPos += 40;
            }

            // 紧急联系人
            if (!patient.getEmergencyContact().isEmpty() || !patient.getEmergencyContactPhone().isEmpty()) {
                canvas.drawText("紧急联系人: " + patient.getEmergencyContactDisplay(), 50, yPos, paint);
                yPos += 40;
            }

            yPos += 20;

            // 过敏史信息
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText("过敏史信息", 50, yPos, paint);
            yPos += 40;

            paint.setTypeface(Typeface.DEFAULT);
            canvas.drawText("药物过敏: " + patient.getDrugAllergyDisplay(), 50, yPos, paint);
            yPos += 40;

            canvas.drawText("系统性疾病: " + patient.getSystemicAllergyDisplay(), 50, yPos, paint);
            yPos += 40;

            yPos += 20;

            // 牙位信息
            if (patient.hasToothInfo()) {
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText("牙位治疗信息", 50, yPos, paint);
                yPos += 40;

                paint.setTypeface(Typeface.DEFAULT);
                String toothInfo = patient.getToothInfoDisplay();
                // 处理长文本换行
                String[] lines = splitTextToLines(toothInfo, 30);
                for (String line : lines) {
                    canvas.drawText(line, 50, yPos, paint);
                    yPos += 30;
                }
                yPos += 10;
            }

            // X光图片信息
            if (patient.hasXrayImage()) {
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText("牙X光检查", 50, yPos, paint);
                yPos += 40;

                paint.setTypeface(Typeface.DEFAULT);
                canvas.drawText("✓ 已拍摄牙X光片", 50, yPos, paint);
                yPos += 30;

                // 尝试在病历单上显示X光图片缩略图
                try {
                    String xrayBase64 = patient.getXrayImageBase64();
                    if (xrayBase64 != null && !xrayBase64.isEmpty()) {
                        Bitmap xrayBitmap = decodeBase64(xrayBase64);
                        if (xrayBitmap != null) {
                            // 创建缩略图
                            int thumbWidth = 300;
                            int thumbHeight = 200;
                            Bitmap thumbnail = Bitmap.createScaledBitmap(xrayBitmap, thumbWidth, thumbHeight, true);

                            // 在病历单上绘制缩略图
                            canvas.drawBitmap(thumbnail, 50, yPos, paint);
                            yPos += thumbHeight + 20;

                            // 添加图片说明
                            canvas.drawText("X光片预览（可在患者详情中查看原图）", 50, yPos, paint);
                            yPos += 30;

                            thumbnail.recycle();
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "在病历单上绘制X光图片失败: " + e.getMessage());
                    canvas.drawText("X光片（图片加载失败）", 50, yPos, paint);
                    yPos += 30;
                }
            } else {
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText("牙X光检查", 50, yPos, paint);
                yPos += 40;

                paint.setTypeface(Typeface.DEFAULT);
                canvas.drawText("✗ 未拍摄牙X光片", 50, yPos, paint);
                yPos += 40;
            }

            yPos += 10;

            // 治疗方案
            if (patient.getMainDisease() != null && !patient.getMainDisease().isEmpty()) {
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText("治疗方案", 50, yPos, paint);
                yPos += 40;

                paint.setTypeface(Typeface.DEFAULT);
                String[] treatmentLines = splitTextToLines(patient.getMainDisease(), 30);
                for (String line : treatmentLines) {
                    canvas.drawText(line, 50, yPos, paint);
                    yPos += 30;
                }
                yPos += 10;
            }

            // 收费信息
            if (patient.getFeeAmount() != null) {
                canvas.drawText("收费金额: " + patient.getFeeAmountDisplay(), 50, yPos, paint);
                yPos += 40;
            }

            // 备注信息
            if (patient.getRemarks() != null && !patient.getRemarks().isEmpty()) {
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText("备注", 50, yPos, paint);
                yPos += 40;

                paint.setTypeface(Typeface.DEFAULT);
                String[] remarkLines = splitTextToLines(patient.getRemarks(), 30);
                for (String line : remarkLines) {
                    canvas.drawText(line, 50, yPos, paint);
                    yPos += 30;
                }
            }

            yPos += 40;

            // 底部信息
            paint.setTextSize(18);
            paint.setColor(Color.GRAY);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            String currentTime = sdf.format(new Date());
            canvas.drawText("生成时间: " + currentTime, 50, yPos, paint);
            yPos += 30;
            canvas.drawText("牙科诊所病历系统", 50, yPos, paint);

            return bitmap;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // 添加Base64解码方法
    private static Bitmap decodeBase64(String input) {
        try {
            byte[] decodedBytes = android.util.Base64.decode(input, 0);
            return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
        } catch (Exception e) {
            Log.e(TAG, "Base64解码失败: " + e.getMessage());
            return null;
        }
    }

    private static String[] splitTextToLines(String text, int maxCharsPerLine) {
        if (text == null || text.isEmpty()) {
            return new String[0];
        }

        // 简单的文本分割逻辑
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder currentLine = new StringBuilder();

        for (char c : text.toCharArray()) {
            if (currentLine.length() >= maxCharsPerLine && Character.isWhitespace(c)) {
                lines.add(currentLine.toString());
                currentLine = new StringBuilder();
            } else {
                currentLine.append(c);
            }
        }

        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }

        return lines.toArray(new String[0]);
    }

    private static boolean saveBitmapToGallery(Context context, Bitmap bitmap, String patientName) {
        try {
            String displayName = "病历单_" + patientName + "_" +
                    new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());

            String description = patientName + "的病历单";

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                // Android 10+ 使用 MediaStore
                android.content.ContentValues contentValues = new android.content.ContentValues();
                contentValues.put(MediaStore.Images.Media.DISPLAY_NAME, displayName + ".jpg");
                contentValues.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                contentValues.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/牙科病历单");
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 1);

                android.net.Uri uri = context.getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);

                if (uri != null) {
                    try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                        if (out != null) {
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
                        }
                    }

                    contentValues.clear();
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0);
                    context.getContentResolver().update(uri, contentValues, null, null);
                    return true;
                }
            } else {
                // Android 9及以下版本
                String imagesDir = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES).toString() + "/牙科病历单";

                java.io.File directory = new java.io.File(imagesDir);
                if (!directory.exists()) {
                    directory.mkdirs();
                }

                java.io.File imageFile = new java.io.File(directory, displayName + ".jpg");
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(imageFile)) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);

                    // 通知系统相册更新
                    android.content.Intent mediaScanIntent = new android.content.Intent(
                            android.content.Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
                    mediaScanIntent.setData(android.net.Uri.fromFile(imageFile));
                    context.sendBroadcast(mediaScanIntent);
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}