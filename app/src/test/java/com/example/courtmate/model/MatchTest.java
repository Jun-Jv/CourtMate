package com.example.courtmate.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MatchTest {

    @Test
    public void syncJoinedStateAdjustsParticipantCountOnce() {
        Match match = new Match(
                "match-1",
                "Badminton",
                "Today - 19:00",
                "Friendly match",
                "Court",
                3,
                8,
                10.0,
                106.0,
                MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                "All levels"
        );

        match.syncJoinedState(true);
        match.syncJoinedState(true);
        assertEquals(4, match.getCurrentPlayers());

        match.syncJoinedState(false);
        assertEquals(3, match.getCurrentPlayers());
    }
}
