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
    private boolean isJoined = false;

    public Match(String id, String sport, String time, String title, String location, int currentPlayers, int maxPlayers, double latitude, double longitude, String skillLevel) {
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
    }

    public String getId() { return id; }
    public String getSport() { return sport; }
    public String getTime() { return time; }
    public String getTitle() { return title; }
    public String getLocation() { return location; }
    public int getCurrentPlayers() { return currentPlayers; }
    public void setCurrentPlayers(int currentPlayers) { this.currentPlayers = currentPlayers; }
    public int getMaxPlayers() { return maxPlayers; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getSkillLevel() { return skillLevel; }
    public boolean isJoined() { return isJoined; }
    public void setJoined(boolean joined) { isJoined = joined; }

    // Cache cho kèo của Club
    private static Map<String, List<Match>> clubMatchesCache = new HashMap<>();

    public static List<Match> getMatchesForClub(Club club) {
        if (!clubMatchesCache.containsKey(club.getId())) {
            List<Match> matches = new ArrayList<>();
            String location1 = club.getAddress() + " (Sân 1)";
            String location2 = club.getAddress() + " (Sân 2)";

            matches.add(new Match(club.getId() + "_m1", "Badminton", "Today - 19:00", "Friendly doubles - all levels", location1, 6, 10, club.getLatitude(), club.getLongitude(), "All Levels"));
            matches.add(new Match(club.getId() + "_m2", "Badminton", "Thu - 19:30", "Training night: smash drills", location2, 8, 12, club.getLatitude(), club.getLongitude(), "Intermediate"));

            clubMatchesCache.put(club.getId(), matches);
        }
        return clubMatchesCache.get(club.getId());
    }

    // Cache cho kèo toàn cầu
    private static List<Match> globalMatchesCache;

    public static List<Match> getGlobalMatches() {
        if (globalMatchesCache == null) {
            globalMatchesCache = new ArrayList<>();
            globalMatchesCache.add(new Match("g1", "Badminton", "Today - 19:00", "Friendly doubles - all levels", "Sân cầu lông Tân Bình", 6, 10, 10.8012, 106.6523, "All Levels"));
            globalMatchesCache.add(new Match("g2", "Pickleball", "Tomorrow - 06:30", "Morning rally for beginners", "Sân Pickleball Thảo Điền", 3, 8, 10.8039, 106.7312, "Beginner"));
            globalMatchesCache.add(new Match("g3", "Football", "Sat - 17:00", "5-a-side mini match", "Sân mini Phú Nhuận", 9, 10, 10.7993, 106.6801, "Advanced"));
            globalMatchesCache.add(new Match("g4", "Badminton", "Sun - 08:00", "Weekend smash session", "Nhà thi đấu Nông Lâm", 4, 8, 10.8704, 106.7892, "Intermediate"));
        }
        return globalMatchesCache;
    }

    // Hàm tìm kèo theo ID (Dùng cho MatchDetailActivity)
    public static Match getMatchById(String id) {
        if (id == null) return null;

        for (Match m : getGlobalMatches()) {
            if (m.getId().equals(id)) return m;
        }

        for (List<Match> list : clubMatchesCache.values()) {
            for (Match m : list) {
                if (m.getId().equals(id)) return m;
            }
        }
        return null;
    }
}