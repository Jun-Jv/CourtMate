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
import com.example.courtmate.model.Club;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.RouteHelper;
import com.example.courtmate.utils.LocationUtils;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class ClubMatchAdapter extends RecyclerView.Adapter<ClubMatchAdapter.MatchViewHolder> {

    private final List<Match> matches;
    private final Club club;

    public ClubMatchAdapter(List<Match> matches, Club club) {
        this.matches = matches;
        this.club = club;
    }

    private int findPositionById(String matchId) {
        if (matchId == null || matches == null) return -1;
        for (int i = 0; i < matches.size(); i++) {
            Match item = matches.get(i);
            if (item != null && matchId.equals(item.getId())) {
                return i;
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_match, parent, false);
        return new MatchViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MatchViewHolder holder, int position) {
        Match match = matches.get(position);
        JoinedMatchRepository joinedMatchRepository = new JoinedMatchRepository(holder.itemView.getContext());

        holder.btnJoin.setEnabled(true);
        holder.tvSport.setText(match.getSport());
        holder.tvTime.setText(match.getTime());
        holder.tvTitle.setText(match.getTitle());
        holder.tvPlayers.setText(holder.itemView.getContext().getString(R.string.match_players_count, match.getCurrentPlayers(), match.getMaxPlayers()));

        String matchId = match.getId();
        holder.boundMatchId = matchId;
        holder.tvLocation.setText("📍 " + match.getLocation() + " · -- km");
        LocationUtils.getCurrentLocation(holder.itemView.getContext(), location -> {
            if (location == null) return;
            RouteHelper.getDistanceAsync(
                    location.getLatitude(),
                    location.getLongitude(),
                    match.getLatitude(),
                    match.getLongitude(),
                    distanceText -> {
                        int currentPosition = holder.getBindingAdapterPosition();
                        if (currentPosition != RecyclerView.NO_POSITION
                                && currentPosition < matches.size()
                                && matches.get(currentPosition).getId().equals(matchId)
                                && matchId.equals(holder.boundMatchId)) {
                            holder.tvLocation.setText(
                                    "📍 " + match.getLocation() + " · " + distanceText
                            );
                        }
                    }
            );
        });

        if (match.isJoined()) {
            holder.btnJoin.setText(R.string.match_joined_short);
            holder.btnJoin.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.getContext(), R.color.cm_pill_bg)));
            holder.btnJoin.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.cm_green));
        } else {
            holder.btnJoin.setText(R.string.match_join_short);
            holder.btnJoin.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.getContext(), R.color.cm_green)));
            holder.btnJoin.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.white));
        }

        holder.btnJoin.setOnClickListener(v -> {
            holder.btnJoin.setEnabled(false);
            if (!match.isJoined()) {
                if (match.getCurrentPlayers() >= match.getMaxPlayers()) {
                    Toast.makeText(v.getContext(), R.string.match_full_toast, Toast.LENGTH_SHORT).show();
                    holder.btnJoin.setEnabled(true);
                    return;
                }
                joinedMatchRepository.joinMatch(v.getContext(), match, match.getTitle(), match.getTime(), match.getLocation(), success -> {
                    int matchIndex = findPositionById(match.getId());
                    if (Boolean.TRUE.equals(success)) {
                        if (matchIndex != -1) {
                            Match targetMatch = matches.get(matchIndex);
                            targetMatch.setCurrentPlayers(targetMatch.getCurrentPlayers() + 1);
                            targetMatch.setJoined(true);
                        }
                    } else {
                        Toast.makeText(v.getContext(), R.string.error_generic, Toast.LENGTH_SHORT).show();
                    }

                    if (matchIndex != -1) {
                        int pos = holder.getBindingAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION && pos < matches.size()) {
                            Match currentBound = matches.get(pos);
                            if (currentBound != null && currentBound.getId().equals(match.getId())) {
                                holder.btnJoin.setEnabled(true);
                            }
                        }
                        notifyItemChanged(matchIndex);
                    }
                });
            } else {
                joinedMatchRepository.leaveMatch(v.getContext(), match.getId(), success -> {
                    int matchIndex = findPositionById(match.getId());
                    if (Boolean.TRUE.equals(success)) {
                        if (matchIndex != -1) {
                            Match targetMatch = matches.get(matchIndex);
                            targetMatch.setCurrentPlayers(Math.max(0, targetMatch.getCurrentPlayers() - 1));
                            targetMatch.setJoined(false);
                            NotificationStore.addAndNotify(
                                    v.getContext(),
                                    v.getContext().getString(R.string.notification_left_match, targetMatch.getTitle()),
                                    AppNotification.CATEGORY_MATCHES,
                                    AppNotification.TYPE_CANCELLED
                            );
                        }
                    } else {
                        Toast.makeText(v.getContext(), R.string.error_generic, Toast.LENGTH_SHORT).show();
                    }

                    if (matchIndex != -1) {
                        int pos = holder.getBindingAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION && pos < matches.size()) {
                            Match currentBound = matches.get(pos);
                            if (currentBound != null && currentBound.getId().equals(match.getId())) {
                                holder.btnJoin.setEnabled(true);
                            }
                        }
                        notifyItemChanged(matchIndex);
                    }
                });
            }
        });

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), MatchDetailActivity.class);
            intent.putExtra(MatchDetailActivity.EXTRA_MATCH_ID, match.getId());
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return matches.size();
    }

    static class MatchViewHolder extends RecyclerView.ViewHolder {
        TextView tvSport, tvTime, tvTitle, tvLocation, tvPlayers;
        MaterialButton btnJoin;
        String boundMatchId;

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
