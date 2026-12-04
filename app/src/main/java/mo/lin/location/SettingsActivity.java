package mo.lin.location;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import mo.lin.location.settings.SettingsStore;
import mo.lin.location.ui.SettingRowView;
import mo.lin.location.utils.GoUtils;

import java.io.File;

/**
 * 设置页：md3 卡片分组，替代旧的 PreferenceFragment。
 */
public class SettingsActivity extends BaseActivity {

    private SettingsStore mStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        mStore = new SettingsStore(this);
        mStore.ensureDefaults();


        applyPageInset(R.id.settings_root);

        com.google.android.material.button.MaterialButton back = findViewById(R.id.btn_back);
        if (back != null) {
            back.setOnClickListener(v -> finish());
        }

        initMoveGroup();
        initOffsetGroup();
        initRecordGroup();
        initAboutGroup();

        // 每组最后一行不画分割线，避免和卡片底边框重叠
        hideLastDivider(findViewById(R.id.group_move));
        hideLastDivider(findViewById(R.id.group_offset));
        hideLastDivider(findViewById(R.id.group_record));

    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void initMoveGroup() {
        LinearLayout group = findViewById(R.id.group_move);
        if (group == null) {
            return;
        }

        addNumberRow(group, SettingsStore.KEY_WALK, getString(R.string.setting_walk), "1.2", R.drawable.ic_walk);
        addNumberRow(group, SettingsStore.KEY_RUN, getString(R.string.setting_run), "3.6", R.drawable.ic_run);
        addNumberRow(group, SettingsStore.KEY_BIKE, getString(R.string.setting_bike), "10.0", R.drawable.ic_bike);
        addNumberRow(group, SettingsStore.KEY_ALTITUDE, getString(R.string.setting_altitude), "55.0", R.drawable.ic_up);

        SwitchMaterial switchHideJoystick = addSwitchRow(group, getString(R.string.setting_hide_joystick),
                getString(R.string.setting_hide_joystick_summary), SettingsStore.KEY_HIDE_JOYSTICK,
                false, R.drawable.ic_position);
        if (switchHideJoystick != null) {
            switchHideJoystick.setOnCheckedChangeListener((buttonView, isChecked) ->
                    mStore.putBoolean(SettingsStore.KEY_HIDE_JOYSTICK, isChecked));
        }
    }

    private void initOffsetGroup() {
        LinearLayout group = findViewById(R.id.group_offset);
        if (group == null) {
            return;
        }

        SwitchMaterial switchOffset = addSwitchRow(group, getString(R.string.setting_random_offset),
                getString(R.string.setting_random_offset_summary), SettingsStore.KEY_RANDOM_OFFSET,
                false, R.drawable.ic_left);
        if (switchOffset != null) {
            switchOffset.setOnCheckedChangeListener((buttonView, isChecked) ->
                    mStore.putBoolean(SettingsStore.KEY_RANDOM_OFFSET, isChecked));
        }

        addNumberRow(group, SettingsStore.KEY_LAT_MAX_OFFSET,
                getString(R.string.setting_lat_max_offset), "10.0", R.drawable.ic_move);
        addNumberRow(group, SettingsStore.KEY_LON_MAX_OFFSET,
                getString(R.string.setting_lon_max_offset), "10.0", R.drawable.ic_move);
    }

    private void initRecordGroup() {
        LinearLayout group = findViewById(R.id.group_record);
        if (group == null) {
            return;
        }

        SwitchMaterial switchLog = addSwitchRow(group, getString(R.string.setting_log_off), null,
                SettingsStore.KEY_LOG_OFF, false, R.drawable.ic_msg);
        if (switchLog != null) {
            switchLog.setOnCheckedChangeListener((buttonView, isChecked) ->
                    mStore.putBoolean(SettingsStore.KEY_LOG_OFF, isChecked));
        }

        addNumberRow(group, SettingsStore.KEY_HISTORY_EXPIRATION,
                getString(R.string.setting_history_expiration), "7", R.drawable.ic_date);

        // 打开日志：交给系统应用选择器，用别的应用查看 GMLocation.log
        SettingRowView rowOpenLog = addRow(group, getString(R.string.setting_open_log),
                getString(R.string.setting_open_log_summary), R.drawable.ic_msg, null);
        if (rowOpenLog != null) {
            rowOpenLog.setOnClickListener(v -> openLogFile());
        }
    }

    /**
     * 打开日志：把 Logs/GMLocation.log 以 content:// 交给系统「应用选择器」打开。
     */
    private void openLogFile() {
        File logDir = getExternalFilesDir("Logs");
        File logFile = logDir == null ? null : new File(logDir, GoApplication.LOG_FILE_NAME);
        if (logFile == null || !logFile.exists()) {
            GoUtils.DisplayToast(this, getString(R.string.setting_log_not_found));
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", logFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "text/plain");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, getString(R.string.setting_open_log)));
        } catch (Exception e) {
            GoUtils.DisplayToast(this, getString(R.string.setting_log_not_found));
        }
    }

    private void initAboutGroup() {
        SettingRowView rowVersion = findViewById(R.id.row_version);
        if (rowVersion != null) {
            rowVersion.setIcon(R.drawable.ic_msg);
        }
        if (rowVersion == null) {
            return;
        }
        rowVersion.setTitle(getString(R.string.setting_version));
        String versionName = GoUtils.getVersionName(this);
        rowVersion.setValue(versionName == null ? "未知" : versionName);
        rowVersion.setChevronVisible(false);
        rowVersion.setDividerVisible(false);
    }

    /**
     * 新行加入前，先把上一行的分割线收掉，避免每组最后一条线与卡片底边框重叠。
     */
    private void hideLastDivider(LinearLayout parent) {
        if (parent.getChildCount() == 0) {
            return;
        }
        android.view.View last = parent.getChildAt(parent.getChildCount() - 1);
        if (last instanceof SettingRowView) {
            ((SettingRowView) last).setDividerVisible(false);
        }
    }

    private SettingRowView addRow(LinearLayout parent, String title, String summary,
                                  int iconRes, CharSequence value) {
        hideLastDivider(parent);
        SettingRowView row = new SettingRowView(this);
        row.setIcon(iconRes);
        row.setTitle(title);
        row.setSummary(summary);
        row.setValue(value);
        row.setChevronVisible(true);
        row.setDividerVisible(parent.getChildCount() > 0);
        parent.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void addNumberRow(LinearLayout parent, String key, String title,
                              String defaultValue, int iconRes) {
        final SettingRowView row = addRow(parent, title, null, iconRes,
                mStore.getString(key, defaultValue));
        if (row == null) {
            return;
        }
        row.setOnClickListener(v -> showNumberDialog(key, title, defaultValue, row));
    }

    private SwitchMaterial addSwitchRow(LinearLayout parent, String title, String summary,
                                        String key, boolean defaultValue, int iconRes) {
        hideLastDivider(parent);
        SettingRowView row = new SettingRowView(this);
        row.setIcon(iconRes);
        row.setTitle(title);
        row.setSummary(summary);
        row.setChevronVisible(false);
        row.setDividerVisible(parent.getChildCount() > 0);
        parent.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 用一行包裹开关：复用行布局后追加一个 MaterialSwitch 到右侧
        SwitchMaterial toggle = new SwitchMaterial(this);
        toggle.setChecked(mStore.getBoolean(key, defaultValue));
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> mStore.putBoolean(key, isChecked));

        android.view.ViewGroup parentRow = (android.view.ViewGroup) row.getChildAt(0);
        if (parentRow != null) {
            parentRow.addView(toggle, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
        return toggle;
    }

    /**
     * 数值编辑：md3 底部弹层，校验非空与数字。
     */
    private void showNumberDialog(String key, String title, String defaultValue, SettingRowView row) {
        final com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (getResources().getDisplayMetrics().density * 20);
        container.setPadding(padding, padding, padding, padding);

        android.widget.TextView label = new android.widget.TextView(this);
        label.setText(title);
        label.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
        container.addView(label);

        com.google.android.material.textfield.TextInputLayout inputLayout =
                new com.google.android.material.textfield.TextInputLayout(this,
                        null, com.google.android.material.R.attr.textInputOutlinedStyle);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = padding;
        container.addView(inputLayout, lp);

        final TextInputEditText editText = new TextInputEditText(inputLayout.getContext());
        editText.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        editText.setText(mStore.getString(key, defaultValue));
        editText.setSelection(editText.length());
        inputLayout.addView(editText);

        LinearLayout buttonBar = new LinearLayout(this);
        buttonBar.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = padding;
        container.addView(buttonBar, barLp);

        com.google.android.material.button.MaterialButton cancel =
                new com.google.android.material.button.MaterialButton(this, null, 
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
        cancel.setText(getString(R.string.gm_cancel));
        buttonBar.addView(cancel, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        cancel.setOnClickListener(v -> dialog.dismiss());

        com.google.android.material.button.MaterialButton ok =
                new com.google.android.material.button.MaterialButton(this);
        ok.setText(getString(R.string.gm_ok));
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        okLp.leftMargin = padding / 2;
        buttonBar.addView(ok, okLp);
        ok.setOnClickListener(v -> {
            String value = editText.getText() == null ? "" : editText.getText().toString().trim();
            if (value.isEmpty()) {
                GoUtils.DisplayToast(this, getString(R.string.app_error_input_null));
                return;
            }
            try {
                Double.parseDouble(value);
            } catch (NumberFormatException e) {
                GoUtils.DisplayToast(this, getString(R.string.app_error_input));
                return;
            }
            mStore.putString(key, value);
            if (row != null) {
                row.setValue(value);
            }
            dialog.dismiss();
        });

        dialog.setContentView(container);
        dialog.show();
    }

}
