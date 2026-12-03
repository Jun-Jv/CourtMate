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
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.utils.NotificationStore;
import com.example.courtmate.utils.RouteHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
public class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.MatchViewHolder> {

    private List<Match> matches;
    private double originLatitude;
    private double originLongitude;
    private boolean hasOrigin;
    private long originGeneration;

    public MatchAdapter(List<Match> matches) {
        this.matches = matches;
    }

    public void updateData(List<Match> newMatches) {
        this.matches = newMatches;
        notifyDataSetChanged();
    }

    public void setOrigin(double latitude, double longitude) {
        originLatitude = latitude;
        originLongitude = longitude;
        hasOrigin = true;
        originGeneration++;
        notifyDataSetChanged();
    }

    public void clearOrigin() {
        hasOrigin = false;
        originGeneration++;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match_global, parent, false);
        return new MatchViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MatchViewHolder holder, int position) {
        Match match = matches.get(position);

        holder.btnJoin.setEnabled(true);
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

        String matchId = match.getId();
        long boundGeneration = originGeneration;
        holder.boundMatchId = matchId;
        holder.boundOriginGeneration = boundGeneration;
        holder.tvLocation.setText("\uD83D\uDCCD " + match.getLocation() + " \u00B7 -- km");

        if (hasOrigin) {
            RouteHelper.getDistanceAsync(
                    originLatitude,
                    originLongitude,
                    match.getLatitude(),
                    match.getLongitude(),
                    distanceText -> {
                        int currentPosition = holder.getBindingAdapterPosition();
                        if (currentPosition != RecyclerView.NO_POSITION
                                && currentPosition < matches.size()
                                && matches.get(currentPosition).getId().equals(matchId)
                                && matchId.equals(holder.boundMatchId)
                                && holder.boundOriginGeneration == boundGeneration) {
                            holder.tvLocation.setText(
                                    "\uD83D\uDCCD " + match.getLocation()
                                            + " \u00B7 " + distanceText
                            );
                        }
                    }
            );
        }

        updateJoinButtonUI(holder.btnJoin, match.isJoined(), holder.itemView);

        holder.btnJoin.setOnClickListener(v -> {

            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition == RecyclerView.NO_POSITION) {
                return;
            }

            Match selectedMatch = matches.get(currentPosition);
            JoinedMatchRepository repo = new JoinedMatchRepository(v.getContext());

            holder.btnJoin.setEnabled(false);

            if (!selectedMatch.isJoined()) {

                if (selectedMatch.getCurrentPlayers() >= selectedMatch.getMaxPlayers()) {
                    Toast.makeText(
                            v.getContext(),
                            R.string.match_full_toast,
                            Toast.LENGTH_SHORT
                    ).show();
                    holder.btnJoin.setEnabled(true);
                    return;
                }

                repo.joinMatch(
                        v.getContext(),
                        selectedMatch,
                        selectedMatch.getTitle(),
                        selectedMatch.getTime(),
                        selectedMatch.getLocation(),
                        success -> {
                            holder.btnJoin.setEnabled(true);

                            if (Boolean.TRUE.equals(success)) {
                                selectedMatch.setCurrentPlayers(
                                        selectedMatch.getCurrentPlayers() + 1
                                );
                                selectedMatch.setJoined(true);

                                int idx = matches.indexOf(selectedMatch);
                                if (idx != -1) {
                                    notifyItemChanged(idx);
                                }

                                showJoinSuccessDialog(v.getContext(), selectedMatch);
                            } else {
                                Toast.makeText(
                                        v.getContext(),
                                        R.string.error_generic,
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                );

            } else {

                repo.leaveMatch(
                        v.getContext(),
                        selectedMatch.getId(),
                        success -> {
                            holder.btnJoin.setEnabled(true);

                            if (Boolean.TRUE.equals(success)) {
                                selectedMatch.setCurrentPlayers(
                                        Math.max(0, selectedMatch.getCurrentPlayers() - 1)
                                );
                                selectedMatch.setJoined(false);

                                int idx = matches.indexOf(selectedMatch);
                                if (idx != -1) {
                                    notifyItemChanged(idx);
                                }

                                NotificationStore.addAndNotify(
                                        v.getContext(),
                                        v.getContext().getString(
                                                R.string.notification_left_match,
                                                selectedMatch.getTitle()
                                        ),
                                        AppNotification.CATEGORY_MATCHES,
                                        AppNotification.TYPE_CANCELLED
                                );
                            } else {
                                Toast.makeText(
                                        v.getContext(),
                                        R.string.error_generic,
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                );
            }
        });

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), MatchDetailActivity.class);
            intent.putExtra(MatchDetailActivity.EXTRA_MATCH_ID, match.getId());
            v.getContext().startActivity(intent);
        });
    }
    private void showJoinSuccessDialog(Context context, Match match) {
        Activity activity = null;
        Context c = context;
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) {
                activity = (Activity) c;
                break;
            }
            c = ((ContextWrapper) c).getBaseContext();
        }
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        final Activity host = activity;
        String message = match.getTitle() + "\n" + match.getTime() + "\n" + match.getLocation();

        new MaterialAlertDialogBuilder(host, R.style.ThemeOverlay_CourtMate_Green)
                .setTitle(R.string.join_success_title)
                .setMessage(message)
                .setPositiveButton(R.string.join_success_view_bookings, (dialog, which) ->
                        host.startActivity(new Intent(host, MyBookingsActivity.class)))
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }
    private void updateJoinButtonUI(MaterialButton btn, boolean isJoined, View itemView) {

        if (isJoined) {

            btn.setText(R.string.match_joined_short);

            btn.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(itemView.getContext(), R.color.cm_pill_bg)
                    )
            );

            btn.setTextColor(
                    ContextCompat.getColor(itemView.getContext(), R.color.cm_green)
            );

        } else {

            btn.setText(R.string.match_join_short);

            btn.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(itemView.getContext(), R.color.cm_green)
                    )
            );

            btn.setTextColor(
                    ContextCompat.getColor(itemView.getContext(), android.R.color.white)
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
        String boundMatchId;
        long boundOriginGeneration;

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