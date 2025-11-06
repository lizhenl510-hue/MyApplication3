package com.example.myapplication3;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class FullScreenImageActivity extends AppCompatActivity {

    private ZoomableImageView fullScreenImageView;
    private View rootLayout;
    private Button btnReset;
    private static final String TAG = "FullScreenImageActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_full_screen_image);

        Log.d(TAG, "=== FullScreenImageActivity 开始创建 ===");

        fullScreenImageView = findViewById(R.id.fullScreenImageView);
        TextView titleTextView = findViewById(R.id.titleTextView);
        rootLayout = findViewById(R.id.fullScreenLayout);
        btnReset = findViewById(R.id.btnReset);

        String imageBase64 = getIntent().getStringExtra("image_data");
        String title = getIntent().getStringExtra("image_title");

        Log.d(TAG, "接收到数据 - imageBase64: " + (imageBase64 != null ? imageBase64.length() + " 字符" : "null"));
        Log.d(TAG, "标题: " + title);

        if (imageBase64 != null && !imageBase64.isEmpty()) {
            try {
                Bitmap bitmap = decodeBase64(imageBase64);
                if (bitmap != null) {
                    Log.d(TAG, "图片解码成功 - 尺寸: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                    fullScreenImageView.setImageBitmap(bitmap);

                    // 添加图片设置后的回调，确保居中逻辑执行
                    fullScreenImageView.post(() -> {
                        Log.d(TAG, "ImageView尺寸: " + fullScreenImageView.getWidth() + "x" + fullScreenImageView.getHeight());
                        Log.d(TAG, "图片居中显示完成");
                    });
                } else {
                    Log.e(TAG, "图片解码失败");
                    Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "图片处理异常: " + e.getMessage(), e);
                Toast.makeText(this, "图片处理异常: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        } else {
            Log.e(TAG, "没有接收到图片数据");
            Toast.makeText(this, "没有图片数据", Toast.LENGTH_SHORT).show();
        }

        if (title != null) {
            titleTextView.setText(title);
        } else {
            titleTextView.setText("牙X光片");
        }

        // 设置点击事件
        setupClickListeners();

        Log.d(TAG, "=== FullScreenImageActivity 创建完成 ===");
    }

    private void setupClickListeners() {
        // 点击任意位置关闭全屏界面
        rootLayout.setOnClickListener(v -> {
            Log.d(TAG, "点击背景，关闭界面");
            finish();
        });

        // 重置按钮点击事件
        btnReset.setOnClickListener(v -> {
            Log.d(TAG, "点击重置按钮");
            if (fullScreenImageView != null) {
                fullScreenImageView.resetZoom();
                Toast.makeText(this, "已重置到原始大小", Toast.LENGTH_SHORT).show();
            }
        });

        // 图片点击事件（防止事件冒泡）
        fullScreenImageView.setOnClickListener(v -> {
            Log.d(TAG, "点击图片区域");
            // 不处理，防止触发背景点击事件
        });
    }

    private Bitmap decodeBase64(String input) {
        try {
            Log.d(TAG, "开始解码Base64图片数据");
            byte[] decodedBytes = Base64.decode(input, 0);
            Log.d(TAG, "Base64解码完成，字节数: " + decodedBytes.length);

            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
            if (bitmap != null) {
                Log.d(TAG, "Bitmap创建成功");
            } else {
                Log.e(TAG, "Bitmap创建失败");
            }
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "Base64解码异常: " + e.getMessage(), e);
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "=== FullScreenImageActivity 销毁 ===");
        // 清理资源
        if (fullScreenImageView != null) {
            fullScreenImageView.setImageBitmap(null);
        }
    }
}