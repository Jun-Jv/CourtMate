package com.example.courtmate.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Match {
    private final String id;
    private final String sport;
    private final String time;
    private final String title;
    private final String location;
    private int currentPlayers;
    private final int maxPlayers;
    private final double latitude;
    private final double longitude;
    private final String skillLevel;
    private long courtHourlyPriceVnd;
    private int durationHours;
    private long totalCourtPrice;
    private boolean isJoined = false;

    public Match(String id, String sport, String time, String title,
                 String location, int currentPlayers, int maxPlayers,
                 double latitude, double longitude,
                 long courtHourlyPriceVnd, int durationHours, String skillLevel) {

        this.id = id;
        this.sport = sport;
        this.time = time;
        this.title = title;
        this.location = location;
        this.currentPlayers = currentPlayers;
        this.maxPlayers = maxPlayers;
        this.latitude = latitude;
        this.longitude = longitude;
        this.skillLevel = skillLevel;
        this.courtHourlyPriceVnd = courtHourlyPriceVnd > 0
                ? courtHourlyPriceVnd
                : MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND;
        this.durationHours = durationHours > 0
                ? durationHours
                : MatchPricing.DEFAULT_MATCH_DURATION_HOURS;
        this.totalCourtPrice = MatchPricing.calculateTotalCourtPrice(
                this.courtHourlyPriceVnd,
                this.durationHours
        );
    }

    public Match(String id, String sport, String time, String title,
                 String location, int currentPlayers, int maxPlayers,
                 double latitude, double longitude, String skillLevel) {

        this(id, sport, time, title, location,
                currentPlayers, maxPlayers,
                latitude, longitude,
                MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                skillLevel);
    }

    @Deprecated
    public Match(String id, String sport, String time, String title,
                 String location, int currentPlayers, int maxPlayers,
                 double latitude, double longitude,
                 long legacyPricePerPersonVnd, String skillLevel) {
        this(id, sport, time, title, location,
                currentPlayers, maxPlayers,
                latitude, longitude,
                MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                skillLevel);
    }

    public String getId() {
        return id;
    }

    public String getSport() {
        return sport;
    }

    public String getTime() {
        return time;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public int getCurrentPlayers() {
        return currentPlayers;
    }

    public void setCurrentPlayers(int currentPlayers) {
        this.currentPlayers = currentPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getSkillLevel() {
        return skillLevel;
    }

    public long getCourtHourlyPriceVnd() {
        return courtHourlyPriceVnd > 0
                ? courtHourlyPriceVnd
                : MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND;
    }

    public int getDurationHours() {
        return durationHours > 0
                ? durationHours
                : MatchPricing.DEFAULT_MATCH_DURATION_HOURS;
    }

    public long getTotalCourtPrice() {
        return totalCourtPrice > 0
                ? totalCourtPrice
                : MatchPricing.calculateTotalCourtPrice(
                        getCourtHourlyPriceVnd(),
                        getDurationHours()
                );
    }

    public boolean isJoined() {
        return isJoined;
    }

    public void setJoined(boolean joined) {
        isJoined = joined;
    }

    public void syncJoinedState(boolean joined) {
        if (isJoined != joined) {
            currentPlayers = Math.max(0, currentPlayers + (joined ? 1 : -1));
            isJoined = joined;
        }
    }

    private static final Map<String, List<Match>> clubMatchesCache =
            new HashMap<>();

    public static List<Match> getMatchesForClub(Club club) {

        if (club == null) {
            return new ArrayList<>();
        }

        if (!clubMatchesCache.containsKey(club.getId())) {

            List<Match> matches = new ArrayList<>();

            String sport = club.getSport();
            String location1 = club.getAddress() + " (Sân 1)";
            String location2 = club.getAddress() + " (Sân 2)";

            String title1;
            String title2;

            if ("Football".equalsIgnoreCase(sport)) {
                title1 = "Friendly football match";
                title2 = "Weekend football challenge";
            } else if ("Pickleball".equalsIgnoreCase(sport)) {
                title1 = "Pickleball friendly rally";
                title2 = "Pickleball training session";
            } else if ("Volleyball".equalsIgnoreCase(sport)) {
                title1 = "Friendly volleyball match";
                title2 = "Volleyball team practice";
            } else {
                title1 = "Friendly doubles - all levels";
                title2 = "Training night: smash drills";
            }

            matches.add(new Match(
                    club.getId() + "_m1",
                    sport,
                    "Today - 19:00",
                    title1,
                    location1,
                    6, 10,
                    club.getLatitude(),
                    club.getLongitude(),
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "All Levels"
            ));

            matches.add(new Match(
                    club.getId() + "_m2",
                    sport,
                    "Thu - 19:30",
                    title2,
                    location2,
                    8, 12,
                    club.getLatitude(),
                    club.getLongitude(),
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Intermediate"
            ));

            clubMatchesCache.put(club.getId(), matches);
        }

        return clubMatchesCache.get(club.getId());
    }

    private static List<Match> globalMatchesCache;

    public static List<Match> getGlobalMatches() {

        if (globalMatchesCache == null) {

            globalMatchesCache = new ArrayList<>();

            // BADMINTON
            globalMatchesCache.add(new Match(
                    "g1", "Badminton",
                    "Today - 19:00",
                    "Friendly doubles - all levels",
                    "Sân cầu lông Tân Bình",
                    6, 10,
                    10.8012, 106.6523,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "All Levels"
            ));

            globalMatchesCache.add(new Match(
                    "g4", "Badminton",
                    "Sun - 08:00",
                    "Weekend smash session",
                    "Nhà thi đấu Nông Lâm",
                    4, 8,
                    10.8704, 106.7892,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Intermediate"
            ));

            globalMatchesCache.add(new Match(
                    "g5", "Badminton",
                    "Tomorrow - 18:00",
                    "Beginner badminton practice",
                    "Sân cầu lông Thủ Đức",
                    3, 8,
                    10.8500, 106.7700,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Beginner"
            ));

            // PICKLEBALL
            globalMatchesCache.add(new Match(
                    "g2", "Pickleball",
                    "Tomorrow - 06:30",
                    "Morning rally for beginners",
                    "Sân Pickleball Thảo Điền",
                    3, 8,
                    10.8039, 106.7312,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Beginner"
            ));

            globalMatchesCache.add(new Match(
                    "g6", "Pickleball",
                    "Sat - 16:00",
                    "Weekend pickleball meetup",
                    "Sân Pickleball Bình Thạnh",
                    5, 8,
                    10.8100, 106.7100,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Intermediate"
            ));

            // FOOTBALL
            globalMatchesCache.add(new Match(
                    "g3", "Football",
                    "Sat - 17:00",
                    "5-a-side mini match",
                    "Sân mini Phú Nhuận",
                    9, 10,
                    10.7993, 106.6801,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Advanced"
            ));

            globalMatchesCache.add(new Match(
                    "g7", "Football",
                    "Sun - 16:30",
                    "Friendly football for everyone",
                    "Sân bóng đá Thủ Đức",
                    7, 10,
                    10.8500, 106.7600,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "All Levels"
            ));

            // VOLLEYBALL
            globalMatchesCache.add(new Match(
                    "g8", "Volleyball",
                    "Today - 17:30",
                    "Friendly volleyball match",
                    "Sân bóng chuyền Bình Thạnh",
                    8, 12,
                    10.8105, 106.7105,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "All Levels"
            ));

            globalMatchesCache.add(new Match(
                    "g9", "Volleyball",
                    "Sun - 08:00",
                    "Weekend volleyball practice",
                    "Nhà thi đấu Thủ Đức",
                    6, 12,
                    10.8505, 106.7705,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Intermediate"
            ));

            globalMatchesCache.add(new Match(
                    "g10", "Volleyball",
                    "Tomorrow - 18:30",
                    "Volleyball for beginners",
                    "Sân thể thao Gò Vấp",
                    5, 12,
                    10.8380, 106.6650,
                    MatchPricing.DEFAULT_HOURLY_COURT_PRICE_VND,
                    MatchPricing.DEFAULT_MATCH_DURATION_HOURS,
                    "Beginner"
            ));
        }

        return globalMatchesCache;
    }

    public static Match getMatchById(String id) {
        if (id == null) {
            return null;
        }

        for (Match match : getGlobalMatches()) {
            if (match.getId().equals(id)) {
                return match;
            }
        }

        for (List<Match> list : clubMatchesCache.values()) {
            for (Match match : list) {
                if (match.getId().equals(id)) {
                    return match;
                }
            }
        }

        // Cache club có thể chưa được nạp (vd: vừa mở lại app) -> nạp rồi tìm lại
        for (Club club : Club.sampleClubs()) {
            for (Match match : getMatchesForClub(club)) {
                if (match.getId().equals(id)) {
                    return match;
                }
            }
        }

        return null;
    }
}


