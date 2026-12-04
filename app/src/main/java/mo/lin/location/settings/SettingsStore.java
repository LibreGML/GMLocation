package mo.lin.location.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/**
 * 设置项读写：键名与默认值完全沿用旧版本，保证已有数据不丢失。
 */
public class SettingsStore {

    public static final String KEY_WALK = "setting_walk";
    public static final String KEY_RUN = "setting_run";
    public static final String KEY_BIKE = "setting_bike";
    public static final String KEY_ALTITUDE = "setting_altitude";
    public static final String KEY_RANDOM_OFFSET = "setting_random_offset";
    public static final String KEY_LAT_MAX_OFFSET = "setting_lat_max_offset";
    public static final String KEY_LON_MAX_OFFSET = "setting_lon_max_offset";
    public static final String KEY_LOG_OFF = "setting_log_off";
    public static final String KEY_HISTORY_EXPIRATION = "setting_history_expiration";
    public static final String KEY_HIDE_JOYSTICK = "setting_hide_joystick";

    public static final String DEFAULT_WALK = "1.2";
    public static final String DEFAULT_RUN = "3.6";
    public static final String DEFAULT_BIKE = "10.0";
    public static final String DEFAULT_ALTITUDE = "55.0";
    public static final String DEFAULT_RANDOM_OFFSET = "false";
    public static final String DEFAULT_MAX_OFFSET = "10.0";
    public static final String DEFAULT_LOG_OFF = "false";
    public static final String DEFAULT_HISTORY_EXPIRATION = "7";
    public static final String DEFAULT_HIDE_JOYSTICK = "false";

    private final SharedPreferences mPreferences;

    public SettingsStore(Context context) {
        mPreferences = PreferenceManager.getDefaultSharedPreferences(context);
    }

    /**
     * 首次运行时把默认值写进 SharedPreferences（替代已删除的 preferences_main.xml）。
     */
    public void ensureDefaults() {
        SharedPreferences.Editor editor = mPreferences.edit();
        editor.putString(KEY_WALK, mPreferences.getString(KEY_WALK, DEFAULT_WALK));
        editor.putString(KEY_RUN, mPreferences.getString(KEY_RUN, DEFAULT_RUN));
        editor.putString(KEY_BIKE, mPreferences.getString(KEY_BIKE, DEFAULT_BIKE));
        editor.putString(KEY_ALTITUDE, mPreferences.getString(KEY_ALTITUDE, DEFAULT_ALTITUDE));
        editor.putBoolean(KEY_RANDOM_OFFSET, mPreferences.getBoolean(KEY_RANDOM_OFFSET,
                Boolean.parseBoolean(DEFAULT_RANDOM_OFFSET)));
        editor.putString(KEY_LAT_MAX_OFFSET, mPreferences.getString(KEY_LAT_MAX_OFFSET, DEFAULT_MAX_OFFSET));
        editor.putString(KEY_LON_MAX_OFFSET, mPreferences.getString(KEY_LON_MAX_OFFSET, DEFAULT_MAX_OFFSET));
        editor.putBoolean(KEY_LOG_OFF, mPreferences.getBoolean(KEY_LOG_OFF,
                Boolean.parseBoolean(DEFAULT_LOG_OFF)));
        editor.putString(KEY_HISTORY_EXPIRATION,
                mPreferences.getString(KEY_HISTORY_EXPIRATION, DEFAULT_HISTORY_EXPIRATION));
        editor.putBoolean(KEY_HIDE_JOYSTICK, mPreferences.getBoolean(KEY_HIDE_JOYSTICK,
                Boolean.parseBoolean(DEFAULT_HIDE_JOYSTICK)));
        editor.apply();
    }

    public String getString(String key, String defaultValue) {
        try {
            return mPreferences.getString(key, defaultValue);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public void putString(String key, String value) {
        mPreferences.edit().putString(key, value).apply();
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        try {
            return mPreferences.getBoolean(key, defaultValue);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public void putBoolean(String key, boolean value) {
        mPreferences.edit().putBoolean(key, value).apply();
    }
}
