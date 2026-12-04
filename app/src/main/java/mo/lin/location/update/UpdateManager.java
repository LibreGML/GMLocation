package mo.lin.location.update;

import android.content.Context;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * 检查更新与下载安装包：只依赖 GitHub Release，不引入新的网络库。
 */
public class UpdateManager {

    /** 与仓库地址保持一致。 */
    public static final String REPO = "LibreGML/GMLocation";
    private static final String LATEST_RELEASE_URL = "https://api.github.com/repos/" + REPO + "/releases/latest";

    private final OkHttpClient mClient = new OkHttpClient();
    private final AtomicBoolean mCheckRunning = new AtomicBoolean(false);
    private final AtomicBoolean mDownloadRunning = new AtomicBoolean(false);
    private Call mDownloadCall;

    /** Release 信息：标题、说明与 APK 资产。 */
    public static final class ReleaseInfo {
        public final String tag;
        public final String name;
        public final String body;
        public final String apkUrl;
        public final String apkName;
        public final long apkSize;

        ReleaseInfo(String tag, String name, String body, String apkUrl, String apkName, long apkSize) {
            this.tag = tag;
            this.name = name;
            this.body = body;
            this.apkUrl = apkUrl;
            this.apkName = apkName;
            this.apkSize = apkSize;
        }
    }

    public interface CheckCallback {
        /**
         * info 非空表示拿到更新；error 非空表示网络或解析失败。
         */
        void onResult(ReleaseInfo info, String error);
    }

    public interface DownloadCallback {
        void onProgress(long read, long total);

        void onDone(File file);

        void onError(String message);
    }

    public boolean isChecking() {
        return mCheckRunning.get();
    }

    public boolean isDownloading() {
        return mDownloadRunning.get();
    }

    /**
     * 查询最新 Release；重复调用会被忽略。
     */
    public void check(final CheckCallback callback) {
        if (!mCheckRunning.compareAndSet(false, true)) {
            return;
        }
        Request request = new Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .build();
        mClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mCheckRunning.set(false);
                callback.onResult(null, "网络连接失败");
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                ReleaseInfo info = null;
                String error = null;
                try {
                    ResponseBody body = response.body();
                    if (!response.isSuccessful() || body == null) {
                        error = "服务器返回 " + response.code();
                    } else {
                        info = parseRelease(body.string());
                    }
                } catch (Exception e) {
                    error = "解析更新信息失败";
                } finally {
                    mCheckRunning.set(false);
                }
                callback.onResult(info, error);
            }
        });
    }

    /**
     * 下载 APK 到应用私有 Download 目录；重复调用会被忽略。
     */
    public void download(final Context context, final ReleaseInfo info, final DownloadCallback callback) {
        if (info == null || info.apkUrl == null) {
            callback.onError("没有可下载的安装包");
            return;
        }
        if (!mDownloadRunning.compareAndSet(false, true)) {
            return;
        }
        File dir = context.getExternalFilesDir("Download");
        if (dir == null) {
            dir = context.getFilesDir();
        }
        if (dir == null) {
            mDownloadRunning.set(false);
            callback.onError("无法创建下载目录");
            return;
        }
        if (!dir.exists() && !dir.mkdirs()) {
            mDownloadRunning.set(false);
            callback.onError("无法创建下载目录");
            return;
        }
        final File target = new File(dir, "GMLocation-" + info.tag + ".apk");
        if (target.exists() && target.length() == info.apkSize && info.apkSize > 0) {
            mDownloadRunning.set(false);
            callback.onDone(target);
            return;
        }
        Request request = new Request.Builder().url(info.apkUrl).build();
        mDownloadCall = mClient.newCall(request);
        mDownloadCall.enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mDownloadRunning.set(false);
                mDownloadCall = null;
                callback.onError("下载失败，请检查网络");
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    mDownloadRunning.set(false);
                    mDownloadCall = null;
                    callback.onError("下载失败：服务器返回 " + response.code());
                    return;
                }
                long total = body.contentLength();
                if (total <= 0) {
                    total = info.apkSize;
                }
                File partial = new File(target.getAbsolutePath() + ".part");
                try (InputStream input = body.byteStream();
                     FileOutputStream output = new FileOutputStream(partial)) {
                    byte[] buffer = new byte[64 * 1024];
                    long read = 0;
                    int length;
                    while ((length = input.read(buffer)) != -1) {
                        output.write(buffer, 0, length);
                        read += length;
                        callback.onProgress(read, total);
                    }
                    output.flush();
                    if (target.exists() && !target.delete()) {
                        callback.onError("无法覆盖旧的安装包");
                        return;
                    }
                    if (!partial.renameTo(target)) {
                        callback.onError("无法保存安装包");
                        return;
                    }
                    callback.onDone(target);
                } catch (Exception e) {
                    callback.onError("下载过程中断");
                } finally {
                    mDownloadRunning.set(false);
                    mDownloadCall = null;
                }
            }
        });
    }

    /**
     * 关闭当前下载；关闭应用或退出设置页时调用。
     */
    public void cancelDownload() {
        Call call = mDownloadCall;
        mDownloadCall = null;
        if (call != null) {
            call.cancel();
        }
        mDownloadRunning.set(false);
    }

    /**
     * 解析 GitHub Release；优先选择 arm64-v8a 的 APK，其次任意 APK。
     */
    private static ReleaseInfo parseRelease(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        String tag = root.optString("tag_name", "");
        String name = root.optString("name", tag);
        String body = root.optString("body", "");
        String apkUrl = null;
        String apkName = null;
        long apkSize = 0;
        JSONArray assets = root.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) {
                    continue;
                }
                String assetName = asset.optString("name", "");
                if (!assetName.toLowerCase().endsWith(".apk")) {
                    continue;
                }
                boolean preferred = assetName.contains("arm64-v8a");
                if (apkUrl == null || preferred) {
                    apkUrl = asset.optString("browser_download_url", null);
                    apkName = assetName;
                    apkSize = asset.optLong("size", 0);
                }
                if (preferred) {
                    break;
                }
            }
        }
        if (tag.isEmpty()) {
            throw new IllegalStateException("empty tag");
        }
        return new ReleaseInfo(tag, name, body, apkUrl, apkName, apkSize);
    }

    /**
     * 语义化比较：latest 比 current 新时返回 true。
     */
    public static boolean isNewer(String latestTag, String currentVersion) {
        String[] latest = normalize(latestTag).split("\\.");
        String[] current = normalize(currentVersion).split("\\.");
        int count = Math.max(latest.length, current.length);
        for (int i = 0; i < count; i++) {
            int a = i < latest.length ? parseIntSafe(latest[i]) : 0;
            int b = i < current.length ? parseIntSafe(current[i]) : 0;
            if (a != b) {
                return a > b;
            }
        }
        return false;
    }

    private static String normalize(String version) {
        if (version == null) {
            return "0";
        }
        String value = version.trim();
        while (value.startsWith("v") || value.startsWith("V")) {
            value = value.substring(1);
        }
        int cut = value.indexOf('-');
        if (cut > 0) {
            value = value.substring(0, cut);
        }
        return value.isEmpty() ? "0" : value;
    }

    private static int parseIntSafe(String part) {
        try {
            return Integer.parseInt(part.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }
}
