package com.example.courtmate.ui.play;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.Club;
import com.example.courtmate.utils.LocationUtils;

import java.util.List;
import java.util.Locale;

public class ClubAdapter extends RecyclerView.Adapter<ClubAdapter.ClubViewHolder> {

    private final List<Club> clubs;

    public ClubAdapter(List<Club> clubs) {
        this.clubs = clubs;
    }

    @NonNull
    @Override
    public ClubViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_club, parent, false);

        return new ClubViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ClubViewHolder holder,
            int position) {

        holder.bind(clubs.get(position));
    }

    @Override
    public int getItemCount() {
        return clubs.size();
    }

    class ClubViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvLogo;
        private final TextView tvName;
        private final TextView tvDesc;

        public ClubViewHolder(@NonNull View itemView) {
            super(itemView);

            tvLogo = itemView.findViewById(R.id.tvClubLogo);
            tvName = itemView.findViewById(R.id.tvClubName);
            tvDesc = itemView.findViewById(R.id.tvClubDesc);
        }

        void bind(Club club) {

            tvName.setText(club.getName());

            // Hiển thị chữ viết tắt của sân
            String[] words = club.getName().split(" ");

            String initials = words[0].substring(0, 1);

            if (words.length > 1) {
                initials += words[1].substring(0, 1);
            }

            tvLogo.setText(
                    initials.toUpperCase(Locale.getDefault())
            );

            // Màu avatar
            int[] colors = {
                    0xFF2E9E6F,
                    0xFF1877F2,
                    0xFFE67E22,
                    0xFF9B59B6,
                    0xFFE74C3C
            };

            int color = colors[
                    Math.abs(club.getName().hashCode()) % colors.length
                    ];

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);

            tvLogo.setBackground(bg);

            // Thông tin sân (không hiển thị số thành viên)
            bindClubMeta(club);

            // Nhấn vào thẻ sân để mở chi tiết
            itemView.setOnClickListener(v -> {

                Intent intent = new Intent(
                        itemView.getContext(),
                        ClubDetailActivity.class
                );

                intent.putExtra(
                        ClubDetailActivity.EXTRA_CLUB_ID,
                        club.getId()
                );

                itemView.getContext().startActivity(intent);
            });
        }

        private void bindClubMeta(Club club) {

            double distance = LocationUtils.calculateDistance(
                    10.870157,
                    106.788644,
                    club.getLatitude(),
                    club.getLongitude()
            );

            String distanceStr = itemView.getContext().getString(
                    R.string.club_distance_km,
                    distance
            );

            String meta = club.getSport() + " · " + distanceStr + " · " + club.getDescription();
            tvDesc.setText(meta);
        }
    }
}
