package com.example.courtmate.ui.play;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.Club;
import com.example.courtmate.utils.ClubManager;
import com.example.courtmate.utils.LocationUtils;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Locale;

public class ClubAdapter extends RecyclerView.Adapter<ClubAdapter.ClubViewHolder> {

    private final List<Club> clubs;

    public ClubAdapter(List<Club> clubs) {
        this.clubs = clubs;
    }

    @NonNull
    @Override
    public ClubViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_club, parent, false);
        return new ClubViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ClubViewHolder holder, int position) {
        holder.bind(clubs.get(position));
    }

    @Override
    public int getItemCount() {
        return clubs.size();
    }

    class ClubViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvLogo, tvName, tvDesc;
        private final MaterialButton btnJoin;

        public ClubViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLogo = itemView.findViewById(R.id.tvClubLogo);
            tvName = itemView.findViewById(R.id.tvClubName);
            tvDesc = itemView.findViewById(R.id.tvClubDesc);
            btnJoin = itemView.findViewById(R.id.btnJoin);
        }

        void bind(Club club) {
            tvName.setText(club.getName());

            // Lấy chữ cái đầu làm Avatar
            String[] words = club.getName().split(" ");
            String initials = words[0].substring(0, 1);
            if (words.length > 1) initials += words[1].substring(0, 1);
            tvLogo.setText(initials.toUpperCase(Locale.getDefault()));

            // Random màu nền cho Avatar
            int[] colors = {0xFF2E9E6F, 0xFF1877F2, 0xFFE67E22, 0xFF9B59B6, 0xFFE74C3C};
            int color = colors[Math.abs(club.getName().hashCode()) % colors.length];
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);
            tvLogo.setBackground(bg);

            // Tính khoảng cách từ vị trí hiện tại (tọa độ UIT) đến CLB
            double distance = LocationUtils.calculateDistance(10.870157, 106.788644, club.getLatitude(), club.getLongitude());

            // Hiển thị thông tin: Môn · Số thành viên · Khoảng cách
            String distanceStr = String.format(Locale.getDefault(), "%.1f km", distance);
            tvDesc.setText(club.getSport() + " · " + club.getMemberCount() + " members · Cách bạn " + distanceStr + "\n" + club.getDescription());

            // Cập nhật trạng thái nút Join
            updateJoinButton(btnJoin, ClubManager.isJoined(itemView.getContext(), club.getId()));

            // Bắt sự kiện bấm nút Join
            btnJoin.setOnClickListener(v -> {
                boolean isJoined = ClubManager.isJoined(itemView.getContext(), club.getId());
                if (isJoined) {
                    ClubManager.leaveClub(itemView.getContext(), club.getId());
                } else {
                    ClubManager.joinClub(itemView.getContext(), club.getId());
                }
                updateJoinButton(btnJoin, !isJoined);
            });

            // Bắt sự kiện bấm vào cả thẻ CLB để mở màn Chi tiết
            itemView.setOnClickListener(v -> {
                Intent intent = new Intent(itemView.getContext(), ClubDetailActivity.class);
                intent.putExtra(ClubDetailActivity.EXTRA_CLUB_ID, club.getId());
                itemView.getContext().startActivity(intent);
            });
        }

        private void updateJoinButton(MaterialButton btn, boolean isJoined) {
            if (isJoined) {
                btn.setText("Joined");
                btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cm_pill_bg)));
                btn.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cm_pill_bg)));
                btn.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.cm_green));
            } else {
                btn.setText("Join");
                btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), android.R.color.white)));
                btn.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cm_green)));
                btn.setStrokeWidth((int) (1 * itemView.getResources().getDisplayMetrics().density));
                btn.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.cm_green));
            }
        }
    }
}