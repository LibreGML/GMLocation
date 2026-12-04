package mo.lin.location;

import android.app.Application;

import com.baidu.location.LocationClient;
import com.baidu.mapapi.CoordType;
import com.baidu.mapapi.SDKInitializer;

import com.elvishew.xlog.LogConfiguration;
import com.elvishew.xlog.LogLevel;
import com.elvishew.xlog.XLog;
import com.elvishew.xlog.printer.ConsolePrinter;
import com.elvishew.xlog.printer.Printer;
import com.elvishew.xlog.printer.file.FilePrinter;
import com.elvishew.xlog.printer.file.backup.NeverBackupStrategy;
import com.elvishew.xlog.printer.file.clean.FileLastModifiedCleanStrategy;
import com.elvishew.xlog.printer.file.naming.ChangelessFileNameGenerator;

import java.io.File;

import mo.lin.location.settings.SettingsStore;

public class GoApplication extends Application {
    public static final String APP_NAME = "GMLocation";
    public static final String LOG_FILE_NAME = APP_NAME + ".log";
    private static final long MAX_TIME = 1000 * 60 * 60 * 24 * 3; // 3 days

    @Override
    public void onCreate() {
        super.onCreate();

        initXlog();

        // 首次启动写入设置默认值（替代已删除的 preferences_main.xml）
        try {
            new SettingsStore(this).ensureDefaults();
        } catch (Exception e) {
            android.util.Log.e(APP_NAME, "设置默认值失败: " + e.getMessage(), e);
        }

        try {
            // 百度地图 7.5 开始，要求必须同意隐私政策，默认为false
            SDKInitializer.setAgreePrivacy(this, true);
            // 百度定位 7.5 开始，要求必须同意隐私政策，默认为false
            LocationClient.setAgreePrivacy(true);

            String apiKey = BuildConfig.MAPS_API_KEY;
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                SDKInitializer.setApiKey(apiKey.trim());
            }
            // 在使用 SDK 各组间之前初始化 context 信息，传入 ApplicationContext
            SDKInitializer.initialize(this);

            SDKInitializer.setCoordType(CoordType.BD09LL);
        } catch (RuntimeException e) {
            // AK 未配置或已失效时不能连带应用启动一起崩溃：地图/搜索不可用，但模拟定位仍可工作
            android.util.Log.e(APP_NAME, "百度地图 SDK 初始化失败: " + e.getMessage(), e);
        }
    }

    /**
     * Initialize XLog.
     */
    private void initXlog() {
        File logPath = getExternalFilesDir("Logs");
        if (logPath != null) {
            try {
                LogConfiguration config = new LogConfiguration.Builder()
                        .logLevel(LogLevel.ALL)
                        .tag(APP_NAME)                                          // 指定 TAG，默认为 "X-LOG"
                        .enableThreadInfo()                                       // 允许打印线程信息
                        .enableStackTrace(2)                                      // 允许打印深度为 2 的调用栈信息
                        .enableBorder()                                           // 允许打印日志边框
                        .build();

                Printer consolePrinter = new ConsolePrinter();                     // 通过 System.out 打印日志到控制台
                Printer filePrinter = new FilePrinter                               // 打印日志到文件
                        .Builder(logPath.getPath())
                        .fileNameGenerator(new ChangelessFileNameGenerator(LOG_FILE_NAME))
                        .backupStrategy(new NeverBackupStrategy())
                        .cleanStrategy(new FileLastModifiedCleanStrategy(MAX_TIME))
                        .build();
                XLog.init(config, consolePrinter, filePrinter);
            } catch (RuntimeException e) {
                android.util.Log.e(APP_NAME, "XLog 初始化失败: " + e.getMessage(), e);
            }
        }
    }
}
