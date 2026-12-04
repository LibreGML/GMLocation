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

import mo.lin.location.R;

/**
 * 历史位置卡片列表。
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryHolder> {

    public interface OnItemClickListener {
        void onItemClick(int position);

        void onItemLongClick(int position);
    }

    private final List<Map<String, Object>> mItems = new ArrayList<>();
    private OnItemClickListener mListener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        mListener = listener;
    }

    public void setItems(List<Map<String, Object>> items) {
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
    public int getItemCount() {
        return mItems.size();
    }

    @NonNull
    @Override
    public HistoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new HistoryHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.history_card_item, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryHolder holder, int position) {
        Map<String, Object> item = getItem(position);
        if (item == null) {
            return;
        }

        holder.location.setText(String.valueOf(item.getOrDefault(
                mo.lin.location.HistoryActivity.KEY_LOCATION, "")));
        holder.time.setText(String.valueOf(item.getOrDefault(
                mo.lin.location.HistoryActivity.KEY_TIME, "")));
        holder.wgs.setText(String.valueOf(item.getOrDefault(
                mo.lin.location.HistoryActivity.KEY_LNG_LAT_WGS, "")));

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (mListener != null && pos != RecyclerView.NO_POSITION) {
                mListener.onItemClick(pos);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (mListener != null && pos != RecyclerView.NO_POSITION) {
                mListener.onItemLongClick(pos);
                return true;
            }
            return false;
        });
    }

    static class HistoryHolder extends RecyclerView.ViewHolder {
        final TextView location;
        final TextView time;
        final TextView wgs;

        HistoryHolder(@NonNull View itemView) {
            super(itemView);
            location = itemView.findViewById(R.id.LocationText);
            time = itemView.findViewById(R.id.TimeText);
            wgs = itemView.findViewById(R.id.WGSLatLngText);
        }
    }
}
