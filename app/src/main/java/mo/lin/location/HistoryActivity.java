package mo.lin.location;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import mo.lin.location.database.DataBaseHistoryLocation;
import mo.lin.location.ui.HistoryAdapter;
import mo.lin.location.utils.GoUtils;

public class HistoryActivity extends BaseActivity {
    public static final String KEY_ID = "KEY_ID";
    public static final String KEY_LOCATION = "KEY_LOCATION";
    public static final String KEY_TIME = "KEY_TIME";
    public static final String KEY_LNG_LAT_WGS = "KEY_LNG_LAT_WGS";
    public static final String KEY_LNG_LAT_CUSTOM = "KEY_LNG_LAT_CUSTOM";

    private RecyclerView mRecordListView;
    private View mEmptyState;
    private EditText mSearchEdit;
    private SQLiteDatabase mHistoryLocationDB;
    private List<Map<String, Object>> mAllRecord;
    private HistoryAdapter mAdapter;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);


        applyPageInset(R.id.history_root);

        com.google.android.material.button.MaterialButton back = findViewById(R.id.btn_back);
        if (back != null) {
            back.setOnClickListener(v -> finish());
        }

        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);

        initLocationDataBase();

        initRecordListView();

        initSearchView();


        com.google.android.material.button.MaterialButton deleteAll = findViewById(R.id.btn_delete_all);
        if (deleteAll != null) {
            deleteAll.setOnClickListener(v -> confirmDeleteAll());
        }
    }

    @Override
    protected void onDestroy() {
        if (mHistoryLocationDB != null) {
            try {
                mHistoryLocationDB.close();
            } catch (Exception e) {
                Log.e("HistoryActivity", "ERROR - close db", e);
            }
        }
        super.onDestroy();
    }

    private void initLocationDataBase() {
        try {
            DataBaseHistoryLocation hisLocDBHelper = new DataBaseHistoryLocation(getApplicationContext());
            mHistoryLocationDB = hisLocDBHelper.getWritableDatabase();
        } catch (Exception e) {
            Log.e("HistoryActivity", "ERROR - initLocationDataBase");
        }

        recordArchive();
    }

    //sqlite 操作 查询所有记录
    private List<Map<String, Object>> fetchAllRecord() {
        List<Map<String, Object>> data = new ArrayList<>();

        if (mHistoryLocationDB == null) {
            return data;
        }

        Cursor cursor = null;

        try {
            cursor = mHistoryLocationDB.query(DataBaseHistoryLocation.TABLE_NAME, null,
                    DataBaseHistoryLocation.DB_COLUMN_ID + " > ?", new String[] {"0"},
                    null, null, DataBaseHistoryLocation.DB_COLUMN_TIMESTAMP + " DESC", null);

            while (cursor != null && cursor.moveToNext()) {
                Map<String, Object> item = new HashMap<>();
                int ID = cursor.getInt(0);
                String Location = cursor.getString(1);
                String Longitude = cursor.getString(2);
                String Latitude = cursor.getString(3);
                long TimeStamp = cursor.getInt(4);
                String BD09Longitude = cursor.getString(5);
                String BD09Latitude = cursor.getString(6);
                double rawLongitude = GoUtils.parseDouble(Longitude, Double.NaN);
                double rawLatitude = GoUtils.parseDouble(Latitude, Double.NaN);
                double rawBDLongitude = GoUtils.parseDouble(BD09Longitude, Double.NaN);
                double rawBDLatitude = GoUtils.parseDouble(BD09Latitude, Double.NaN);
                if (Double.isNaN(rawLongitude) || Double.isNaN(rawLatitude)
                        || Double.isNaN(rawBDLongitude) || Double.isNaN(rawBDLatitude)) {
                    // 损坏的行跳过，不要把整批历史记录清空
                    continue;
                }
                BigDecimal bigDecimalLongitude = BigDecimal.valueOf(rawLongitude);
                BigDecimal bigDecimalLatitude = BigDecimal.valueOf(rawLatitude);
                BigDecimal bigDecimalBDLongitude = BigDecimal.valueOf(rawBDLongitude);
                BigDecimal bigDecimalBDLatitude = BigDecimal.valueOf(rawBDLatitude);
                double doubleLongitude = bigDecimalLongitude.setScale(11, RoundingMode.HALF_UP).doubleValue();
                double doubleLatitude = bigDecimalLatitude.setScale(11, RoundingMode.HALF_UP).doubleValue();
                double doubleBDLongitude = bigDecimalBDLongitude.setScale(11, RoundingMode.HALF_UP).doubleValue();
                double doubleBDLatitude = bigDecimalBDLatitude.setScale(11, RoundingMode.HALF_UP).doubleValue();
                item.put(KEY_ID, Integer.toString(ID));
                // 历史里残留的接口错误文案统一换成坐标，避免出现「APP 服务被禁用」
                item.put(KEY_LOCATION, Location != null && Location.contains("服务被禁用")
                        ? String.format(Locale.US, "%.6f, %.6f", doubleBDLatitude, doubleBDLongitude) : Location);
                item.put(KEY_TIME, GoUtils.timeStamp2Date(Long.toString(TimeStamp)));
                item.put(KEY_LNG_LAT_WGS, String.format(Locale.US, "[经度:%.8f 纬度:%.8f]",
                        doubleLongitude, doubleLatitude));
                item.put(KEY_LNG_LAT_CUSTOM, String.format(Locale.US, "[经度:%.8f 纬度:%.8f]",
                        doubleBDLongitude, doubleBDLatitude));
                data.add(item);
            }
        } catch (Exception e) {
            data.clear();
            Log.e("HistoryActivity", "ERROR - fetchAllRecord");
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return data;
    }

    private void recordArchive() {
        double limits;
        try {
            limits = GoUtils.parseDouble(sharedPreferences.getString("setting_history_expiration",
                    getResources().getString(R.string.history_expiration)), 7.0);
        } catch (NumberFormatException e) {
            limits = 7;
        }
        final long weekSecond = (long) (limits * 24 * 60 * 60);

        if (mHistoryLocationDB == null) {
            return;
        }

        try {
            mHistoryLocationDB.delete(DataBaseHistoryLocation.TABLE_NAME,
                    DataBaseHistoryLocation.DB_COLUMN_TIMESTAMP + " < ?",
                    new String[] {Long.toString(System.currentTimeMillis() / 1000 - weekSecond)});
        } catch (Exception e) {
            Log.e("HistoryActivity", "ERROR - recordArchive");
        }
    }

    private boolean deleteRecord(int ID) {
        boolean deleteRet = true;

        if (mHistoryLocationDB == null) {
            return false;
        }

        try {
            if (ID <= -1) {
                mHistoryLocationDB.delete(DataBaseHistoryLocation.TABLE_NAME, null, null);
            } else {
                mHistoryLocationDB.delete(DataBaseHistoryLocation.TABLE_NAME,
                        DataBaseHistoryLocation.DB_COLUMN_ID + " = ?", new String[] {Integer.toString(ID)});
            }
        } catch (Exception e) {
            deleteRet = false;
            Log.e("HistoryActivity", "ERROR - deleteRecord");
        }

        return deleteRet;
    }

    private void initRecordListView() {
        mRecordListView = findViewById(R.id.record_list);
        mEmptyState = findViewById(R.id.empty_state);
        if (mRecordListView == null) {
            return;
        }

        mRecordListView.setLayoutManager(new LinearLayoutManager(this));
        mRecordListView.setNestedScrollingEnabled(false);
        mRecordListView.setItemAnimator(new DefaultItemAnimator());
        mAdapter = new HistoryAdapter();
        mRecordListView.setAdapter(mAdapter);

        mAdapter.setOnItemClickListener(new HistoryAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(int position) {
                Map<String, Object> item = mAdapter.getItem(position);
                if (item == null) {
                    return;
                }
                String name = String.valueOf(item.get(KEY_LOCATION));
                String lngLat = String.valueOf(item.get(KEY_LNG_LAT_CUSTOM));
                String[] parts = parseLngLat(lngLat);
                if (parts == null) {
                    GoUtils.DisplayToast(HistoryActivity.this,
                            getResources().getString(R.string.history_error_location));
                    return;
                }

                if (MainActivity.showLocation(name, parts[0], parts[1])) {
                    Intent intent = new Intent(HistoryActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                } else {
                    GoUtils.DisplayToast(HistoryActivity.this,
                            getResources().getString(R.string.history_error_location));
                }
            }

            @Override
            public void onItemLongClick(int position) {
                Map<String, Object> item = mAdapter.getItem(position);
                if (item == null) {
                    return;
                }
                confirmDeleteItem(Integer.parseInt(String.valueOf(item.get(KEY_ID))));
            }
        });

        updateRecordList();
    }

    /**
     * 从 "[经度:xxx 纬度:yyy]" 里取出经纬度字符串。
     */
    private String[] parseLngLat(String text) {
        if (text == null) {
            return null;
        }
        int lngStart = text.indexOf("经度:") + 3;
        int latIdx = text.indexOf("纬度:");
        if (lngStart < 3 || latIdx < 0) {
            return null;
        }
        String lng = text.substring(lngStart, latIdx).trim();
        String lat = text.substring(latIdx + 3).replace("]", "").trim();
        if (lng.isEmpty() || lat.isEmpty()) {
            return null;
        }
        return new String[] {lng, lat};
    }

    private void initSearchView() {
        mSearchEdit = findViewById(R.id.search_edit);
        if (mSearchEdit == null) {
            return;
        }
        mSearchEdit.setOnEditorActionListener((v, actionId, event) -> false);
        mSearchEdit.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                applyFilter(s == null ? "" : s.toString());
            }
        });
    }

    private void applyFilter(String keyword) {
        if (mAdapter == null) {
            return;
        }
        if (mAllRecord == null) {
            mAllRecord = new ArrayList<>();
        }

        if (TextUtils.isEmpty(keyword)) {
            updateRecordList();
            return;
        }

        List<Map<String, Object>> searchRet = new ArrayList<>();
        for (int i = 0; i < mAllRecord.size(); i++) {
            if (mAllRecord.get(i).toString().contains(keyword)) {
                searchRet.add(mAllRecord.get(i));
            }
        }

        if (searchRet.isEmpty()) {
            GoUtils.DisplayToast(this, getResources().getString(R.string.history_error_search));
            mAdapter.setItems(mAllRecord);
        } else {
            mAdapter.setItems(searchRet);
        }
        refreshEmptyState();
    }

    private void updateRecordList() {
        mAllRecord = fetchAllRecord();
        if (mAdapter != null) {
            mAdapter.setItems(mAllRecord);
        }
        refreshEmptyState();
    }

    private void refreshEmptyState() {
        boolean empty = mAdapter == null || mAdapter.getItemCount() == 0;
        if (mEmptyState != null) {
            mEmptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
        if (mRecordListView != null) {
            mRecordListView.setVisibility(empty ? View.GONE : View.VISIBLE);
        }
    }

    private void confirmDeleteAll() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getResources().getString(R.string.gm_warning))
                .setMessage(getResources().getString(R.string.gm_delete_all_history))
                .setPositiveButton(getResources().getString(R.string.gm_ok), (dialog, which) -> {
                    if (deleteRecord(-1)) {
                        GoUtils.DisplayToast(this,
                                getResources().getString(R.string.history_delete_ok));
                        updateRecordList();
                    } else {
                        GoUtils.DisplayToast(this,
                                getResources().getString(R.string.history_delete_error));
                    }
                })
                .setNegativeButton(getResources().getString(R.string.gm_cancel), null)
                .show();
    }

    private void confirmDeleteItem(int id) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getResources().getString(R.string.gm_warning))
                .setMessage(getResources().getString(R.string.gm_delete_item_history))
                .setPositiveButton(getResources().getString(R.string.gm_ok), (dialog, which) -> {
                    if (deleteRecord(id)) {
                        GoUtils.DisplayToast(this,
                                getResources().getString(R.string.history_delete_ok));
                        updateRecordList();
                    } else {
                        GoUtils.DisplayToast(this,
                                getResources().getString(R.string.history_delete_error));
                    }
                })
                .setNegativeButton(getResources().getString(R.string.gm_cancel), null)
                .show();
    }
}
