package mo.lin.location.utils;

import android.content.Context;
import android.content.Intent;

/**
 * 分享工具：只保留文字分享（POI 位置分享）。
 */
public class ShareUtils {

    /**
     * 分享一段文字，例如地图上选中的位置坐标。
     */
    public static void shareText(Context context, String title, String text) {
        if (context == null) {
            return;
        }

        try {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_SUBJECT, title);
            share.putExtra(Intent.EXTRA_TEXT, text);
            share.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            context.startActivity(Intent.createChooser(share, title));
        } catch (Exception e) {
            // 设备上没有可分享的应用时不要崩溃
            GoUtils.DisplayToast(context, "没有可分享的应用");
        }
    }
}
