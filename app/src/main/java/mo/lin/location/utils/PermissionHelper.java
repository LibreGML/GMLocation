package mo.lin.location.utils;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import mo.lin.location.R;

/**
 * 首次进入主页时自动申请定位与通知权限；定位被拒绝时给出引导，但不阻断地图浏览。
 */
public class PermissionHelper {

    public static final int REQUEST_CODE = 127;

    private static final String NOTIFICATION_PERMISSION = "android.permission.POST_NOTIFICATIONS";

    private PermissionHelper() {
    }

    /**
     * 缺失权限就发起系统申请，已经齐全则什么都不做。
     *
     * @return true 表示已发起申请或已齐全
     */
    public static boolean ensure(@NonNull Activity activity) {
        String[] missing = missingPermissions(activity);
        if (missing.length == 0) {
            return true;
        }
        ActivityCompat.requestPermissions(activity, missing, REQUEST_CODE);
        return true;
    }

    private static String[] missingPermissions(@NonNull Activity activity) {
        java.util.ArrayList<String> list = new java.util.ArrayList<>();

        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            list.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            list.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        // Android 13+ 的前台服务通知权限，拒绝只影响通知显示
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(activity, NOTIFICATION_PERMISSION)
                != PackageManager.PERMISSION_GRANTED) {
            list.add(NOTIFICATION_PERMISSION);
        }

        return list.toArray(new String[0]);
    }

    /**
     * 处理申请结果：只有定位被拒绝才提示。
     */
    public static void onRequestResult(@NonNull Activity activity, @NonNull int[] grantResults) {
        boolean locationDenied = false;

        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            locationDenied = true;
        }

        if (locationDenied && grantResults.length > 0) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.gm_permission_title)
                    .setMessage(R.string.gm_permission_message)
                    .setPositiveButton(R.string.gm_permission_settings, (dialog, which) ->
                            GoUtils.openAppSettings(activity))
                    .setNegativeButton(R.string.gm_cancel, null)
                    .show();
        }
    }
}
