package com.example.courtmate.ui.play;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.Club;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.JoinedMatchRepository;
import com.example.courtmate.ui.base.BaseActivity;

public class ClubMatchesActivity extends BaseActivity {

    public static final String EXTRA_CLUB_ID = "club_id";

    private Club club;
    private ClubMatchAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_club_matches);

        String clubId = getIntent().getStringExtra(EXTRA_CLUB_ID);
        if (clubId == null) {
            finish();
            return;
        }

        for (Club c : Club.sampleClubs()) {
            if (c.getId().equals(clubId)) {
                club = c;
                break;
            }
        }

        if (club == null) {
            finish();
            return;
        }

        ImageButton btnBack = findViewById(R.id.btnBack);
        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        RecyclerView rvMatches = findViewById(R.id.rvClubMatches);

        btnBack.setOnClickListener(v -> finish());
        tvTitle.setText(R.string.club_upcoming_matches);
        tvSubtitle.setText(club.getName());

        adapter = new ClubMatchAdapter(Match.getMatchesForClub(club), club);
        rvMatches.setLayoutManager(new LinearLayoutManager(this));
        rvMatches.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncJoinedState();
    }

    private void syncJoinedState() {
        if (club == null || adapter == null) return;

        new JoinedMatchRepository(this).getActiveJoinedMatchIdsForUser(this, ids -> {
            if (isFinishing() || isDestroyed()) return;
            for (Match m : Match.getMatchesForClub(club)) {
                m.setJoined(ids.contains(m.getId()));
            }
            adapter.notifyDataSetChanged();
        });
    }
}