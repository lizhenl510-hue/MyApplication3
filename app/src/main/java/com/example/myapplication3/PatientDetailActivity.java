package com.example.myapplication3;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.textfield.TextInputEditText;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.util.Log;
import android.view.View;  // 添加这行
import android.view.ViewParent;  // 添加这行
import androidx.core.widget.NestedScrollView;  // 添加这行

public class PatientDetailActivity extends AppCompatActivity {

    private TextInputEditText editTextName, editTextPhone, editTextAge, editTextIdCard;
    private TextInputEditText editTextAddress, editTextMainDisease, editTextRemarks;
    private TextInputEditText editTextFeeAmount, editTextEmergencyContact, editTextEmergencyContactPhone;
    private TextInputEditText editTextOtherAllergy, editTextOtherSystemicAllergy;
    private TextInputEditText editTextToothPositions, editTextToothTreatments;
    private RadioGroup radioGroupGender, radioGroupAllergy, radioGroupSystemicAllergy;
    private Button buttonSave, buttonAddMedicalRecord;
    private RecyclerView recyclerViewMedicalRecords;

    // 新增X光图片相关控件
    private ImageView imageXray;
    private Button btnChangeXray, btnDeleteXray;

    private PatientDao patientDao;
    private MedicalRecordAdapter medicalRecordAdapter;
    private List<MedicalRecord> medicalRecords;
    private int patientId = -1;
    private Patient existingPatient;

    private boolean isFormatting = false;
    private String lastFormattedPhone = "";

    // X光图片相关常量
    private static final int PICK_XRAY_IMAGE = 102;
    private Bitmap currentXrayBitmap;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_detail);
        Log.d("PatientDetail", "=== onCreate开始 ===");

        patientDao = AppDatabase.getInstance(this).patientDao();
        initViews();

        patientId = getIntent().getIntExtra("patient_id", -1);
        Log.d("PatientDetail", "patientId: " + patientId);

        if (patientId != -1) {
            Log.d("PatientDetail", "加载已有患者数据");
            loadPatientData();
        } else {
            Log.d("PatientDetail", "创建新患者");
            existingPatient = null;
            medicalRecords = new ArrayList<>();
            medicalRecordAdapter.updateMedicalRecords(medicalRecords);
        }

        Log.d("PatientDetail", "准备设置点击监听器");
        setupClickListeners();
        Log.d("PatientDetail", "=== onCreate完成 ===");
    }

    private void initViews() {
        editTextName = findViewById(R.id.editTextName);
        editTextPhone = findViewById(R.id.editTextPhone);
        editTextAge = findViewById(R.id.editTextAge);
        editTextIdCard = findViewById(R.id.editTextIdCard);
        editTextAddress = findViewById(R.id.editTextAddress);
        editTextMainDisease = findViewById(R.id.editTextMainDisease);
        editTextRemarks = findViewById(R.id.editTextRemarks);
        editTextFeeAmount = findViewById(R.id.editTextFeeAmount);
        editTextEmergencyContact = findViewById(R.id.editTextEmergencyContact);
        editTextEmergencyContactPhone = findViewById(R.id.editTextEmergencyContactPhone);
        editTextOtherAllergy = findViewById(R.id.editTextOtherAllergy);
        editTextOtherSystemicAllergy = findViewById(R.id.editTextOtherSystemicAllergy);

        // 新增牙位信息字段初始化
        editTextToothPositions = findViewById(R.id.editTextToothPositions);
        editTextToothTreatments = findViewById(R.id.editTextToothTreatments);

        // 新增X光图片控件初始化
        imageXray = findViewById(R.id.imageXray);
        btnChangeXray = findViewById(R.id.btnChangeXray);
        btnDeleteXray = findViewById(R.id.btnDeleteXray);

        radioGroupGender = findViewById(R.id.radioGroupGender);
        radioGroupAllergy = findViewById(R.id.radioGroupAllergy);
        radioGroupSystemicAllergy = findViewById(R.id.radioGroupSystemicAllergy);

        buttonSave = findViewById(R.id.buttonSave);
        buttonAddMedicalRecord = findViewById(R.id.buttonAddMedicalRecord);

        recyclerViewMedicalRecords = findViewById(R.id.recyclerViewMedicalRecords);
        recyclerViewMedicalRecords.setLayoutManager(new LinearLayoutManager(this));
        medicalRecords = new ArrayList<>();
        medicalRecordAdapter = new MedicalRecordAdapter(medicalRecords);
        recyclerViewMedicalRecords.setAdapter(medicalRecordAdapter);

        setupPhoneFormatting();
        setupAllergyRadioListeners();

        // 初始化X光图片显示
        imageXray.setImageBitmap(createDefaultXrayBitmap());
    }

    private void setupPhoneFormatting() {
        editTextPhone.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (isFormatting) return;

                String phone = s.toString().trim();
                if (phone.equals(lastFormattedPhone)) return;

                String digitsOnly = phone.replaceAll("[^\\d]", "");
                if (digitsOnly.isEmpty()) {
                    lastFormattedPhone = "";
                    return;
                }

                String formattedPhone = formatPhoneNumber(digitsOnly);
                if (!formattedPhone.equals(phone)) {
                    isFormatting = true;
                    editTextPhone.setText(formattedPhone);
                    try {
                        editTextPhone.setSelection(formattedPhone.length());
                    } catch (Exception e) {}
                    lastFormattedPhone = formattedPhone;
                    isFormatting = false;
                }

                validatePhoneFormat(phone);
            }
        });

        editTextPhone.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String phone = editTextPhone.getText().toString().trim();
                validatePhoneFormat(phone);
            }
        });
    }

    private String formatPhoneNumber(String digits) {
        if (TextUtils.isEmpty(digits)) return "";
        String cleanDigits = digits.replaceAll("[^\\d]", "");
        if (cleanDigits.length() <= 3) {
            return cleanDigits;
        } else if (cleanDigits.length() <= 7) {
            return cleanDigits.substring(0, 3) + "-" + cleanDigits.substring(3);
        } else {
            return cleanDigits.substring(0, 3) + "-" + cleanDigits.substring(3, 7) + "-" + cleanDigits.substring(7, Math.min(11, cleanDigits.length()));
        }
    }

    private void validatePhoneFormat(String phone) {
        if (TextUtils.isEmpty(phone)) {
            editTextPhone.setError("请输入手机号");
            return;
        }
        String digitsOnly = phone.replaceAll("[^\\d]", "");
        if (digitsOnly.length() != 11) {
            editTextPhone.setError("手机号必须是11位数字");
        } else if (!digitsOnly.matches("^1[3-9][0-9]{9}$")) {
            editTextPhone.setError("请输入有效的手机号");
        } else {
            editTextPhone.setError(null);
        }
    }

    private void setupAllergyRadioListeners() {
        radioGroupAllergy.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioOtherAllergy) {
                findViewById(R.id.layoutOtherAllergy).setVisibility(android.view.View.VISIBLE);
            } else {
                findViewById(R.id.layoutOtherAllergy).setVisibility(android.view.View.GONE);
                editTextOtherAllergy.setText("");
            }
        });

        radioGroupSystemicAllergy.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioOtherSystemicAllergy) {
                findViewById(R.id.layoutOtherSystemicAllergy).setVisibility(android.view.View.VISIBLE);
            } else {
                findViewById(R.id.layoutOtherSystemicAllergy).setVisibility(android.view.View.GONE);
                editTextOtherSystemicAllergy.setText("");
            }
        });
    }
    private void setupClickListeners() {
        // 修改保存按钮点击事件
        buttonSave.setOnClickListener(v -> {
            Log.d("PatientDetail", "保存按钮被点击");
            showSaveConfirmationDialog();
        });

        buttonAddMedicalRecord.setOnClickListener(v -> {
            Log.d("PatientDetail", "添加就诊记录按钮被点击");
            addMedicalRecord();
        });

        // 新增X光图片相关点击事件
        btnChangeXray.setOnClickListener(v -> {
            Log.d("PatientDetail", "更换X光图片按钮被点击");
            changeXrayImage();
        });

        btnDeleteXray.setOnClickListener(v -> {
            Log.d("PatientDetail", "删除X光图片按钮被点击");
            deleteXrayImage();
        });

        // 重新设置X光图片点击事件，添加详细的调试信息
        imageXray.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d("PatientDetail", "=== X光图片被点击 ===");
                Log.d("PatientDetail", "currentXrayBitmap: " + (currentXrayBitmap != null ? "不为空" : "为空"));
                Log.d("PatientDetail", "existingPatient: " + (existingPatient != null ? existingPatient.getName() : "为空"));

                // 检查是否在滚动过程中误触
                ViewParent parent = v.getParent();
                while (parent != null) {
                    Log.d("PatientDetail", "Parent: " + parent.getClass().getSimpleName());
                    if (parent instanceof NestedScrollView) {
                        NestedScrollView scrollView = (NestedScrollView) parent;
                        Log.d("PatientDetail", "ScrollView scrollY: " + scrollView.getScrollY());
                    }
                    parent = parent.getParent();
                }

                if (currentXrayBitmap != null) {
                    Log.d("PatientDetail", "准备打开全屏查看X光图片");
                    showFullScreenImage(currentXrayBitmap, existingPatient != null ?
                            existingPatient.getName() + "的牙X光片" : "牙X光片");
                } else {
                    Log.d("PatientDetail", "没有X光图片，显示提示");
                    Toast.makeText(PatientDetailActivity.this, "请先添加牙X光图片", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // 添加长按事件来测试
        imageXray.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                Log.d("PatientDetail", "X光图片长按事件触发");
                Toast.makeText(PatientDetailActivity.this, "长按功能正常", Toast.LENGTH_SHORT).show();
                return true; // 返回true表示消费了事件，不会触发点击事件
            }
        });

        Log.d("PatientDetail", "所有点击事件设置完成");
    }

    private void changeXrayImage() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        // 添加类型限制，避免选择过大的图片
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/jpeg", "image/png"});

        startActivityForResult(Intent.createChooser(intent, "选择牙X光图片"), PICK_XRAY_IMAGE);
    }

    // 新增：删除X光图片方法
    private void deleteXrayImage() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("确定要删除牙X光图片吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    currentXrayBitmap = null;
                    imageXray.setImageBitmap(createDefaultXrayBitmap());
                    btnChangeXray.setText("添加牙X光图片");
                    btnDeleteXray.setVisibility(android.view.View.GONE);
                    Toast.makeText(this, "牙X光图片已删除", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // 新增：创建默认X光图片占位符
    private Bitmap createDefaultXrayBitmap() {
        int size = 500;
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(getResources().getColor(android.R.color.darker_gray));

        // 在图片上绘制提示文字
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        paint.setColor(Color.WHITE);
        paint.setTextSize(48);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("点击添加X光片", size/2, size/2, paint);

        return bitmap;
    }

    private void showFullScreenImage(Bitmap bitmap, String title) {
        Log.d("PatientDetail", "=== showFullScreenImage 开始执行 ===");

        if (bitmap == null) {
            Log.d("PatientDetail", "bitmap为空，显示提示");
            Toast.makeText(this, "没有可显示的图片", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Log.d("PatientDetail", "开始编码图片为Base64");

            // 压缩图片以避免内存问题
            Bitmap compressedBitmap = compressBitmap(bitmap);
            String imageBase64 = encodeToBase64(compressedBitmap);
            Log.d("PatientDetail", "Base64编码完成，长度: " + (imageBase64 != null ? imageBase64.length() : 0));

            // 检查Base64数据是否有效
            if (imageBase64 == null || imageBase64.isEmpty()) {
                Toast.makeText(this, "图片数据无效", Toast.LENGTH_SHORT).show();
                return;
            }

            Log.d("PatientDetail", "创建Intent启动FullScreenImageActivity");
            Intent intent = new Intent(PatientDetailActivity.this, FullScreenImageActivity.class);
            intent.putExtra("image_data", imageBase64);
            intent.putExtra("image_title", title != null ? title : "牙X光片");

            Log.d("PatientDetail", "准备启动Activity");
            startActivity(intent);
            Log.d("PatientDetail", "Activity启动完成");

        } catch (OutOfMemoryError e) {
            Log.e("PatientDetail", "内存不足: " + e.getMessage());
            Toast.makeText(this, "图片太大，请选择较小的图片", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e("PatientDetail", "启动全屏Activity失败: " + e.getMessage(), e);
            Toast.makeText(this, "打开图片失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // 新增：压缩图片方法
    private Bitmap compressBitmap(Bitmap bitmap) {
        try {
            int maxSize = 1024; // 最大尺寸
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();

            if (width <= maxSize && height <= maxSize) {
                return bitmap; // 尺寸合适，不需要压缩
            }

            float scale = Math.min((float) maxSize / width, (float) maxSize / height);
            int newWidth = (int) (width * scale);
            int newHeight = (int) (height * scale);

            return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
        } catch (Exception e) {
            Log.e("PatientDetail", "压缩图片失败: " + e.getMessage());
            return bitmap; // 压缩失败返回原图
        }
    }

    // 修改Base64编码方法，使用JPEG格式压缩
    private String encodeToBase64(Bitmap bitmap) {
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            // 使用JPEG格式并设置质量压缩
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            String base64 = android.util.Base64.encodeToString(byteArray, android.util.Base64.DEFAULT);
            byteArrayOutputStream.close();
            return base64;
        } catch (Exception e) {
            Log.e("PatientDetail", "Base64编码失败: " + e.getMessage());
            return null;
        }
    }

    // 新增：Base64解码方法
    private Bitmap decodeBase64(String input) {
        byte[] decodedBytes = android.util.Base64.decode(input, 0);
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            try {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);

                // 添加图片选项来减少内存使用
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = 2; // 缩小图片
                options.inPreferredConfig = Bitmap.Config.RGB_565; // 使用更少内存的配置

                Bitmap bitmap = BitmapFactory.decodeStream(inputStream, null, options);

                if (bitmap != null) {
                    if (requestCode == PICK_XRAY_IMAGE) {
                        currentXrayBitmap = bitmap;
                        imageXray.setImageBitmap(bitmap);
                        btnChangeXray.setText("更换牙X光图片");
                        btnDeleteXray.setVisibility(android.view.View.VISIBLE);
                        Toast.makeText(this, "牙X光图片已添加", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, "无法加载图片，请选择其他图片", Toast.LENGTH_SHORT).show();
                }

                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (OutOfMemoryError e) {
                Toast.makeText(this, "图片太大，请选择较小的图片", Toast.LENGTH_LONG).show();
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "处理图片时发生错误", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // 修改保存确认对话框
    private void showSaveConfirmationDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("保存患者信息")
                .setMessage("是否同时生成病历单图片并保存到相册？")
                .setPositiveButton("保存并生成病历单", (dialog, which) -> {
                    savePatient(true);
                })
                .setNegativeButton("仅保存信息", (dialog, which) -> {
                    savePatient(false);
                })
                .setNeutralButton("取消", null)
                .show();
    }

    // 修改保存方法，添加X光图片处理
    private void savePatient(boolean generateMedicalRecord) {
        String name = editTextName.getText().toString().trim();
        String phone = editTextPhone.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            Toast.makeText(this, "请输入患者姓名", Toast.LENGTH_SHORT).show();
            editTextName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(phone)) {
            Toast.makeText(this, "请输入手机号", Toast.LENGTH_SHORT).show();
            editTextPhone.requestFocus();
            return;
        }

        String digitsOnly = phone.replaceAll("[^\\d]", "");
        if (!isValidPhone(digitsOnly)) {
            Toast.makeText(this, "请输入正确的11位手机号", Toast.LENGTH_SHORT).show();
            editTextPhone.requestFocus();
            try {
                editTextPhone.setSelection(phone.length());
            } catch (Exception e) {}
            return;
        }

        // 验证牙位信息
        if (!validateToothInfo()) {
            return;
        }

        Patient patient;
        if (existingPatient != null) {
            patient = existingPatient;
        } else {
            patient = new Patient(name, digitsOnly);
        }

        patient.setName(name);
        patient.setPhone(digitsOnly);

        String ageStr = editTextAge.getText().toString().trim();
        if (!TextUtils.isEmpty(ageStr)) {
            try {
                patient.setAge(Integer.parseInt(ageStr));
            } catch (NumberFormatException e) {
                patient.setAge(null);
            }
        } else {
            patient.setAge(null);
        }

        patient.setIdCard(editTextIdCard.getText().toString().trim());
        patient.setAddress(editTextAddress.getText().toString().trim());
        patient.setMainDisease(editTextMainDisease.getText().toString().trim());
        patient.setRemarks(editTextRemarks.getText().toString().trim());

        String feeAmountStr = editTextFeeAmount.getText().toString().trim();
        if (!TextUtils.isEmpty(feeAmountStr)) {
            try {
                patient.setFeeAmount(Double.parseDouble(feeAmountStr));
            } catch (NumberFormatException e) {
                patient.setFeeAmount(null);
            }
        } else {
            patient.setFeeAmount(null);
        }

        patient.setEmergencyContact(editTextEmergencyContact.getText().toString().trim());
        patient.setEmergencyContactPhone(editTextEmergencyContactPhone.getText().toString().trim());

        // 设置牙位信息
        patient.setToothPositions(editTextToothPositions.getText().toString().trim());
        patient.setToothTreatments(editTextToothTreatments.getText().toString().trim());

        // 设置X光图片
        if (currentXrayBitmap != null) {
            String xrayBase64 = encodeToBase64(currentXrayBitmap);
            patient.setXrayImageBase64(xrayBase64);
        } else {
            patient.setXrayImageBase64("");
        }

        int selectedGenderId = radioGroupGender.getCheckedRadioButtonId();
        if (selectedGenderId == R.id.radioMale) {
            patient.setGender("male");
        } else if (selectedGenderId == R.id.radioFemale) {
            patient.setGender("female");
        } else {
            patient.setGender("");
        }

        int selectedAllergyId = radioGroupAllergy.getCheckedRadioButtonId();
        if (selectedAllergyId == R.id.radioNoAllergy) {
            patient.setDrugAllergy("none");
            patient.setDrugAllergyOthers("");
        } else if (selectedAllergyId == R.id.radioPenicillinAllergy) {
            patient.setDrugAllergy("penicillin");
            patient.setDrugAllergyOthers("");
        } else if (selectedAllergyId == R.id.radioAnestheticAllergy) {
            patient.setDrugAllergy("anesthetic");
            patient.setDrugAllergyOthers("");
        } else if (selectedAllergyId == R.id.radioOtherAllergy) {
            patient.setDrugAllergy("other");
            patient.setDrugAllergyOthers(editTextOtherAllergy.getText().toString().trim());
        }

        int selectedSystemicId = radioGroupSystemicAllergy.getCheckedRadioButtonId();
        if (selectedSystemicId == R.id.radioNoSystemicAllergy) {
            patient.setSystemicAllergy("none");
            patient.setSystemicAllergyOthers("");
        } else if (selectedSystemicId == R.id.radioHypertension) {
            patient.setSystemicAllergy("hypertension");
            patient.setSystemicAllergyOthers("");
        } else if (selectedSystemicId == R.id.radioDiabetes) {
            patient.setSystemicAllergy("diabetes");
            patient.setSystemicAllergyOthers("");
        } else if (selectedSystemicId == R.id.radioHeartDisease) {
            patient.setSystemicAllergy("heart_disease");
            patient.setSystemicAllergyOthers("");
        } else if (selectedSystemicId == R.id.radioHepatitis) {
            patient.setSystemicAllergy("hepatitis");
            patient.setSystemicAllergyOthers("");
        } else if (selectedSystemicId == R.id.radioOtherSystemicAllergy) {
            patient.setSystemicAllergy("other");
            patient.setSystemicAllergyOthers(editTextOtherSystemicAllergy.getText().toString().trim());
        }

        patient.setMedicalRecords(medicalRecords);

        final boolean shouldGenerateRecord = generateMedicalRecord;
        final Patient finalPatient = patient;

        executor.execute(() -> {
            try {
                if (existingPatient != null) {
                    patientDao.update(patient);
                } else {
                    patientDao.insert(patient);
                }

                // 如果需要生成病历单
                if (shouldGenerateRecord) {
                    boolean generated = MedicalRecordGenerator.generateAndSaveMedicalRecord(
                            PatientDetailActivity.this, finalPatient);

                    runOnUiThread(() -> {
                        String message = "患者信息保存成功";
                        if (generated) {
                            message += "，病历单已生成并保存到相册";
                        } else {
                            message += "，但病历单生成失败";
                        }
                        Toast.makeText(PatientDetailActivity.this, message, Toast.LENGTH_LONG).show();
                        finish();
                    });
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(PatientDetailActivity.this, "患者信息保存成功", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(PatientDetailActivity.this, "保存失败: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void loadPatientData() {
        executor.execute(() -> {
            try {
                existingPatient = patientDao.getPatientById(patientId);
                if (existingPatient != null) {
                    runOnUiThread(() -> populatePatientData());
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "加载患者数据失败", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void populatePatientData() {
        if (existingPatient == null) return;
        isFormatting = true;

        try {
            editTextName.setText(existingPatient.getName());
            String phone = existingPatient.getPhone();
            if (!TextUtils.isEmpty(phone)) {
                String cleanPhone = phone.replaceAll("[^\\d]", "");
                String formattedPhone = formatPhoneNumber(cleanPhone);
                editTextPhone.setText(formattedPhone);
                lastFormattedPhone = formattedPhone;
            } else {
                editTextPhone.setText("");
                lastFormattedPhone = "";
            }

            if (existingPatient.getAge() != null) {
                editTextAge.setText(String.valueOf(existingPatient.getAge()));
            } else {
                editTextAge.setText("");
            }

            editTextIdCard.setText(existingPatient.getIdCard() != null ? existingPatient.getIdCard() : "");
            editTextAddress.setText(existingPatient.getAddress() != null ? existingPatient.getAddress() : "");
            editTextMainDisease.setText(existingPatient.getMainDisease() != null ? existingPatient.getMainDisease() : "");
            editTextRemarks.setText(existingPatient.getRemarks() != null ? existingPatient.getRemarks() : "");

            if (existingPatient.getFeeAmount() != null) {
                editTextFeeAmount.setText(String.valueOf(existingPatient.getFeeAmount()));
            } else {
                editTextFeeAmount.setText("");
            }

            editTextEmergencyContact.setText(existingPatient.getEmergencyContact() != null ? existingPatient.getEmergencyContact() : "");
            editTextEmergencyContactPhone.setText(existingPatient.getEmergencyContactPhone() != null ? existingPatient.getEmergencyContactPhone() : "");

            // 新增牙位信息填充
            editTextToothPositions.setText(existingPatient.getToothPositions());
            editTextToothTreatments.setText(existingPatient.getToothTreatments());

            // 新增X光图片填充
            if (existingPatient.hasXrayImage()) {
                String xrayBase64 = existingPatient.getXrayImageBase64();
                currentXrayBitmap = decodeBase64(xrayBase64);
                if (currentXrayBitmap != null) {
                    imageXray.setImageBitmap(currentXrayBitmap);
                    btnChangeXray.setText("更换牙X光图片");
                    btnDeleteXray.setVisibility(android.view.View.VISIBLE);
                }
            } else {
                imageXray.setImageBitmap(createDefaultXrayBitmap());
                btnChangeXray.setText("添加牙X光图片");
                btnDeleteXray.setVisibility(android.view.View.GONE);
            }

            if (existingPatient.getGender() != null) {
                switch (existingPatient.getGender()) {
                    case "male": radioGroupGender.check(R.id.radioMale); break;
                    case "female": radioGroupGender.check(R.id.radioFemale); break;
                    default: radioGroupGender.check(R.id.radioUnknown); break;
                }
            } else {
                radioGroupGender.check(R.id.radioUnknown);
            }

            if (existingPatient.getDrugAllergy() != null) {
                switch (existingPatient.getDrugAllergy()) {
                    case "none": radioGroupAllergy.check(R.id.radioNoAllergy); break;
                    case "penicillin": radioGroupAllergy.check(R.id.radioPenicillinAllergy); break;
                    case "anesthetic": radioGroupAllergy.check(R.id.radioAnestheticAllergy); break;
                    case "other":
                        radioGroupAllergy.check(R.id.radioOtherAllergy);
                        editTextOtherAllergy.setText(existingPatient.getDrugAllergyOthers() != null ? existingPatient.getDrugAllergyOthers() : "");
                        break;
                    default: radioGroupAllergy.check(R.id.radioNoAllergy); break;
                }
            } else {
                radioGroupAllergy.check(R.id.radioNoAllergy);
            }

            if (existingPatient.getSystemicAllergy() != null) {
                switch (existingPatient.getSystemicAllergy()) {
                    case "none": radioGroupSystemicAllergy.check(R.id.radioNoSystemicAllergy); break;
                    case "hypertension": radioGroupSystemicAllergy.check(R.id.radioHypertension); break;
                    case "diabetes": radioGroupSystemicAllergy.check(R.id.radioDiabetes); break;
                    case "heart_disease": radioGroupSystemicAllergy.check(R.id.radioHeartDisease); break;
                    case "hepatitis": radioGroupSystemicAllergy.check(R.id.radioHepatitis); break;
                    case "other":
                        radioGroupSystemicAllergy.check(R.id.radioOtherSystemicAllergy);
                        editTextOtherSystemicAllergy.setText(existingPatient.getSystemicAllergyOthers() != null ? existingPatient.getSystemicAllergyOthers() : "");
                        break;
                    default: radioGroupSystemicAllergy.check(R.id.radioNoSystemicAllergy); break;
                }
            } else {
                radioGroupSystemicAllergy.check(R.id.radioNoSystemicAllergy);
            }

            if (existingPatient.getMedicalRecords() != null) {
                medicalRecords.clear();
                medicalRecords.addAll(existingPatient.getMedicalRecords());
                medicalRecordAdapter.updateMedicalRecords(medicalRecords);
            } else {
                medicalRecords.clear();
                medicalRecordAdapter.updateMedicalRecords(medicalRecords);
            }
        } finally {
            isFormatting = false;
        }
    }

    // 新增牙位信息验证方法
    private boolean validateToothInfo() {
        String positions = editTextToothPositions.getText().toString().trim();
        String treatments = editTextToothTreatments.getText().toString().trim();

        // 如果两个都为空，直接通过
        if (positions.isEmpty() && treatments.isEmpty()) {
            return true;
        }

        // 如果只有一个有值，提示错误
        if (positions.isEmpty() && !treatments.isEmpty()) {
            Toast.makeText(this, "请填写对应的牙位信息", Toast.LENGTH_SHORT).show();
            editTextToothPositions.requestFocus();
            return false;
        }

        if (!positions.isEmpty() && treatments.isEmpty()) {
            Toast.makeText(this, "请填写对应的治疗方式", Toast.LENGTH_SHORT).show();
            editTextToothTreatments.requestFocus();
            return false;
        }

        // 只检查数量匹配，不验证具体格式
        if (!positions.isEmpty() && !treatments.isEmpty()) {
            String[] positionArray = positions.split(",");
            String[] treatmentArray = treatments.split(",");

            if (positionArray.length != treatmentArray.length) {
                Toast.makeText(this,
                        "牙位和治疗方式数量不匹配\n" +
                                "请确保每个牙位都有对应的治疗方式",
                        Toast.LENGTH_LONG).show();
                return false;
            }
        }

        return true;
    }

    private void addMedicalRecord() {
        // 获取用户输入的治疗方案
        String mainDisease = editTextMainDisease.getText().toString().trim();

        // 根据治疗方案内容生成病情描述和治疗方法
        String condition;
        String treatment;

        if (TextUtils.isEmpty(mainDisease)) {
            // 如果治疗方案为空，显示"无"
            condition = "治疗方案";
            treatment = "无";
        } else {
            // 如果治疗方案有内容，使用用户输入的内容
            condition = "治疗方案";
            treatment = mainDisease;
        }

        // 创建就诊记录
        MedicalRecord record = new MedicalRecord(new Date(), condition, treatment);
        medicalRecords.add(record);
        medicalRecordAdapter.updateMedicalRecords(medicalRecords);

        Toast.makeText(this, "已添加就诊记录", Toast.LENGTH_SHORT).show();
    }

    private boolean isValidPhone(String phone) {
        if (TextUtils.isEmpty(phone)) return false;
        return phone.matches("^1[3-9][0-9]{9}$");
    }

    @Override
    protected void onDestroy() {
        Log.d("PatientDetail", "=== onDestroy开始 ===");
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
        // 回收Bitmap资源
        if (currentXrayBitmap != null && !currentXrayBitmap.isRecycled()) {
            currentXrayBitmap.recycle();
        }
        Log.d("PatientDetail", "=== onDestroy完成 ===");
    }
}