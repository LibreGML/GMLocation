package mo.lin.location;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.baidu.location.BDAbstractLocationListener;
import com.baidu.location.BDLocation;
import com.baidu.location.LocationClient;
import com.baidu.location.LocationClientOption;
import com.baidu.mapapi.map.BaiduMap;
import com.baidu.mapapi.map.BitmapDescriptor;
import com.baidu.mapapi.map.BitmapDescriptorFactory;
import com.baidu.mapapi.map.InfoWindow;
import com.baidu.mapapi.map.MapPoi;
import com.baidu.mapapi.map.MapStatus;
import com.baidu.mapapi.map.MapStatusUpdate;
import com.baidu.mapapi.map.MapStatusUpdateFactory;
import com.baidu.mapapi.map.MapView;
import com.baidu.mapapi.map.MarkerOptions;
import com.baidu.mapapi.map.MyLocationConfiguration;
import com.baidu.mapapi.map.MyLocationData;
import com.baidu.mapapi.model.LatLng;
import com.baidu.mapapi.search.core.SearchResult;
import com.baidu.mapapi.search.geocode.GeoCodeResult;
import com.baidu.mapapi.search.geocode.GeoCoder;
import com.baidu.mapapi.search.geocode.OnGetGeoCoderResultListener;
import com.baidu.mapapi.search.geocode.ReverseGeoCodeOption;
import com.baidu.mapapi.search.geocode.ReverseGeoCodeResult;
import com.baidu.mapapi.search.sug.SuggestionResult;
import com.baidu.mapapi.search.sug.SuggestionSearch;
import com.baidu.mapapi.search.sug.SuggestionSearchOption;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;

import mo.lin.location.database.DataBaseHistoryLocation;
import mo.lin.location.database.DataBaseHistorySearch;
import mo.lin.location.service.ServiceGo;
import mo.lin.location.ui.SearchAdapter;
import mo.lin.location.utils.GoUtils;
import mo.lin.location.utils.MapUtils;
import mo.lin.location.utils.PermissionHelper;
import mo.lin.location.utils.ShareUtils;

import com.elvishew.xlog.XLog;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class MainActivity extends BaseActivity implements SensorEventListener {
    /* 对外 */
    public static final String LAT_MSG_ID = "LAT_VALUE";
    public static final String LNG_MSG_ID = "LNG_VALUE";
    public static final String ALT_MSG_ID = "ALT_VALUE";

    public static final String POI_NAME = "POI_NAME";
    public static final String POI_ADDRESS = "POI_ADDRESS";
    public static final String POI_LONGITUDE = "POI_LONGITUDE";
    public static final String POI_LATITUDE = "POI_LATITUDE";

    private static final long SEARCH_DEBOUNCE_MS = 300;
    private static final long HINT_DURATION_MS = 1400;

    private OkHttpClient mOkHttpClient;
    private SharedPreferences sharedPreferences;

    /*============================== 主界面地图 相关 ==============================*/
    /************** 地图 *****************/
    public final static BitmapDescriptor mMapIndicator = BitmapDescriptorFactory.fromResource(R.drawable.icon_gcoding);
    public static String mCurrentCity = null;
    private MapView mMapView;
    private static BaiduMap mBaiduMap = null;
    private static LatLng mMarkLatLngMap = null; // 当前标记的地图点（未选点时为 null）
    // 还没拿到有效定位前的默认视野：徐州市中心，避免落在 (0,0) 几内亚湾
    private static final double DEFAULT_LAT = 36.547743718042415;
    private static final double DEFAULT_LNG = 117.07018449827267;
    private static String mMarkName = null;
    private GeoCoder mGeoCoder;
    private SensorManager mSensorManager;
    private Sensor mSensorAccelerometer;
    private Sensor mSensorMagnetic;
    private float[] mAccValues = new float[3];//加速度传感器数据
    private float[] mMagValues = new float[3];//地磁传感器数据
    private final float[] mR = new float[9];//旋转矩阵，用来保存磁场和加速度的数据
    private final float[] mDirectionValues = new float[3];//模拟方向传感器的数据（原始数据为弧度）
    /************** 定位 *****************/
    private LocationClient mLocClient = null;
    private double mCurrentLat = 0.0;       // 当前位置的百度纬度
    private double mCurrentLon = 0.0;       // 当前位置的百度经度
    private float mCurrentDirection = 0.0f;
    private boolean isFirstLoc = true; // 是否首次定位
    private boolean isMockServStart = false;
    private ServiceGo.ServiceGoBinder mServiceBinder;
    private ServiceConnection mConnection;
    /************** 界面 *****************/
    private FloatingActionButton mFabStart;
    private TextView mTextHint;
    private View mChipHint;
    private View mFabContainer;
    private View mTopBar;
    private EditText mSearchEdit;
    private View mSearchPanel;
    private RecyclerView mSearchResults;
    private SearchAdapter mSearchAdapter;
    /*============================== 历史记录 相关 ==============================*/
    private SQLiteDatabase mLocationHistoryDB;
    private SQLiteDatabase mSearchHistoryDB;
    /*============================== 搜索 相关 ==============================*/
    private SuggestionSearch mSuggestionSearch;
    private final Handler mSearchHandler = new Handler(Looper.getMainLooper());
    private Runnable mPendingSearchRunnable;
    private final Runnable mHideHintRunnable = this::hideChipHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        XLog.i("MainActivity: onCreate");

        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        mOkHttpClient = new OkHttpClient();

        initWindowInsets();
        initTopBar();
        initMap();
        initMapLocation();
        initMapButton();
        initGoBtn();

        mConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                mServiceBinder = (ServiceGo.ServiceGoBinder) service;
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                mServiceBinder = null;
            }

            @Override
            public void onBindingDied(ComponentName name) {
                mServiceBinder = null;
            }
        };

        initStoreHistory();
        initSearchView();

        // 预测性返回：主页退到后台而不销毁
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mSearchPanel != null && mSearchPanel.getVisibility() == View.VISIBLE) {
                    hideSearchPanel();
                    return;
                }
                moveTaskToBack(false);
            }
        });

        // 首次进入主页后自动申请权限
        mSearchHandler.post(() -> PermissionHelper.ensure(MainActivity.this));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        refreshDock();
    }

    /**
     * 边到边：顶部栏避开状态栏与刘海，FAB 避开手势导航条，地图仍然铺满全屏。
     */
    private void initWindowInsets() {
        mTopBar = findViewById(R.id.top_bar);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_root), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets nav = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());

            if (mTopBar != null) {
                mTopBar.setPadding(mTopBar.getPaddingLeft(), bars.top,
                        mTopBar.getPaddingRight(), mTopBar.getPaddingBottom());
            }
            float density = getResources().getDisplayMetrics().density;
            if (mFabContainer != null) {
                // FAB 与提示条在同一个容器里，整体避开导航条，提示条始终在 FAB 上方 5dp
                mFabContainer.setTranslationY(-nav.bottom);
            }
            if (mSearchPanel != null) {
                // 搜索面板贴在搜索栏下方，右侧让开控件列，保证不遮任何控件
                android.view.ViewGroup.MarginLayoutParams lp =
                        (android.view.ViewGroup.MarginLayoutParams) mSearchPanel.getLayoutParams();
                lp.topMargin = bars.top + (int) (52 * density) + (int) (8 * density);
                lp.rightMargin = getResources().getDimensionPixelSize(R.dimen.gm_search_panel_end);
                mSearchPanel.setLayoutParams(lp);
            }
            return windowInsets;
        });
    }

    @Override
    protected void onPause() {
        XLog.i("MainActivity: onPause");
        if (mMapView != null) {
            mMapView.onPause();
        }
        if (mSensorManager != null) {
            mSensorManager.unregisterListener(this);
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        XLog.i("MainActivity: onResume");
        if (mMapView != null) {
            mMapView.onResume();
        }
        if (mSensorManager != null) {
            mSensorManager.registerListener(this, mSensorAccelerometer, SensorManager.SENSOR_DELAY_UI);
            mSensorManager.registerListener(this, mSensorMagnetic, SensorManager.SENSOR_DELAY_UI);
        }
        refreshDock();
        super.onResume();
    }

    @Override
    protected void onStop() {
        XLog.i("MainActivity: onStop");
        if (mSensorManager != null) {
            mSensorManager.unregisterListener(this);
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        XLog.i("MainActivity: onDestroy");

        if (isMockServStart) {
            try {
                unbindService(mConnection);
            } catch (Exception ignored) {
            }
            Intent serviceGoIntent = new Intent(MainActivity.this, ServiceGo.class);
            stopService(serviceGoIntent);
        }

        if (mSearchHandler != null && mPendingSearchRunnable != null) {
            mSearchHandler.removeCallbacks(mPendingSearchRunnable);
        }

        if (mSensorManager != null) {
            mSensorManager.unregisterListener(this);
        }

        if (mLocClient != null) {
            mLocClient.stop();
        }
        if (mBaiduMap != null) {
            mBaiduMap.setMyLocationEnabled(false);
        }
        if (mMapView != null) {
            mMapView.onDestroy();
        }
        if (mSuggestionSearch != null) {
            mSuggestionSearch.destroy();
        }
        if (mLocationHistoryDB != null) {
            mLocationHistoryDB.close();
        }
        if (mSearchHistoryDB != null) {
            mSearchHistoryDB.close();
        }

        mBaiduMap = null;

        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionHelper.REQUEST_CODE) {
            PermissionHelper.onRequestResult(this, grantResults);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent sensorEvent) {
        if (sensorEvent.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            mAccValues = sensorEvent.values;
        } else if (sensorEvent.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            mMagValues = sensorEvent.values;
        }

        SensorManager.getRotationMatrix(mR, null, mAccValues, mMagValues);
        SensorManager.getOrientation(mR, mDirectionValues);
        mCurrentDirection = (float) Math.toDegrees(mDirectionValues[0]);
        if (mCurrentDirection < 0) {
            mCurrentDirection += 360;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int i) {

    }

    /*============================== 顶部栏 相关 ==============================*/
    private void initTopBar() {
        MaterialButton btnHistory = findViewById(R.id.btn_history);
        if (btnHistory != null) {
            btnHistory.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
            });
        }

        MaterialButton btnSettings = findViewById(R.id.btn_settings);
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
                startActivity(intent);
            });
        }
    }

    /**
     * 底部 FAB 与模拟状态联动：图标和背景色一起变。
     */
    private void refreshDock() {
        if (mFabStart == null) {
            return;
        }

        if (isMockServStart) {
            // 正在模拟：FAB 变成停止，背景用错误色
            mFabStart.setImageResource(R.drawable.ic_close);
            mFabStart.setContentDescription(getResources().getString(R.string.gm_stop_mock));
            mFabStart.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(this, R.color.gm_error)));
            mFabStart.setImageTintList(android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(this, R.color.gm_on_error)));
        } else {
            mFabStart.setImageResource(R.drawable.ic_position);
            mFabStart.setContentDescription(getResources().getString(R.string.gm_start_mock));
            mFabStart.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(this, R.color.gm_primary)));
            mFabStart.setImageTintList(android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(this, R.color.gm_on_primary)));
        }
    }

    /**
     * 轻提示：贴在 FAB 上方，半透明，1.4 秒后自动淡出，不遮挡屏幕。
     */
    private void showChipHint(CharSequence text) {
        if (mChipHint == null || mTextHint == null) {
            return;
        }
        if (text == null || text.length() == 0) {
            hideChipHint();
            return;
        }

        mTextHint.setText(text);
        mChipHint.animate().cancel();
        mChipHint.setVisibility(View.VISIBLE);
        mChipHint.setAlpha(0f);
        mChipHint.setTranslationY(8f);
        mChipHint.animate().alpha(1f).translationY(0f).setDuration(160).start();

        mChipHint.removeCallbacks(mHideHintRunnable);
        mChipHint.postDelayed(mHideHintRunnable, HINT_DURATION_MS);
    }

    private void hideChipHint() {
        if (mChipHint == null || mChipHint.getVisibility() != View.VISIBLE) {
            return;
        }
        mChipHint.animate().cancel();
        mChipHint.animate().alpha(0f).translationY(8f).setDuration(180)
                .withEndAction(() -> mChipHint.setVisibility(View.GONE)).start();
    }

    /*============================== 主界面地图 相关 ==============================*/
    private void initMap() {
        mMapView = findViewById(R.id.bdMapView);
        if (mMapView == null) {
            XLog.e("ERROR: bdMapView not found");
            return;
        }
        mMapView.showZoomControls(false);
        mBaiduMap = mMapView.getMap();
        mBaiduMap.setMapType(BaiduMap.MAP_TYPE_NORMAL);
        mBaiduMap.setMyLocationEnabled(true);
        // 先给一个有效视野，等定位回调拿到真实坐标再移动过去
        MapStatus.Builder defaultBuilder = new MapStatus.Builder();
        defaultBuilder.target(new LatLng(DEFAULT_LAT, DEFAULT_LNG)).zoom(15.0f);
        mBaiduMap.setMapStatus(MapStatusUpdateFactory.newMapStatus(defaultBuilder.build()));
        mBaiduMap.setOnMapTouchListener(event -> {

        });
        mBaiduMap.setOnMapClickListener(new BaiduMap.OnMapClickListener() {
            @Override
            public void onMapClick(LatLng point) {
                // 点地图其它位置时只关闭搜索面板，不移动已放好的标记
                if (mSearchPanel != null && mSearchPanel.getVisibility() == View.VISIBLE) {
                    hideSearchPanel();
                    hideKeyboard();
                    if (mSearchEdit != null) {
                        mSearchEdit.clearFocus();
                    }
                    return;
                }
                mMarkLatLngMap = point;
                mMarkName = null;
                markMap();
            }

            @Override
            public void onMapPoiClick(MapPoi poi) {
                mMarkLatLngMap = poi.getPosition();
                markMap();
            }
        });
        mBaiduMap.setOnMapLongClickListener(point -> {
            mMarkLatLngMap = point;
            markMap();
            if (mGeoCoder != null) {
                mGeoCoder.reverseGeoCode(new ReverseGeoCodeOption().location(point));
            }
        });
        mBaiduMap.setOnMapDoubleClickListener(point ->
                mBaiduMap.animateMapStatus(MapStatusUpdateFactory.zoomIn()));

        // POI 信息窗：InfoWindow 不是 Activity 窗口，必须包一层主题，否则 MaterialCardView 拿不到主题属性会崩
        View poiView = LayoutInflater.from(new ContextThemeWrapper(this, R.style.Theme_GMLocation))
                .inflate(R.layout.location_poi_info, null);
        TextView poiAddress = poiView.findViewById(R.id.poi_address);
        TextView poiLongitude = poiView.findViewById(R.id.poi_longitude);
        TextView poiLatitude = poiView.findViewById(R.id.poi_latitude);
        MaterialButton ibSave = poiView.findViewById(R.id.poi_save);
        if (ibSave != null) {
            ibSave.setOnClickListener(v -> {
                if (mMarkLatLngMap == null) {
                    return;
                }
                recordCurrentLocation(mMarkLatLngMap.longitude, mMarkLatLngMap.latitude);
                GoUtils.DisplayToast(this, getResources().getString(R.string.app_location_save));
            });
        }
        MaterialButton ibCopy = poiView.findViewById(R.id.poi_copy);
        if (ibCopy != null) {
            ibCopy.setOnClickListener(v -> {
                if (mMarkLatLngMap == null) {
                    return;
                }
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData mClipData = ClipData.newPlainText("Label", mMarkLatLngMap.toString());
                cm.setPrimaryClip(mClipData);

                GoUtils.DisplayToast(this, getResources().getString(R.string.app_location_copy));
            });
        }
        MaterialButton ibShare = poiView.findViewById(R.id.poi_share);
        if (ibShare != null) {
            ibShare.setOnClickListener(v -> ShareUtils.shareText(MainActivity.this, "分享位置",
                    poiLongitude.getText() + "," + poiLatitude.getText()));
        }
        MaterialButton ibFly = poiView.findViewById(R.id.poi_fly);
        if (ibFly != null) {
            ibFly.setOnClickListener(this::doGoLocation);
        }

        mGeoCoder = GeoCoder.newInstance();
        mGeoCoder.setOnGetGeoCodeResultListener(new OnGetGeoCoderResultListener() {
            @Override
            public void onGetGeoCodeResult(GeoCodeResult geoCodeResult) {
                XLog.i(geoCodeResult.getLocation());
            }

            @Override
            public void onGetReverseGeoCodeResult(ReverseGeoCodeResult reverseGeoCodeResult) {
                if (reverseGeoCodeResult == null || reverseGeoCodeResult.error != SearchResult.ERRORNO.NO_ERROR) {
                    XLog.i("逆地理位置失败!");
                } else {
                    mMarkName = String.valueOf(reverseGeoCodeResult.getAddress());
                    poiLatitude.setText(String.valueOf(reverseGeoCodeResult.getLocation().latitude));
                    poiLongitude.setText(String.valueOf(reverseGeoCodeResult.getLocation().longitude));
                    poiAddress.setText(reverseGeoCodeResult.getAddress());
                    refreshDock();
                    final InfoWindow mInfoWindow = new InfoWindow(poiView,
                            reverseGeoCodeResult.getLocation(), -100);
                    mBaiduMap.showInfoWindow(mInfoWindow);
                }
            }
        });

        mSensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (mSensorManager != null) {
            mSensorAccelerometer = mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (mSensorAccelerometer != null) {
                mSensorManager.registerListener(this, mSensorAccelerometer, SensorManager.SENSOR_DELAY_UI);
            }
            mSensorMagnetic = mSensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
            if (mSensorMagnetic != null) {
                mSensorManager.registerListener(this, mSensorMagnetic, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    //开启地图的定位图层
    private void initMapLocation() {
        try {
            mLocClient = new LocationClient(this);
            mLocClient.registerLocationListener(new BDAbstractLocationListener() {
                @Override
                public void onReceiveLocation(BDLocation bdLocation) {
                    if (bdLocation == null || mMapView == null || mBaiduMap == null) {
                        return;
                    }

                    int err = bdLocation.getLocType();
                    if (err == BDLocation.TypeCriteriaException || err == BDLocation.TypeNetWorkException) {
                        mLocClient.requestLocation();
                        return;
                    }

                    // 只有真正拿到有效坐标才更新视野；无效时常见 (0,0)，就是几内亚湾中央
                    double lat = bdLocation.getLatitude();
                    double lng = bdLocation.getLongitude();
                    boolean valid = (err == BDLocation.TypeGpsLocation
                            || err == BDLocation.TypeNetWorkLocation
                            || err == BDLocation.TypeOffLineLocation)
                            && Math.abs(lat) > 0.01 && Math.abs(lng) > 0.01;
                    if (!valid) {
                        XLog.i("Ignore invalid location: " + err + " " + lat + "," + lng);
                        return;
                    }

                    mCurrentCity = bdLocation.getCity();
                    mCurrentLat = lat;
                    mCurrentLon = lng;
                    MyLocationData locData = new MyLocationData.Builder()
                            .accuracy(bdLocation.getRadius())
                            .direction(mCurrentDirection)
                            .latitude(lat)
                            .longitude(lng).build();
                    mBaiduMap.setMyLocationData(locData);
                    MyLocationConfiguration configuration = new MyLocationConfiguration(
                            MyLocationConfiguration.LocationMode.NORMAL, true, null);
                    mBaiduMap.setMyLocationConfiguration(configuration);

                    if (isFirstLoc) {
                        isFirstLoc = false;
                        // 首次定位只把地图中心移到真实位置，不当作「已选点」，否则开始模拟会被误判成传送
                        LatLng center = new LatLng(lat, lng);
                        MapStatus.Builder builder = new MapStatus.Builder();
                        builder.target(center).zoom(18.0f);
                        mBaiduMap.animateMapStatus(MapStatusUpdateFactory.newMapStatus(builder.build()));

                        XLog.i("First Baidu LatLng: " + center);
                    }
                }

                @Override
                public void onLocDiagnosticMessage(int locType, int diagnosticType, String diagnosticMessage) {
                    XLog.i("Baidu ERROR: " + locType + "-" + diagnosticType + "-" + diagnosticMessage);
                }
            });
            LocationClientOption locationOption = getLocationClientOption();
            mLocClient.setLocOption(locationOption);
            mLocClient.start();
        } catch (Exception e) {
            XLog.e("ERROR: initMapLocation");
        }
    }

    @NonNull
    private static LocationClientOption getLocationClientOption() {
        LocationClientOption locationOption = new LocationClientOption();
        locationOption.setLocationMode(LocationClientOption.LocationMode.Hight_Accuracy);
        locationOption.setCoorType("bd09ll");
        locationOption.setScanSpan(1000);
        locationOption.setIsNeedAddress(true);
        locationOption.setNeedDeviceDirect(false);
        locationOption.setLocationNotify(true);
        locationOption.setIgnoreKillProcess(true);
        locationOption.setIsNeedLocationDescribe(false);
        locationOption.setIsNeedLocationPoiList(false);
        locationOption.setOpenGnss(true);
        locationOption.setIsNeedAltitude(false);
        return locationOption;
    }

    //地图上各按键的监听
    private void initMapButton() {
        MaterialButton btnNormal = findViewById(R.id.map_type_normal);
        MaterialButton btnSatellite = findViewById(R.id.map_type_satellite);
        if (btnNormal != null) {
            btnNormal.setOnClickListener(v -> setMapType(false));
        }
        if (btnSatellite != null) {
            btnSatellite.setOnClickListener(v -> setMapType(true));
        }

        MaterialButton curPosBtn = findViewById(R.id.btn_recenter);
        if (curPosBtn != null) {
            curPosBtn.setOnClickListener(v -> resetMap());
        }

        MaterialButton zoomInBtn = findViewById(R.id.btn_zoom_in);
        if (zoomInBtn != null) {
            zoomInBtn.setOnClickListener(v -> {
                if (mBaiduMap != null) {
                    mBaiduMap.animateMapStatus(MapStatusUpdateFactory.zoomIn());
                }
            });
        }

        MaterialButton zoomOutBtn = findViewById(R.id.btn_zoom_out);
        if (zoomOutBtn != null) {
            zoomOutBtn.setOnClickListener(v -> {
                if (mBaiduMap != null) {
                    mBaiduMap.animateMapStatus(MapStatusUpdateFactory.zoomOut());
                }
            });
        }

        MaterialButton inputPosBtn = findViewById(R.id.btn_input_pos);
        if (inputPosBtn != null) {
            inputPosBtn.setOnClickListener(v -> showInputLocationSheet());
        }
    }

    /**
     * 普通图 / 卫星图切换：用图标颜色区分选中态。
     */
    private void setMapType(boolean satellite) {
        if (mBaiduMap == null) {
            return;
        }
        mBaiduMap.setMapType(satellite ? BaiduMap.MAP_TYPE_SATELLITE : BaiduMap.MAP_TYPE_NORMAL);

        MaterialButton btnNormal = findViewById(R.id.map_type_normal);
        MaterialButton btnSatellite = findViewById(R.id.map_type_satellite);
        View anchor = btnNormal != null ? btnNormal : findViewById(R.id.main_root);
        if (anchor == null) {
            return;
        }
        int active = MaterialColors.getColor(anchor, androidx.appcompat.R.attr.colorPrimary);
        int inactive = MaterialColors.getColor(anchor,
                com.google.android.material.R.attr.colorOnSurfaceVariant);
        if (btnNormal != null) {
            btnNormal.setIconTint(android.content.res.ColorStateList.valueOf(satellite ? inactive : active));
        }
        if (btnSatellite != null) {
            btnSatellite.setIconTint(android.content.res.ColorStateList.valueOf(satellite ? active : inactive));
        }
    }

    /**
     * 坐标输入：md3 底部弹层，校验逻辑与原对话框一致。
     */
    private void showInputLocationSheet() {
        final com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.sheet_input_location, null);
        dialog.setContentView(view);

        EditText editLng = view.findViewById(R.id.sheet_longitude);
        EditText editLat = view.findViewById(R.id.sheet_latitude);
        MaterialButtonToggleGroup groupType = view.findViewById(R.id.sheet_type_group);
        if (groupType != null) {
            groupType.check(R.id.sheet_type_bd);
        }

        MaterialButton btnGo = view.findViewById(R.id.sheet_ok);
        if (btnGo != null) {
            btnGo.setOnClickListener(v2 -> {
                String lngStr = editLng == null ? "" : editLng.getText().toString();
                String latStr = editLat == null ? "" : editLat.getText().toString();

                if (TextUtils.isEmpty(lngStr) || TextUtils.isEmpty(latStr)) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_input));
                    return;
                }

                double lng;
                double lat;
                try {
                    lng = Double.parseDouble(lngStr.trim());
                    lat = Double.parseDouble(latStr.trim());
                } catch (NumberFormatException e) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_input));
                    return;
                }

                if (lng > 180.0 || lng < -180.0) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_longitude));
                    return;
                }
                if (lat > 90.0 || lat < -90.0) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_latitude));
                    return;
                }

                boolean isBd = groupType == null || groupType.getCheckedButtonId() != R.id.sheet_type_gps;
                if (isBd) {
                    mMarkLatLngMap = new LatLng(lat, lng);
                } else {
                    // wgs2bd09 的签名是 (lng, lat)
                    double[] bdLonLat = MapUtils.wgs2bd09(lng, lat);
                    mMarkLatLngMap = new LatLng(bdLonLat[1], bdLonLat[0]);
                }
                mMarkName = getResources().getString(R.string.gm_input_position);

                markMap();

                if (mBaiduMap != null && mMarkLatLngMap != null) {
                    MapStatusUpdate mapstatusupdate = MapStatusUpdateFactory.newLatLng(mMarkLatLngMap);
                    mBaiduMap.setMapStatus(mapstatusupdate);
                }

                dialog.dismiss();
            });
        }

        MaterialButton btnCancel = view.findViewById(R.id.sheet_cancel);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v1 -> dialog.dismiss());
        }

        dialog.show();
    }

    //标定选择的位置
    private void markMap() {
        if (mBaiduMap == null) {
            return;
        }
        if (mMarkLatLngMap != null) {
            MarkerOptions ooA = new MarkerOptions().position(mMarkLatLngMap).icon(mMapIndicator);
            mBaiduMap.clear();
            mBaiduMap.addOverlay(ooA);
        }
        refreshDock();
    }

    private void resetMap() {
        if (mBaiduMap == null) {
            return;
        }
        mBaiduMap.clear();
        mMarkLatLngMap = null;

        boolean valid = Math.abs(mCurrentLat) > 0.01 && Math.abs(mCurrentLon) > 0.01;
        if (!valid) {
            // 还没有有效定位：只回到默认城市，不画 (0,0) 的定位点
            MapStatus.Builder fallback = new MapStatus.Builder();
            fallback.target(new LatLng(DEFAULT_LAT, DEFAULT_LNG)).zoom(15.0f);
            mBaiduMap.animateMapStatus(MapStatusUpdateFactory.newMapStatus(fallback.build()));
            refreshDock();
            return;
        }

        MyLocationData locData = new MyLocationData.Builder()
                .latitude(mCurrentLat)
                .longitude(mCurrentLon)
                .direction(mCurrentDirection)
                .build();
        mBaiduMap.setMyLocationData(locData);

        MapStatus.Builder builder = new MapStatus.Builder();
        builder.target(new LatLng(mCurrentLat, mCurrentLon)).zoom(18.0f);
        mBaiduMap.animateMapStatus(MapStatusUpdateFactory.newMapStatus(builder.build()));

        refreshDock();
    }

    // 在地图上显示位置
    public static boolean showLocation(String name, String bd09Longitude, String bd09Latitude) {
        boolean ret = true;

        try {
            if (mBaiduMap == null) {
                return false;
            }
            if (!bd09Longitude.isEmpty() && !bd09Latitude.isEmpty()) {
                mMarkName = name;
                mMarkLatLngMap = new LatLng(Double.parseDouble(bd09Latitude),
                        Double.parseDouble(bd09Longitude));
                MarkerOptions ooA = new MarkerOptions().position(mMarkLatLngMap).icon(mMapIndicator);
                mBaiduMap.clear();
                mBaiduMap.addOverlay(ooA);
                MapStatusUpdate mapstatusupdate = MapStatusUpdateFactory.newLatLng(mMarkLatLngMap);
                mBaiduMap.setMapStatus(mapstatusupdate);
            }
        } catch (Exception e) {
            ret = false;
            XLog.e("ERROR: showHistoryLocation");
        }

        return ret;
    }

    /*============================== 模拟定位 相关 ==============================*/
    private void initGoBtn() {
        mFabStart = findViewById(R.id.fab_start);
        mFabContainer = findViewById(R.id.fab_container);
        mTextHint = findViewById(R.id.text_hint);
        mChipHint = findViewById(R.id.chip_hint);
        if (mFabStart != null) {
            mFabStart.setOnClickListener(this::doGoLocation);
        }
        refreshDock();
    }

    private boolean startGoLocation() {
        Intent serviceGoIntent = new Intent(MainActivity.this, ServiceGo.class);
        double[] latLng = MapUtils.bd2wgs(mMarkLatLngMap.longitude, mMarkLatLngMap.latitude);
        serviceGoIntent.putExtra(LNG_MSG_ID, latLng[0]);
        serviceGoIntent.putExtra(LAT_MSG_ID, latLng[1]);
        double alt = GoUtils.parseDouble(sharedPreferences.getString("setting_altitude", "55.0"), 55.0);
        serviceGoIntent.putExtra(ALT_MSG_ID, alt);

        boolean bound;
        try {
            bound = bindService(serviceGoIntent, mConnection, BIND_AUTO_CREATE);
        } catch (Exception e) {
            bound = false;
        }
        if (!bound) {
            GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_network));
            XLog.e("ERROR: bindService failed");
            return false;
        }

        try {
            startForegroundService(serviceGoIntent);
        } catch (Exception e) {
            XLog.e("ERROR: startForegroundService failed");
            try {
                unbindService(mConnection);
            } catch (Exception ignored) {
            }
            GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_permission));
            return false;
        }
        XLog.d("startForegroundService: ServiceGo");

        isMockServStart = true;
        return true;
    }

    private void stopGoLocation() {
        if (isMockServStart) {
            try {
                unbindService(mConnection);
            } catch (Exception e) {
                XLog.e("ERROR: unbindService failed");
            }
        }
        Intent serviceGoIntent = new Intent(MainActivity.this, ServiceGo.class);
        stopService(serviceGoIntent);
        isMockServStart = false;
    }

    /**
     * 统一的轻提示：锚定在 FAB 上方，避免遮住主按钮。
     */
    private void showTips(CharSequence text) {
        showChipHint(text);
    }

    private void doGoLocation(View v) {
        if (mSearchPanel != null && mSearchPanel.getVisibility() == View.VISIBLE) {
            hideSearchPanel();
            hideKeyboard();
        }
        if (!GoUtils.isNetworkAvailable(this)) {
            GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_network));
            return;
        }

        if (!GoUtils.isGpsOpened(this)) {
            GoUtils.showEnableGpsDialog(this);
            return;
        }

        if (!Settings.canDrawOverlays(getApplicationContext())) {
            GoUtils.showEnableFloatWindowDialog(this);
            XLog.e("无悬浮窗权限!");
            return;
        }

        if (isMockServStart) {
            if (mMarkLatLngMap == null) {
                // 模拟已经启动、但当前没有选点：说明用户想停止
                stopGoLocation();
                showTips(getResources().getString(R.string.gm_mock_stopped));
                refreshDock();
                return;
            } else {
                if (mServiceBinder == null) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.gm_service_not_ready));
                    return;
                }
                double[] latLng = MapUtils.bd2wgs(mMarkLatLngMap.longitude, mMarkLatLngMap.latitude);
                double alt = GoUtils.parseDouble(sharedPreferences.getString("setting_altitude", "55.0"), 55.0);
                try {
                    mServiceBinder.setPosition(latLng[0], latLng[1], alt);
                } catch (Exception e) {
                    mServiceBinder = null;
                    GoUtils.DisplayToast(this, getResources().getString(R.string.gm_service_disconnected));
                    return;
                }
                final double savedLng = mMarkLatLngMap.longitude;
                final double savedLat = mMarkLatLngMap.latitude;

                showTips(getResources().getString(R.string.gm_moved_to_new));
                recordCurrentLocation(savedLng, savedLat);

                // 模拟仍在运行，这里只把地图上的标记收起来，不清除模拟状态
                mBaiduMap.clear();
                mMarkLatLngMap = null;
                mMarkName = null;
                refreshDock();

                if (GoUtils.isWifiEnabled(MainActivity.this)) {
                    showTips(getResources().getString(R.string.gm_wifi_warning));
                }
            }
        } else {
            if (!GoUtils.isAllowMockLocation(this)) {
                GoUtils.showEnableMockLocationDialog(this);
                XLog.e("无模拟位置权限!");
            } else {
                if (mMarkLatLngMap == null) {
                    showTips(getResources().getString(R.string.gm_pick_first));
                } else {
                    final double savedLng = mMarkLatLngMap.longitude;
                    final double savedLat = mMarkLatLngMap.latitude;

                    if (!startGoLocation()) {
                        return;
                    }
                    refreshDock();
                    showTips(getResources().getString(R.string.gm_mock_started));

                    recordCurrentLocation(savedLng, savedLat);

                    // 开始模拟后收起地图上的红色定位标识，下次点 ✕ 直接停止
                    mBaiduMap.clear();
                    mMarkLatLngMap = null;
                    mMarkName = null;

                    if (GoUtils.isWifiEnabled(MainActivity.this)) {
                        showTips(getResources().getString(R.string.gm_wifi_warning));
                    }
                }
            }
        }
    }

    /*============================== 历史记录 相关 ==============================*/
    private void initStoreHistory() {
        try {
            DataBaseHistoryLocation dbLocation = new DataBaseHistoryLocation(getApplicationContext());
            mLocationHistoryDB = dbLocation.getWritableDatabase();
            DataBaseHistorySearch dbHistory = new DataBaseHistorySearch(getApplicationContext());
            mSearchHistoryDB = dbHistory.getWritableDatabase();
        } catch (Exception e) {
            XLog.e("ERROR: sqlite init error");
        }
    }

    //获取查询历史
    private List<Map<String, Object>> getSearchHistory() {
        List<Map<String, Object>> data = new ArrayList<>();

        if (mSearchHistoryDB == null) {
            return data;
        }

        try {
            Cursor cursor = mSearchHistoryDB.query(DataBaseHistorySearch.TABLE_NAME, null,
                    DataBaseHistorySearch.DB_COLUMN_ID + " > ?", new String[] {"0"},
                    null, null, DataBaseHistorySearch.DB_COLUMN_TIMESTAMP + " DESC", null);

            while (cursor.moveToNext()) {
                Map<String, Object> searchHistoryItem = new HashMap<>();
                searchHistoryItem.put(DataBaseHistorySearch.DB_COLUMN_KEY, cursor.getString(1));
                searchHistoryItem.put(DataBaseHistorySearch.DB_COLUMN_DESCRIPTION, cursor.getString(2));
                searchHistoryItem.put(DataBaseHistorySearch.DB_COLUMN_TIMESTAMP, "" + cursor.getInt(3));
                searchHistoryItem.put(DataBaseHistorySearch.DB_COLUMN_IS_LOCATION, "" + cursor.getInt(4));
                searchHistoryItem.put(DataBaseHistorySearch.DB_COLUMN_LONGITUDE_CUSTOM, cursor.getString(7));
                searchHistoryItem.put(DataBaseHistorySearch.DB_COLUMN_LATITUDE_CUSTOM, cursor.getString(8));
                data.add(searchHistoryItem);
            }
            cursor.close();
        } catch (Exception e) {
            XLog.e("ERROR: getSearchHistory");
        }

        return data;
    }

    // 记录请求的位置信息
    /**
     * 记录模拟位置到历史：名称优先用 POI/反查地址，其次用坐标，绝不写入接口的错误文案。
     */
    private void recordCurrentLocation(double lng, double lat) {
        double[] latLng = MapUtils.bd2wgs(lng, lat);
        String name = mMarkName;
        if (TextUtils.isEmpty(name)) {
            name = String.format(Locale.US, "%.6f, %.6f", lat, lng);
        }
        saveHistoryLocation(name, latLng, lng, lat);
    }

    private void saveHistoryLocation(String name, double[] latLng, double lng, double lat) {
        if (mLocationHistoryDB == null) {
            return;
        }
        try {
            ContentValues contentValues = new ContentValues();
            contentValues.put(DataBaseHistoryLocation.DB_COLUMN_LOCATION,
                    name == null ? getResources().getString(R.string.history_location_default_name) : name);
            contentValues.put(DataBaseHistoryLocation.DB_COLUMN_LONGITUDE_WGS84, String.valueOf(latLng[0]));
            contentValues.put(DataBaseHistoryLocation.DB_COLUMN_LATITUDE_WGS84, String.valueOf(latLng[1]));
            contentValues.put(DataBaseHistoryLocation.DB_COLUMN_TIMESTAMP, System.currentTimeMillis() / 1000);
            contentValues.put(DataBaseHistoryLocation.DB_COLUMN_LONGITUDE_CUSTOM, Double.toString(lng));
            contentValues.put(DataBaseHistoryLocation.DB_COLUMN_LATITUDE_CUSTOM, Double.toString(lat));
            DataBaseHistoryLocation.saveHistoryLocation(mLocationHistoryDB, contentValues);
        } catch (Exception e) {
            XLog.e("ERROR: saveHistoryLocation");
        }
    }

    /*============================== 搜索 相关 ==============================*/
    private void initSearchView() {
        mSearchPanel = findViewById(R.id.search_panel);
        mSearchResults = findViewById(R.id.search_results);
        mSearchEdit = findViewById(R.id.search_edit);
        com.google.android.material.button.MaterialButton searchClear = findViewById(R.id.search_clear);
        if (searchClear != null && mSearchEdit != null) {
            searchClear.setOnClickListener(v -> {
                mSearchEdit.setText("");
                hideSearchPanel();
                hideKeyboard();
            });
            mSearchEdit.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {
                    searchClear.setVisibility(s == null || s.length() == 0 ? View.GONE : View.VISIBLE);
                }
            });
        }

        if (mSearchResults != null) {
            mSearchResults.setLayoutManager(new LinearLayoutManager(this));
            mSearchResults.setItemAnimator(new DefaultItemAnimator());
            mSearchAdapter = new SearchAdapter();
            mSearchResults.setAdapter(mSearchAdapter);
            mSearchResults.setLayoutAnimation(new LayoutAnimationController(
                    AnimationUtils.loadAnimation(this, R.anim.gm_fade_in_up), 0.04f));
        }

        if (mSearchAdapter != null) {
            mSearchAdapter.setOnItemClickListener(new SearchAdapter.OnItemClickListener() {
                @Override
                public void onPoiClick(int position) {
                    applyPoiSuggestion(mSearchAdapter.getItem(position));
                }

                @Override
                public void onHistoryClick(int position) {
                    applySearchHistory(mSearchAdapter.getItem(position));
                }

                @Override
                public void onHistoryLongClick(int position) {
                    confirmDeleteHistory(mSearchAdapter.getItem(position));
                }
            });
        }

        if (mSearchEdit != null) {
            mSearchEdit.setOnEditorActionListener((v, actionId, event) -> {
                String query = mSearchEdit.getText() == null ? "" : mSearchEdit.getText().toString().trim();
                if (TextUtils.isEmpty(query)) {
                    return false;
                }
                submitSearch(query);
                return true;
            });
            // 点击搜索栏不再弹出任何面板，让用户直接输入；只有回车提交后才展示结果
            mSearchEdit.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    hideSearchPanel();
                }
            });
        }

        mSuggestionSearch = SuggestionSearch.newInstance();
        mSuggestionSearch.setOnGetSuggestionResultListener(suggestionResult -> {
            if (suggestionResult == null || suggestionResult.getAllSuggestions() == null
                    || suggestionResult.getAllSuggestions().isEmpty()) {
                GoUtils.DisplayToast(this, getResources().getString(R.string.app_search_null));
                return;
            }
            if (mSearchAdapter != null) {
                mSearchAdapter.setItems(SearchAdapter.TYPE_POI, getMapList(suggestionResult));
                showSearchPanel();
            }
        });
    }

    /**
     * 输入防抖：300ms 内连续输入只发一次建议请求。
     */
    private void requestSuggestionDebounced(String keyword) {
        if (mPendingSearchRunnable != null) {
            mSearchHandler.removeCallbacks(mPendingSearchRunnable);
        }
        mPendingSearchRunnable = () -> requestSuggestion(keyword);
        mSearchHandler.postDelayed(mPendingSearchRunnable, SEARCH_DEBOUNCE_MS);
    }

    private void requestSuggestion(String keyword) {
        if (TextUtils.isEmpty(keyword) || mSuggestionSearch == null) {
            return;
        }
        try {
            mSuggestionSearch.requestSuggestion(new SuggestionSearchOption()
                    .keyword(keyword)
                    .city(mCurrentCity == null ? "" : mCurrentCity));
        } catch (Exception e) {
            GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_search));
            XLog.d(getResources().getString(R.string.app_error_search));
        }
    }

    private void submitSearch(String query) {
        hideKeyboard();
        mSearchEdit.clearFocus();
        requestSuggestion(query);
        if (mSearchHistoryDB != null) {
            try {
                ContentValues contentValues = new ContentValues();
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_KEY, query);
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_DESCRIPTION,
                        getResources().getString(R.string.gm_search_keyword));
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_IS_LOCATION,
                        DataBaseHistorySearch.DB_SEARCH_TYPE_KEY);
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_TIMESTAMP,
                        System.currentTimeMillis() / 1000);
                DataBaseHistorySearch.saveHistorySearch(mSearchHistoryDB, contentValues);
            } catch (Exception e) {
                XLog.d(getResources().getString(R.string.app_error_search));
            }
        }
        if (mBaiduMap != null) {
            mBaiduMap.clear();
        }
    }

    private void showSearchHistory() {
        if (mSearchAdapter == null) {
            return;
        }
        mSearchAdapter.setItems(SearchAdapter.TYPE_HISTORY, getSearchHistory());
        showSearchPanel();
    }

    private void showSearchPanel() {
        if (mSearchPanel == null) {
            return;
        }
        if (mSearchAdapter == null || mSearchAdapter.getItemCount() == 0) {
            // 没有结果时不显示空面板，避免出现一条横杠
            hideSearchPanel();
            return;
        }
        mSearchPanel.setVisibility(View.VISIBLE);
        mSearchPanel.setAlpha(0f);
        mSearchPanel.setTranslationY(-8f);
        mSearchPanel.animate().alpha(1f).translationY(0f).setDuration(200).start();
    }

    /**
     * 收起软键盘：回车提交、点地图或点 FAB 时调用。
     */
    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus == null) {
            return;
        }
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    private void hideSearchPanel() {
        if (mSearchPanel == null || mSearchPanel.getVisibility() != View.VISIBLE) {
            return;
        }
        mSearchPanel.animate().alpha(0f).translationY(-8f).setDuration(160).withEndAction(() -> {
            mSearchPanel.setVisibility(View.GONE);
            mSearchPanel.setAlpha(1f);
        }).start();
    }

    private void applyPoiSuggestion(Map<String, Object> item) {
        if (item == null || mBaiduMap == null) {
            return;
        }
        try {
            String lng = String.valueOf(item.get(POI_LONGITUDE));
            String lat = String.valueOf(item.get(POI_LATITUDE));
            mMarkName = String.valueOf(item.get(POI_NAME));
            mMarkLatLngMap = new LatLng(Double.parseDouble(lat), Double.parseDouble(lng));
            MapStatusUpdate mapstatusupdate = MapStatusUpdateFactory.newLatLng(mMarkLatLngMap);
            mBaiduMap.setMapStatus(mapstatusupdate);

            markMap();

            double[] latLng = MapUtils.bd2wgs(mMarkLatLngMap.longitude, mMarkLatLngMap.latitude);

            if (mSearchHistoryDB != null) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_KEY, mMarkName);
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_DESCRIPTION,
                        String.valueOf(item.get(POI_ADDRESS)));
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_IS_LOCATION,
                        DataBaseHistorySearch.DB_SEARCH_TYPE_RESULT);
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_LONGITUDE_CUSTOM, lng);
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_LATITUDE_CUSTOM, lat);
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_LONGITUDE_WGS84, String.valueOf(latLng[0]));
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_LATITUDE_WGS84, String.valueOf(latLng[1]));
                contentValues.put(DataBaseHistorySearch.DB_COLUMN_TIMESTAMP,
                        System.currentTimeMillis() / 1000);
                DataBaseHistorySearch.saveHistorySearch(mSearchHistoryDB, contentValues);
            }

            hideSearchPanel();
            hideKeyboard();
            if (mSearchEdit != null) {
                mSearchEdit.clearFocus();
                if (mSearchEdit.getText() != null) {
                    mSearchEdit.setText(String.valueOf(item.get(POI_NAME)));
                }
            }
        } catch (Exception e) {
            XLog.e("ERROR: 解析搜索结果坐标失败: " + e.getMessage());
            GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_search));
        }
    }

    private void applySearchHistory(Map<String, Object> item) {
        if (item == null) {
            return;
        }
        String searchDescription = String.valueOf(
                item.get(DataBaseHistorySearch.DB_COLUMN_DESCRIPTION));
        String searchKey = String.valueOf(item.get(DataBaseHistorySearch.DB_COLUMN_KEY));
        String searchIsLoc = String.valueOf(item.get(DataBaseHistorySearch.DB_COLUMN_IS_LOCATION));

        if (String.valueOf(DataBaseHistorySearch.DB_SEARCH_TYPE_RESULT).equals(searchIsLoc)) {
            try {
                String lng = String.valueOf(item.get(DataBaseHistorySearch.DB_COLUMN_LONGITUDE_CUSTOM));
                String lat = String.valueOf(item.get(DataBaseHistorySearch.DB_COLUMN_LATITUDE_CUSTOM));
                mMarkLatLngMap = new LatLng(Double.parseDouble(lat), Double.parseDouble(lng));
                if (mBaiduMap != null) {
                    MapStatusUpdate mapstatusupdate = MapStatusUpdateFactory.newLatLng(mMarkLatLngMap);
                    mBaiduMap.setMapStatus(mapstatusupdate);
                }

                markMap();

                double[] latLng = MapUtils.bd2wgs(mMarkLatLngMap.longitude, mMarkLatLngMap.latitude);

                hideSearchPanel();
                if (mSearchEdit != null) {
                    mSearchEdit.clearFocus();
                }

                if (mSearchHistoryDB != null) {
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_KEY, searchKey);
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_DESCRIPTION, searchDescription);
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_IS_LOCATION,
                            DataBaseHistorySearch.DB_SEARCH_TYPE_RESULT);
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_LONGITUDE_CUSTOM, lng);
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_LATITUDE_CUSTOM, lat);
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_LONGITUDE_WGS84, String.valueOf(latLng[0]));
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_LATITUDE_WGS84, String.valueOf(latLng[1]));
                    contentValues.put(DataBaseHistorySearch.DB_COLUMN_TIMESTAMP,
                            System.currentTimeMillis() / 1000);
                    DataBaseHistorySearch.saveHistorySearch(mSearchHistoryDB, contentValues);
                }
            } catch (Exception e) {
                XLog.e("ERROR: 解析历史搜索坐标失败: " + e.getMessage());
                GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_search));
            }
        } else if (String.valueOf(DataBaseHistorySearch.DB_SEARCH_TYPE_KEY).equals(searchIsLoc)) {
            if (mSearchEdit != null) {
                mSearchEdit.setText(searchKey);
            }
            submitSearch(searchKey);
        } else {
            XLog.e(getResources().getString(R.string.app_error_param));
        }
    }

    private void confirmDeleteHistory(Map<String, Object> item) {
        if (item == null || mSearchHistoryDB == null) {
            return;
        }
        String searchKey = String.valueOf(item.get(DataBaseHistorySearch.DB_COLUMN_KEY));

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(getResources().getString(R.string.gm_warning))
                .setMessage(getResources().getString(R.string.gm_delete_search_item))
                .setPositiveButton(getResources().getString(R.string.gm_ok), (dialog, which) -> {
                    try {
                        mSearchHistoryDB.delete(DataBaseHistorySearch.TABLE_NAME,
                                DataBaseHistorySearch.DB_COLUMN_KEY + " = ?", new String[] {searchKey});
                        showSearchHistory();
                    } catch (Exception e) {
                        XLog.e("ERROR: delete database error");
                        GoUtils.DisplayToast(this, getResources().getString(R.string.history_delete_error));
                    }
                })
                .setNegativeButton(getResources().getString(R.string.gm_cancel), null)
                .show();
    }

    @NonNull
    private static List<Map<String, Object>> getMapList(SuggestionResult suggestionResult) {
        List<Map<String, Object>> data = new ArrayList<>();
        if (suggestionResult == null || suggestionResult.getAllSuggestions() == null) {
            return data;
        }
        int retCnt = suggestionResult.getAllSuggestions().size();

        for (int i = 0; i < retCnt; i++) {
            SuggestionResult.SuggestionInfo info = suggestionResult.getAllSuggestions().get(i);
            if (info == null || info.pt == null) {
                continue;
            }

            Map<String, Object> poiItem = new HashMap<>();
            poiItem.put(POI_NAME, info.key);
            poiItem.put(POI_ADDRESS, (info.city == null ? "" : info.city) + " "
                    + (info.district == null ? "" : info.district));
            poiItem.put(POI_LONGITUDE, "" + info.pt.longitude);
            poiItem.put(POI_LATITUDE, "" + info.pt.latitude);
            data.add(poiItem);
        }
        return data;
    }
}
