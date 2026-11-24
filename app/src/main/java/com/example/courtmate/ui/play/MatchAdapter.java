
package com.example.courtmate.ui.play;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.Match;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.RouteHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.MatchViewHolder> {

    private List<Match> matches;

    public MatchAdapter(List<Match> matches) {
        this.matches = matches;
    }

    public void updateData(List<Match> newMatches) {
        this.matches = newMatches;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match_global, parent, false);

        return new MatchViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull MatchViewHolder holder,
            int position
    ) {
        Match match = matches.get(position);

        // Hiển thị thông tin trận đấu
        holder.tvSport.setText(match.getSport());
        holder.tvTime.setText(match.getTime());
        holder.tvTitle.setText(match.getTitle());

        holder.tvPlayers.setText(
                holder.itemView.getContext().getString(
                        R.string.match_players_count,
                        match.getCurrentPlayers(),
                        match.getMaxPlayers()
                )
        );

        holder.tvLocation.setText("📍 " + match.getLocation());

        // Lưu ID trận đấu để kiểm tra khi nhận kết quả khoảng cách
        String matchId = match.getId();

        RouteHelper.getDistanceAsync(
                match.getLatitude(),
                match.getLongitude(),
                distanceText -> {

                    int currentPosition = holder.getBindingAdapterPosition();

                    if (currentPosition != RecyclerView.NO_POSITION
                            && currentPosition < matches.size()
                            && matches.get(currentPosition).getId().equals(matchId)) {

                        holder.tvLocation.setText(
                                "📍 " + match.getLocation()
                                        + " · " + distanceText
                        );
                    }
                }
        );

        // Cập nhật giao diện nút tham gia
        updateJoinButtonUI(
                holder.btnJoin,
                match.isJoined(),
                holder.itemView
        );

        // Xử lý tham gia hoặc rời trận
        holder.btnJoin.setOnClickListener(v -> {

            int currentPosition = holder.getBindingAdapterPosition();

            if (currentPosition == RecyclerView.NO_POSITION) {
                return;
            }

            Match selectedMatch = matches.get(currentPosition);

            if (!selectedMatch.isJoined()) {

                // Kiểm tra số lượng người chơi
                if (selectedMatch.getCurrentPlayers()
                        >= selectedMatch.getMaxPlayers()) {

                    Toast.makeText(
                            v.getContext(),
                            R.string.match_full_toast,
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                // Tham gia trận đấu
                selectedMatch.setCurrentPlayers(
                        selectedMatch.getCurrentPlayers() + 1
                );

                selectedMatch.setJoined(true);

                notifyItemChanged(currentPosition);

                // Hiển thị thông báo tham gia thành công
                JoinSuccessActivity.start(
                        v.getContext(),
                        selectedMatch.getTitle(),
                        selectedMatch.getTime(),
                        selectedMatch.getLocation()
                );

            } else {

                // Rời trận đấu
                selectedMatch.setCurrentPlayers(
                        Math.max(0, selectedMatch.getCurrentPlayers() - 1)
                );

                selectedMatch.setJoined(false);

                notifyItemChanged(currentPosition);

                // Gửi thông báo
                NotificationStore.addAndNotify(
                        v.getContext(),

                        v.getContext().getString(
                                R.string.notification_left_match,
                                selectedMatch.getTitle()
                        ),

                        AppNotification.CATEGORY_MATCHES,
                        AppNotification.TYPE_CANCELLED
                );
            }
        });

        // Mở chi tiết trận đấu
        holder.itemView.setOnClickListener(v -> {

            Intent intent = new Intent(
                    v.getContext(),
                    MatchDetailActivity.class
            );

            intent.putExtra(
                    MatchDetailActivity.EXTRA_MATCH_ID,
                    match.getId()
            );

            v.getContext().startActivity(intent);
        });
    }

    // Cập nhật giao diện nút tham gia
    private void updateJoinButtonUI(
            MaterialButton btn,
            boolean isJoined,
            View itemView
    ) {

        if (isJoined) {

            btn.setText(R.string.match_joined_short);

            btn.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(
                                    itemView.getContext(),
                                    R.color.cm_pill_bg
                            )
                    )
            );

            btn.setTextColor(
                    ContextCompat.getColor(
                            itemView.getContext(),
                            R.color.cm_green
                    )
            );

        } else {

            btn.setText(R.string.match_join_short);

            btn.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(
                                    itemView.getContext(),
                                    R.color.cm_green
                            )
                    )
            );

            btn.setTextColor(
                    ContextCompat.getColor(
                            itemView.getContext(),
                            android.R.color.white
                    )
            );
        }
    }

    @Override
    public int getItemCount() {
        return matches == null ? 0 : matches.size();
    }

    static class MatchViewHolder extends RecyclerView.ViewHolder {

        TextView tvSport, tvTime, tvTitle, tvLocation, tvPlayers;
        MaterialButton btnJoin;

        public MatchViewHolder(@NonNull View itemView) {
            super(itemView);

            tvSport = itemView.findViewById(R.id.tvMatchSport);
            tvTime = itemView.findViewById(R.id.tvMatchTime);
            tvTitle = itemView.findViewById(R.id.tvMatchTitle);
            tvLocation = itemView.findViewById(R.id.tvMatchLocation);
            tvPlayers = itemView.findViewById(R.id.tvMatchPlayers);
            btnJoin = itemView.findViewById(R.id.btnJoinMatch);
        }
    }
}
