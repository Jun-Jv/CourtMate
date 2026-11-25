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
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class ClubMatchAdapter extends RecyclerView.Adapter<ClubMatchAdapter.MatchViewHolder> {

    private final List<Match> matches;
    private final Club club;

    public ClubMatchAdapter(List<Match> matches, Club club) {
        this.matches = matches;
        this.club = club;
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

        holder.tvSport.setText(match.getSport());
        holder.tvTime.setText(match.getTime());
        holder.tvTitle.setText(match.getTitle());
        holder.tvPlayers.setText(holder.itemView.getContext().getString(R.string.match_players_count, match.getCurrentPlayers(), match.getMaxPlayers()));

        holder.tvLocation.setText("📍 " + match.getLocation());
        RouteHelper.getDistanceAsync(club.getLatitude(), club.getLongitude(), distanceText -> {
            holder.tvLocation.setText("📍 " + match.getLocation() + " · " + distanceText);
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
            if (!match.isJoined()) {
                if (match.getCurrentPlayers() >= match.getMaxPlayers()) {
                    Toast.makeText(v.getContext(), R.string.match_full_toast, Toast.LENGTH_SHORT).show();
                    return;
                }
                match.setCurrentPlayers(match.getCurrentPlayers() + 1);
                match.setJoined(true);
                joinedMatchRepository.joinMatch(v.getContext(), match, match.getTitle(), match.getTime(), match.getLocation(), res -> {});
            } else {
                match.setCurrentPlayers(match.getCurrentPlayers() - 1);
                match.setJoined(false);
                joinedMatchRepository.leaveMatch(v.getContext(), match.getId(), res -> {});
                NotificationStore.addAndNotify(
                        v.getContext(),
                        v.getContext().getString(R.string.notification_left_match, match.getTitle()),
                        AppNotification.CATEGORY_MATCHES,
                        AppNotification.TYPE_CANCELLED
                );
            }
            notifyItemChanged(position);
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
