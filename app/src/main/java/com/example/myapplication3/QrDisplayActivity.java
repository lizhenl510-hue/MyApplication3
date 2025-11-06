package com.example.myapplication3;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class QrDisplayActivity extends AppCompatActivity {

    private ImageView imageWechatQr, imageAlipayQr;
    private Button btnChangeWechatQr, btnChangeAlipayQr;

    private static final int PICK_WECHAT_QR_IMAGE = 100;
    private static final int PICK_ALIPAY_QR_IMAGE = 101;
    private static final String PREFS_NAME = "QrCodesPrefs";
    private static final String WECHAT_QR_KEY = "wechat_qr";
    private static final String ALIPAY_QR_KEY = "alipay_qr";

    private Bitmap currentWechatBitmap, currentAlipayBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_display);

        initViews();
        loadSavedQrCodes();
        setupClickListeners();

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
    }

    private void initViews() {
        imageWechatQr = findViewById(R.id.imageWechatQr);
        imageAlipayQr = findViewById(R.id.imageAlipayQr);
        btnChangeWechatQr = findViewById(R.id.btnChangeWechatQr);
        btnChangeAlipayQr = findViewById(R.id.btnChangeAlipayQr);
    }

    private void setupClickListeners() {
        btnChangeWechatQr.setOnClickListener(v -> changeQrCode(PICK_WECHAT_QR_IMAGE));
        btnChangeAlipayQr.setOnClickListener(v -> changeQrCode(PICK_ALIPAY_QR_IMAGE));

        // 完全禁用二维码图片的所有点击和触摸事件
        disableImageTouchEvents();
    }

    private void disableImageTouchEvents() {
        // 设置点击事件为空，不做任何处理
        imageWechatQr.setOnClickListener(null);
        imageAlipayQr.setOnClickListener(null);

        // 设置长按事件为空，不做任何处理
        imageWechatQr.setOnLongClickListener(null);
        imageAlipayQr.setOnLongClickListener(null);

        // 可选：设置图片为不可点击，确保不会响应任何触摸事件
        imageWechatQr.setClickable(false);
        imageAlipayQr.setClickable(false);

        // 可选：设置图片为不可聚焦，确保不会响应任何触摸事件
        imageWechatQr.setFocusable(false);
        imageAlipayQr.setFocusable(false);
    }

    private void loadSavedQrCodes() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        String wechatQrString = prefs.getString(WECHAT_QR_KEY, null);
        if (wechatQrString != null) {
            currentWechatBitmap = decodeBase64(wechatQrString);
            imageWechatQr.setImageBitmap(currentWechatBitmap);
        } else {
            currentWechatBitmap = createDefaultQrBitmap();
            imageWechatQr.setImageBitmap(currentWechatBitmap);
        }

        String alipayQrString = prefs.getString(ALIPAY_QR_KEY, null);
        if (alipayQrString != null) {
            currentAlipayBitmap = decodeBase64(alipayQrString);
            imageAlipayQr.setImageBitmap(currentAlipayBitmap);
        } else {
            currentAlipayBitmap = createDefaultQrBitmap();
            imageAlipayQr.setImageBitmap(currentAlipayBitmap);
        }
    }

    private Bitmap createDefaultQrBitmap() {
        int size = 500;
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(getResources().getColor(android.R.color.white));
        return bitmap;
    }

    private void changeQrCode(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "选择收款码图片"), requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            try {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

                if (bitmap != null) {
                    if (requestCode == PICK_WECHAT_QR_IMAGE) {
                        currentWechatBitmap = bitmap;
                        imageWechatQr.setImageBitmap(bitmap);
                        saveQrCodeToPrefs(WECHAT_QR_KEY, bitmap);
                        Toast.makeText(this, "微信收款码已更新", Toast.LENGTH_SHORT).show();
                    } else if (requestCode == PICK_ALIPAY_QR_IMAGE) {
                        currentAlipayBitmap = bitmap;
                        imageAlipayQr.setImageBitmap(bitmap);
                        saveQrCodeToPrefs(ALIPAY_QR_KEY, bitmap);
                        Toast.makeText(this, "支付宝收款码已更新", Toast.LENGTH_SHORT).show();
                    }
                }

                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveQrCodeToPrefs(String key, Bitmap bitmap) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        String encodedImage = encodeToBase64(bitmap);
        editor.putString(key, encodedImage);
        editor.apply();
    }

    private String encodeToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    private Bitmap decodeBase64(String input) {
        byte[] decodedBytes = Base64.decode(input, 0);
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (currentWechatBitmap != null && !currentWechatBitmap.isRecycled()) {
            currentWechatBitmap.recycle();
        }
        if (currentAlipayBitmap != null && !currentAlipayBitmap.isRecycled()) {
            currentAlipayBitmap.recycle();
        }
    }
}