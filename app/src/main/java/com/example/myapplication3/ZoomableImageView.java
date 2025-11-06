package com.example.myapplication3;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;
import android.util.Log;

public class ZoomableImageView extends ImageView {

    private Matrix matrix = new Matrix();
    private ScaleGestureDetector scaleGestureDetector;
    private PointF lastTouch = new PointF();
    private float[] matrixValues = new float[9];

    // 缩放参数
    private float scaleFactor = 1.0f;
    private static final float MIN_SCALE = 1.0f;
    private static final float MAX_SCALE = 5.0f;

    // 拖动参数
    private boolean isDragging = false;
    private boolean isInitialized = false;

    public ZoomableImageView(Context context) {
        super(context);
        init(context);
    }

    public ZoomableImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ZoomableImageView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);
        scaleGestureDetector = new ScaleGestureDetector(context, new ScaleListener());
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed && !isInitialized) {
            // 视图布局完成后，居中显示图片
            centerImage();
            isInitialized = true;
        }
    }

    @Override
    public void setImageBitmap(android.graphics.Bitmap bm) {
        super.setImageBitmap(bm);
        // 图片设置完成后，重新居中
        post(() -> {
            centerImage();
            isInitialized = true;
        });
    }

    /**
     * 居中显示图片
     */
    private void centerImage() {
        if (getDrawable() == null) {
            return;
        }

        // 获取图片的原始尺寸
        int drawableWidth = getDrawable().getIntrinsicWidth();
        int drawableHeight = getDrawable().getIntrinsicHeight();

        // 获取ImageView的尺寸
        int viewWidth = getWidth();
        int viewHeight = getHeight();

        if (drawableWidth <= 0 || drawableHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) {
            return;
        }

        // 计算适合的缩放比例（保持图片完整显示）
        float scale = Math.min((float) viewWidth / drawableWidth,
                (float) viewHeight / drawableHeight);
        scale = Math.min(scale, 1.0f); // 确保不放大，只缩小以适应屏幕

        // 计算平移距离以使图片居中
        float translateX = (viewWidth - drawableWidth * scale) / 2f;
        float translateY = (viewHeight - drawableHeight * scale) / 2f;

        // 应用变换矩阵
        matrix.reset();
        matrix.postScale(scale, scale);
        matrix.postTranslate(translateX, translateY);

        scaleFactor = scale; // 更新当前缩放因子

        setImageMatrix(matrix);
        invalidate();

        Log.d("ZoomableImageView", "图片居中完成 - 缩放: " + scale +
                ", 平移: (" + translateX + ", " + translateY + ")");
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleGestureDetector.onTouchEvent(event);

        PointF currentTouch = new PointF(event.getX(), event.getY());

        switch (event.getAction() & MotionEvent.ACTION_MASK) {
            case MotionEvent.ACTION_DOWN:
                lastTouch.set(currentTouch);
                isDragging = true;
                break;

            case MotionEvent.ACTION_POINTER_DOWN:
                // 多指触摸开始，停止拖动
                isDragging = false;
                break;

            case MotionEvent.ACTION_MOVE:
                if (isDragging && !scaleGestureDetector.isInProgress()) {
                    float deltaX = currentTouch.x - lastTouch.x;
                    float deltaY = currentTouch.y - lastTouch.y;

                    matrix.getValues(matrixValues);
                    float currentScale = matrixValues[Matrix.MSCALE_X];

                    // 只有在缩放状态下才允许拖动
                    if (currentScale > MIN_SCALE) {
                        matrix.postTranslate(deltaX, deltaY);
                        setImageMatrix(matrix);
                        performBoundaryCheck(); // 实时边界检查
                    }
                }
                lastTouch.set(currentTouch);
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                isDragging = false;
                performBoundaryCheck(); // 最终边界检查
                break;
        }

        return true;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float previousScale = scaleFactor;
            scaleFactor *= detector.getScaleFactor();
            scaleFactor = Math.max(MIN_SCALE, Math.min(scaleFactor, MAX_SCALE));

            float scaleChange = scaleFactor / previousScale;

            // 以手势焦点为中心进行缩放
            matrix.postScale(scaleChange, scaleChange, detector.getFocusX(), detector.getFocusY());
            setImageMatrix(matrix);

            // 缩放时也进行边界检查
            performBoundaryCheck();
            return true;
        }

        @Override
        public boolean onScaleBegin(ScaleGestureDetector detector) {
            return true;
        }

        @Override
        public void onScaleEnd(ScaleGestureDetector detector) {
            performBoundaryCheck();
        }
    }

    /**
     * 边界检查，防止图片移出屏幕
     */
    private void performBoundaryCheck() {
        if (getDrawable() == null) return;

        RectF drawableRect = new RectF(0, 0, getDrawable().getIntrinsicWidth(), getDrawable().getIntrinsicHeight());
        matrix.mapRect(drawableRect);

        float offsetX = 0;
        float offsetY = 0;

        int viewWidth = getWidth();
        int viewHeight = getHeight();

        // 检查左右边界
        if (drawableRect.width() > viewWidth) {
            if (drawableRect.left > 0) {
                offsetX = -drawableRect.left;
            } else if (drawableRect.right < viewWidth) {
                offsetX = viewWidth - drawableRect.right;
            }
        } else {
            // 图片宽度小于视图宽度，居中显示
            offsetX = (viewWidth - drawableRect.width()) / 2 - drawableRect.left;
        }

        // 检查上下边界
        if (drawableRect.height() > viewHeight) {
            if (drawableRect.top > 0) {
                offsetY = -drawableRect.top;
            } else if (drawableRect.bottom < viewHeight) {
                offsetY = viewHeight - drawableRect.bottom;
            }
        } else {
            // 图片高度小于视图高度，居中显示
            offsetY = (viewHeight - drawableRect.height()) / 2 - drawableRect.top;
        }

        // 应用边界修正
        if (offsetX != 0 || offsetY != 0) {
            matrix.postTranslate(offsetX, offsetY);
            setImageMatrix(matrix);
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // 尺寸变化时重新居中
        post(() -> centerImage());
    }

    /**
     * 重置图片到初始居中状态
     */
    public void resetZoom() {
        centerImage();
        Log.d("ZoomableImageView", "重置图片到居中状态");
    }

    /**
     * 获取当前缩放级别
     */
    public float getScaleFactor() {
        return scaleFactor;
    }
}