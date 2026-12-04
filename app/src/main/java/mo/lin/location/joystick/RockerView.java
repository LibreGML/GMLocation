package mo.lin.location.joystick;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import mo.lin.location.R;

public class RockerView extends View {
    private Paint outerCirclePaint;
    private Paint outerStrokePaint;
    private Paint innerCirclePaint;
    private Paint innerIconPaint;
    private int iconSize;
    /** 内圆中心x坐标 */
    private float innerCenterX;
    /** 内圆中心y坐标 */
    private float innerCenterY;
    /** view中心点x坐标 */
    private float viewCenterX;
    /** view中心点y左边 */
    private float viewCenterY;
    /** 外圆半径 */
    private int outerCircleRadius;
    /** 内圆半径 */
    private int innerCircleRadius;

    private Bitmap mRockerBitmap = null;
    private boolean isAuto = false;
    private boolean isClick = false;

    private RockerViewClickListener mListener;
    private final Context mContext;

    private Rect srcRect = null;
    private Rect dstRect = null;

    public RockerView(Context context) {
        super(context);
        mContext = context;
        init();
    }

    public RockerView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mContext = context;
        init();
    }

    private void init() {
        // 小球用柔和的阴影，需要软件层渲染
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        outerCirclePaint = new Paint();
        outerCirclePaint.setColor(ContextCompat.getColor(mContext, R.color.gm_primary));
        outerCirclePaint.setAlpha(44);
        outerCirclePaint.setAntiAlias(true);

        outerStrokePaint = new Paint();
        outerStrokePaint.setColor(ContextCompat.getColor(mContext, R.color.gm_primary));
        outerStrokePaint.setAlpha(120);
        outerStrokePaint.setStyle(Paint.Style.STROKE);
        outerStrokePaint.setStrokeWidth(1.6f);
        outerStrokePaint.setAntiAlias(true);

        innerCirclePaint = new Paint();
        innerCirclePaint.setColor(ContextCompat.getColor(mContext, R.color.gm_glass_dark));
        innerCirclePaint.setAlpha(255);
        innerCirclePaint.setAntiAlias(true);
        innerCirclePaint.setShadowLayer(6f, 0f, 2f, 0x33000000);

        innerIconPaint = new Paint();
        innerIconPaint.setAlpha(255);
        innerIconPaint.setAntiAlias(true);
        innerIconPaint.setFilterBitmap(true);

        isAuto = true;
        // 默认自动跟随 = 未锁定：白色开锁图标
        Bitmap bitmap = getBitmap(getContext(), R.drawable.ic_lock_open);
        mRockerBitmap = bitmap == null ? null : scaleBitmap(bitmap);
        if (mRockerBitmap != null) {
            srcRect = new Rect(0, 0, mRockerBitmap.getWidth(), mRockerBitmap.getHeight());
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        int measuredSize = getMeasuredWidth();
        if (measuredSize <= 0 || dstRect != null) {
            // 尚未完成一次有效测量（或已经测量过），不要用 0 尺寸计算半径，否则后面会除 0/绘制异常
            return;
        }

        if (dstRect == null) {      // 只需要测量一次即可
            int size = measuredSize;
            setMeasuredDimension(size, size);

            innerCenterX = (float)size / 2;
            innerCenterY = (float)size / 2;
            viewCenterX = (float)size / 2;
            viewCenterY = (float)size / 2;
            outerCircleRadius = size / 2;
            innerCircleRadius = (int) (size * 0.27f);
            iconSize = (int) (size * 0.15f);
            if (mRockerBitmap != null && !mRockerBitmap.isRecycled()) {
                dstRect = new Rect(
                        (int) (innerCenterX - iconSize / 2f),
                        (int) (innerCenterY - iconSize / 2f),
                        (int) (innerCenterX + iconSize / 2f),
                        (int) (innerCenterY + iconSize / 2f));
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        /* 摇杆由三部分组成：淡蓝底盘、圆润描边、可拖动的白色小球 */
        canvas.drawCircle(viewCenterX, viewCenterY, outerCircleRadius - 0.8f, outerCirclePaint);
        canvas.drawCircle(viewCenterX, viewCenterY, outerCircleRadius - 1.6f, outerStrokePaint);
        canvas.drawCircle(innerCenterX, innerCenterY, innerCircleRadius, innerCirclePaint);
        if (mRockerBitmap != null && !mRockerBitmap.isRecycled() && srcRect != null && dstRect != null) {
            canvas.drawBitmap(mRockerBitmap, srcRect, dstRect, innerIconPaint);
        }
    }

    @Override
    public boolean performClick() {
        // Calls the super implementation, which generates an AccessibilityEvent
        // and calls the onClick() listener on the view, if any
        super.performClick();

        // Handle the action for the custom click here

        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                /* 如果初始点击位置 不再内圆中,返回 false 将不再继续处理后续事件 */
                if (event.getX() < innerCenterX - innerCircleRadius || event.getX() > innerCenterX + innerCircleRadius
                || event.getY() < innerCenterY - innerCircleRadius || event.getY() > innerCenterY + innerCircleRadius)
                {
                    return true;
                }
                isClick = true;
                break;
            case MotionEvent.ACTION_MOVE:
                moveToPosition(event.getX(), event.getY());
                isClick = false;
                break;
            case MotionEvent.ACTION_UP:
                if (isClick) {
                    isClick = false;
                    toggleLockCtrl();
                    invalidate();
                }
                if (!isAuto) {
                    moveToPosition(viewCenterX, viewCenterY);
                }
                performClick();
                break;
        }

        return true;
    }

    private void moveToPosition(float x, float y) {
        float distance = (float) Math.sqrt(Math.pow(x-viewCenterX, 2) + Math.pow(y-viewCenterY, 2)); //触摸点与view中心距离

        if (distance < outerCircleRadius-innerCircleRadius) {
            //在自由域之内，触摸点实时作为内圆圆心
            innerCenterX = x;
            innerCenterY = y;
        } else {
            //在自由域之外，内圆圆心在触摸点与外圆圆心的线段上
            int innerDistance = outerCircleRadius-innerCircleRadius;  //内圆圆心到中心点距离
            //相似三角形的性质，两个相似三角形各边比例相等得到等式
            if (distance > 0 && innerDistance > 0) {
                innerCenterX = (x-viewCenterX)*innerDistance/distance + viewCenterX;
                innerCenterY = (y-viewCenterY)*innerDistance/distance + viewCenterY;
            }
        }

        if (mRockerBitmap == null || mRockerBitmap.isRecycled()) {
            invalidate();
            return;
        }

        dstRect = new Rect(
                (int) (innerCenterX - iconSize / 2f),
                (int) (innerCenterY - iconSize / 2f),
                (int) (innerCenterX + iconSize / 2f),
                (int) (innerCenterY + iconSize / 2f));

        invalidate();
        double angle = Math.toDegrees(Math.atan2((innerCenterX - viewCenterX), (innerCenterY-viewCenterY))) - 90;
        int freeRadius = outerCircleRadius - innerCircleRadius;
        double r = freeRadius <= 0 ? 0 : Math.sqrt(Math.pow(innerCenterX - viewCenterX, 2) + Math.pow(innerCenterY-viewCenterY, 2)) / freeRadius;
        if (mListener != null) {
            mListener.clickAngleInfo(true, angle, r);
        }
    }

    private static Bitmap getBitmap(VectorDrawable vectorDrawable) {
        Bitmap bitmap = Bitmap.createBitmap(vectorDrawable.getIntrinsicWidth(),
                vectorDrawable.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        vectorDrawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        vectorDrawable.draw(canvas);
        return bitmap;
    }

    private static Bitmap getBitmap(Context context, int drawableId) {
        Drawable drawable = ContextCompat.getDrawable(context, drawableId);
        if (drawable instanceof BitmapDrawable) {
            return BitmapFactory.decodeResource(context.getResources(), drawableId);
        } else if (drawable instanceof VectorDrawable) {
            return getBitmap((VectorDrawable) drawable);
        } else {
            // 图标类型不支持时不要让摇杆初始化崩溃
            return null;
        }
    }

    private Bitmap scaleBitmap(Bitmap bitmap) {
        Matrix mMatrix = new Matrix();
        mMatrix.postScale(0.45f,0.45f);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), mMatrix,true);
    }

    private void toggleLockCtrl() {
        Bitmap bitmap;

        isAuto = !isAuto;

        if (isAuto) {
            // 自动跟随（未锁定）：白色开锁
            bitmap = getBitmap(getContext(), R.drawable.ic_lock_open);
        } else {
            // 已锁定：雾蓝闭锁
            bitmap = getBitmap(getContext(), R.drawable.ic_lock_close);
        }
        
        if (mRockerBitmap != null) {
            mRockerBitmap.recycle();
        }
        mRockerBitmap = bitmap == null ? null : scaleBitmap(bitmap);
        if (mRockerBitmap == null) {
            srcRect = null;
            dstRect = null;
            return;
        }

        srcRect = new Rect(0, 0, mRockerBitmap.getWidth(), mRockerBitmap.getHeight());
        dstRect = new Rect(
                (int) (innerCenterX - iconSize / 2f),
                (int) (innerCenterY - iconSize / 2f),
                (int) (innerCenterX + iconSize / 2f),
                (int) (innerCenterY + iconSize / 2f));
    }

    public void setListener(RockerViewClickListener mListener) {
        this.mListener = mListener;
    }

    public interface RockerViewClickListener {
        /**
         * 点击的角度信息
         */
        void clickAngleInfo(boolean auto, double angle, double r);
    }
}
