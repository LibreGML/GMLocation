package mo.lin.location.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import mo.lin.location.MainActivity;
import mo.lin.location.R;

import com.google.android.material.card.MaterialCardView;

/**
 * 搜索面板：同时承载「百度 POI 建议」与「搜索历史」两种行。
 */
public class SearchAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int TYPE_POI = 0;
    public static final int TYPE_HISTORY = 1;

    public interface OnItemClickListener {
        void onPoiClick(int position);

        void onHistoryClick(int position);

        void onHistoryLongClick(int position);
    }

    private final List<Map<String, Object>> mItems = new ArrayList<>();
    private int mType = TYPE_HISTORY;
    private OnItemClickListener mListener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        mListener = listener;
    }

    public void setItems(int type, List<Map<String, Object>> items) {
        mType = type;
        mItems.clear();
        if (items != null) {
            mItems.addAll(items);
        }
        notifyDataSetChanged();
    }

    public Map<String, Object> getItem(int position) {
        if (position < 0 || position >= mItems.size()) {
            return null;
        }
        return mItems.get(position);
    }

    @Override
    public int getItemViewType(int position) {
        return mType;
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_POI) {
            return new PoiHolder(inflater.inflate(R.layout.search_suggestion_item, parent, false));
        }
        return new HistoryHolder(inflater.inflate(R.layout.search_history_item, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Map<String, Object> item = getItem(position);
        if (item == null) {
            return;
        }
        if (holder instanceof PoiHolder) {
            PoiHolder poiHolder = (PoiHolder) holder;
            poiHolder.name.setText(String.valueOf(item.get(MainActivity.POI_NAME)));
            poiHolder.address.setText(String.valueOf(item.get(MainActivity.POI_ADDRESS)));
            if (poiHolder.itemView instanceof MaterialCardView) {
                ((MaterialCardView) poiHolder.itemView).setOnClickListener(v -> {
                    int pos = holder.getBindingAdapterPosition();
                    if (mListener != null && pos != RecyclerView.NO_POSITION) {
                        mListener.onPoiClick(pos);
                    }
                });
            }
        } else if (holder instanceof HistoryHolder) {
            HistoryHolder historyHolder = (HistoryHolder) holder;
            historyHolder.key.setText(String.valueOf(item.get(
                    mo.lin.location.database.DataBaseHistorySearch.DB_COLUMN_KEY)));
            historyHolder.description.setText(String.valueOf(item.get(
                    mo.lin.location.database.DataBaseHistorySearch.DB_COLUMN_DESCRIPTION)));
            if (historyHolder.itemView instanceof MaterialCardView) {
                MaterialCardView card = (MaterialCardView) historyHolder.itemView;
                card.setOnClickListener(v -> {
                    int pos = holder.getBindingAdapterPosition();
                    if (mListener != null && pos != RecyclerView.NO_POSITION) {
                        mListener.onHistoryClick(pos);
                    }
                });
                card.setOnLongClickListener(v -> {
                    int pos = holder.getBindingAdapterPosition();
                    if (mListener != null && pos != RecyclerView.NO_POSITION) {
                        mListener.onHistoryLongClick(pos);
                        return true;
                    }
                    return false;
                });
            }
        }
    }

    static class PoiHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView address;

        PoiHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.poi_name);
            address = itemView.findViewById(R.id.poi_address);
        }
    }

    static class HistoryHolder extends RecyclerView.ViewHolder {
        final TextView key;
        final TextView description;

        HistoryHolder(@NonNull View itemView) {
            super(itemView);
            key = itemView.findViewById(R.id.search_key);
            description = itemView.findViewById(R.id.search_description);
        }
    }
}
