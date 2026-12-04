package mo.lin.location.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import mo.lin.location.R;

/**
 * 设置页的一行：左侧圆形图标底 + 标题 + 当前值 + 尾部箭头（截图样式）。
 */
public class SettingRowView extends LinearLayout {

    private final FrameLayout mIconFrame;
    private final ImageView mIcon;
    private final TextView mTitle;
    private final TextView mSummary;
    private final TextView mValue;
    private final ImageView mChevron;
    private final View mDivider;

    public SettingRowView(Context context) {
        this(context, null);
    }

    public SettingRowView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        LayoutInflater.from(context).inflate(R.layout.setting_row, this, true);
        setOrientation(VERTICAL);

        mIconFrame = findViewById(R.id.row_icon_frame);
        mIcon = findViewById(R.id.row_icon);
        mTitle = findViewById(R.id.row_title);
        mSummary = findViewById(R.id.row_summary);
        mValue = findViewById(R.id.row_value);
        mChevron = findViewById(R.id.row_chevron);
        mDivider = findViewById(R.id.row_divider);
    }

    public void setIcon(@DrawableRes int iconRes) {
        if (mIcon == null) {
            return;
        }
        if (iconRes == 0) {
            if (mIconFrame != null) {
                mIconFrame.setVisibility(GONE);
            }
            return;
        }
        if (mIconFrame != null) {
            mIconFrame.setVisibility(VISIBLE);
        }
        mIcon.setVisibility(VISIBLE);
        mIcon.setImageResource(iconRes);
    }

    public void setTitle(CharSequence title) {
        if (mTitle != null) {
            mTitle.setText(title);
        }
    }

    public void setSummary(CharSequence summary) {
        if (mSummary == null) {
            return;
        }
        if (summary == null || summary.length() == 0) {
            mSummary.setVisibility(GONE);
        } else {
            mSummary.setVisibility(VISIBLE);
            mSummary.setText(summary);
        }
    }

    public void setValue(CharSequence value) {
        if (mValue == null) {
            return;
        }
        if (value == null || value.length() == 0) {
            mValue.setVisibility(GONE);
        } else {
            mValue.setVisibility(VISIBLE);
            mValue.setText(value);
        }
    }

    public void setChevronVisible(boolean visible) {
        if (mChevron != null) {
            mChevron.setVisibility(visible ? VISIBLE : GONE);
        }
    }

    public void setDividerVisible(boolean visible) {
        if (mDivider != null) {
            mDivider.setVisibility(visible ? VISIBLE : GONE);
        }
    }
}
