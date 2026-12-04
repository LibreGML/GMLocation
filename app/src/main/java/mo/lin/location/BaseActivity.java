package mo.lin.location;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * 所有页面的基类：统一开启边到边显示，并给顶栏补齐状态栏 / 刘海内边距。
 */
public class BaseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
    }

    /**
     * 整页滚动页：给滚动容器补上状态栏与手势条内边距，保证返回按钮不被状态栏压住。
     */
    protected void applyPageInset(@IdRes int scrollId) {
        final View scroll = findViewById(scrollId);
        if (scroll == null) {
            return;
        }
        final int basePaddingTop = scroll.getPaddingTop();
        final int basePaddingBottom = scroll.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(v.getPaddingLeft(), basePaddingTop + bars.top,
                    v.getPaddingRight(), basePaddingBottom + bars.bottom);
            return windowInsets;
        });
    }

    /**
     * 让内容避开底部手势导航条。
     */
    protected void applyBottomInset(@IdRes int viewId) {
        final View view = findViewById(viewId);
        if (view == null) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets nav = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    v.getPaddingBottom() + nav.bottom);
            return windowInsets;
        });
    }

    /**
     * 让工具栏避开状态栏与刘海，避免标题被压住。
     */
    protected void applyTopInset(@IdRes int toolbarId) {
        final View toolbar = findViewById(toolbarId);
        if (toolbar == null) {
            return;
        }
        final int baseHeight = toolbar.getLayoutParams() != null
                ? toolbar.getLayoutParams().height : 0;

        ViewCompat.setOnApplyWindowInsetsListener(toolbar, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            // 固定高度的工具栏要同时把高度加上去，否则内容会被状态栏压住
            if (baseHeight > 0) {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                lp.height = baseHeight + bars.top;
                v.setLayoutParams(lp);
            }
            v.setPadding(v.getPaddingLeft(), bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return windowInsets;
        });
    }
}
