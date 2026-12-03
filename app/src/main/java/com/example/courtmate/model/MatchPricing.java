package com.example.courtmate.model;

public final class MatchPricing {

    public static final long DEFAULT_HOURLY_COURT_PRICE_VND = 120_000L;
    public static final int DEFAULT_MATCH_DURATION_HOURS = 2;

    private static final long ROUNDING_UNIT_VND = 1_000L;

    private MatchPricing() {
    }

    public static long calculateTotalCourtPrice(long hourlyPriceVnd, int durationHours) {
        long safeHourlyPrice = hourlyPriceVnd > 0
                ? hourlyPriceVnd
                : DEFAULT_HOURLY_COURT_PRICE_VND;
        int safeDuration = durationHours > 0
                ? durationHours
                : DEFAULT_MATCH_DURATION_HOURS;
        return Math.multiplyExact(safeHourlyPrice, safeDuration);
    }

    public static int getShareCount(int currentPlayers, boolean viewerJoined) {
        int existingPlayers = Math.max(0, currentPlayers);
        return Math.max(1, existingPlayers + (viewerJoined ? 0 : 1));
    }

    public static long calculatePerPersonShare(long totalAmountVnd, int participantCount) {
        if (totalAmountVnd <= 0) {
            return 0L;
        }

        long count = Math.max(1, participantCount);
        long exactShareRoundedUp = totalAmountVnd / count;
        if (totalAmountVnd % count != 0) {
            exactShareRoundedUp++;
        }

        long roundedThousands = exactShareRoundedUp / ROUNDING_UNIT_VND;
        if (exactShareRoundedUp % ROUNDING_UNIT_VND != 0) {
            roundedThousands++;
        }
        return Math.multiplyExact(roundedThousands, ROUNDING_UNIT_VND);
    }

}
