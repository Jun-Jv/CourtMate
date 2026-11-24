
package com.example.courtmate.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;

public class HomeBannerAdapter
        extends RecyclerView.Adapter<HomeBannerAdapter.BannerViewHolder> {

    private final String[] titles = {
            "Kết nối đam mê\nThỏa sức thể thao",
            "Tìm đồng đội\nSẵn sàng ra sân",
            "Khám phá sân chơi\nChinh phục thử thách"
    };

    private final String[] descriptions = {
            "Cùng CourtMate khám phá cộng đồng thể thao năng động!",
            "Tìm kiếm người chơi phù hợp và tham gia những trận đấu thú vị.",
            "Lựa chọn môn thể thao yêu thích và bắt đầu hành trình của bạn."
    };

    private final String[] icons = {
            "🏸",
            "⚽",
            "🏆"
    };

    private final View.OnClickListener onBannerClick;

    public HomeBannerAdapter(View.OnClickListener onBannerClick) {
        this.onBannerClick = onBannerClick;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_home_banner, parent, false);

        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BannerViewHolder holder, int position) {

        holder.title.setText(titles[position]);
        holder.description.setText(descriptions[position]);
        holder.icon.setText(icons[position]);

        holder.itemView.setOnClickListener(onBannerClick);
    }

    @Override
    public int getItemCount() {
        return titles.length;
    }

    static class BannerViewHolder extends RecyclerView.ViewHolder {

        TextView title;
        TextView description;
        TextView icon;

        public BannerViewHolder(@NonNull View itemView) {
            super(itemView);

            title = itemView.findViewById(R.id.tvBannerTitle);
            description = itemView.findViewById(R.id.tvBannerDescription);
            icon = itemView.findViewById(R.id.tvBannerIcon);
        }
    }
}
