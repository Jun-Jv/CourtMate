package com.example.courtmate.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MatchPricingTest {

    @Test
    public void defaultCourtRateAndDurationProduceRentalTotal() {
        assertEquals(
                240_000L,
                MatchPricing.calculateTotalCourtPrice(0L, 0)
        );
    }

    @Test
    public void viewerIsIncludedOnlyWhenNotAlreadyJoined() {
        assertEquals(6, MatchPricing.getShareCount(5, false));
        assertEquals(5, MatchPricing.getShareCount(5, true));
    }

    @Test
    public void perPersonShareRoundsUpToNextThousand() {
        assertEquals(41_000L, MatchPricing.calculatePerPersonShare(241_000L, 6));
    }

}
