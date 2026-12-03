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
import com.example.courtmate.model.AppNotification;
import com.example.courtmate.model.Club;
import com.example.courtmate.utils.ClubManager;
import com.example.courtmate.utils.LocationUtils;
import com.example.courtmate.utils.NotificationStore;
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

            String[] words = club.getName().split(" ");
            String initials = words[0].substring(0, 1);
            if (words.length > 1) initials += words[1].substring(0, 1);
            tvLogo.setText(initials.toUpperCase(Locale.getDefault()));

            int[] colors = {0xFF2E9E6F, 0xFF1877F2, 0xFFE67E22, 0xFF9B59B6, 0xFFE74C3C};
            int color = colors[Math.abs(club.getName().hashCode()) % colors.length];
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);
            tvLogo.setBackground(bg);

            bindClubMeta(club);
            updateJoinButton(btnJoin, ClubManager.isJoined(itemView.getContext(), club.getId()));

            btnJoin.setOnClickListener(v -> {
                boolean isJoined = ClubManager.isJoined(itemView.getContext(), club.getId());
                if (isJoined) {
                    ClubManager.leaveClub(itemView.getContext(), club.getId());
                    NotificationStore.addAndNotify(
                            v.getContext(),
                            v.getContext().getString(R.string.notification_left_club, club.getName()),
                            AppNotification.CATEGORY_CLUBS,
                            AppNotification.TYPE_CANCELLED
                    );
                } else {
                    ClubManager.joinClub(itemView.getContext(), club.getId());
                    NotificationStore.addAndNotify(
                            v.getContext(),
                            v.getContext().getString(R.string.notification_joined_club, club.getName()),
                            AppNotification.CATEGORY_CLUBS,
                            AppNotification.TYPE_CLUB_JOINED
                    );
                }
                bindClubMeta(club);
                updateJoinButton(btnJoin, !isJoined);
            });

            itemView.setOnClickListener(v -> {
                Intent intent = new Intent(itemView.getContext(), ClubDetailActivity.class);
                intent.putExtra(ClubDetailActivity.EXTRA_CLUB_ID, club.getId());
                itemView.getContext().startActivity(intent);
            });
        }

        private void bindClubMeta(Club club) {
            int memberCount = ClubManager.getAdjustedMemberCount(itemView.getContext(), club);
            tvDesc.setText(itemView.getContext().getString(
                    R.string.club_description_meta,
                    club.getSport(),
                    memberCount,
                    itemView.getContext().getString(R.string.club_distance_calculating),
                    club.getDescription()
            ));
            LocationUtils.getCurrentLocation(itemView.getContext(), location -> {
                if (location == null) {
                    tvDesc.setText(itemView.getContext().getString(
                            R.string.club_description_meta,
                            club.getSport(),
                            memberCount,
                            "",
                            club.getDescription()
                    ));
                    return;
                }
                double distance = LocationUtils.calculateDistance(
                        location.getLatitude(),
                        location.getLongitude(),
                        club.getLatitude(),
                        club.getLongitude()
                );
                String distanceStr = itemView.getContext().getString(R.string.club_distance_km, distance);
                tvDesc.setText(itemView.getContext().getString(
                        R.string.club_description_meta,
                        club.getSport(),
                        memberCount,
                        distanceStr,
                        club.getDescription()
                ));
            });
        }

        private void updateJoinButton(MaterialButton btn, boolean isJoined) {
            if (isJoined) {
                btn.setText(R.string.match_joined_short);
                btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cm_pill_bg)));
                btn.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cm_pill_bg)));
                btn.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.cm_green));
            } else {
                btn.setText(R.string.match_join_short);
                btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), android.R.color.white)));
                btn.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cm_green)));
                btn.setStrokeWidth((int) (1 * itemView.getResources().getDisplayMetrics().density));
                btn.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.cm_green));
            }
        }
    }
}