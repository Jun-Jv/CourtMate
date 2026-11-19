package com.example.courtmate.model;

import java.util.ArrayList;
import java.util.List;

public class Club {
    private final String id;
    private final String name;
    private final String description;
    private final String sport;
    private int memberCount; // Bỏ final để cập nhật được
    private final int matchCount;
    private final int courtCount;
    private final String address;
    private final double latitude;
    private final double longitude;

    public Club(String id, String name, String description, String sport, int memberCount, int matchCount, int courtCount, String address, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sport = sport;
        this.memberCount = memberCount;
        this.matchCount = matchCount;
        this.courtCount = courtCount;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getSport() { return sport; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; } // Hàm mới
    public int getMatchCount() { return matchCount; }
    public int getCourtCount() { return courtCount; }
    public String getAddress() { return address; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    // Dùng Cache để đồng bộ dữ liệu toàn app
    private static List<Club> clubsCache;

    public static List<Club> sampleClubs() {
        if (clubsCache == null) {
            clubsCache = new ArrayList<>();
            clubsCache.add(new Club("club_nong_lam", "Nhà thi đấu Trường Đại học Nông Lâm",
                    "Sân cầu lông tiêu chuẩn, không gian thoáng mát, phục vụ sinh viên và người dân khu vực Thủ Đức.",
                    "Badminton", 150, 5, 4, "Khu phố 6, Phường Linh Trung, TP. Thủ Đức", 10.8704, 106.7892));

            clubsCache.add(new Club("club_tan_binh", "Tan Binh Badminton Club", "Friendly community for players of all levels in Tân Bình.", "Badminton", 128, 3, 2, "Sân cầu lông Tân Bình, Quận Tân Bình", 10.8012, 106.6523));

            clubsCache.add(new Club("club_thao_dien", "Thao Dien Pickleball", "Pickleball - 76 members. Beginner friendly, weekend mornings.", "Pickleball", 76, 1, 1, "Thảo Điền, TP. Thủ Đức", 10.8039, 106.7312));
        }
        return clubsCache;
    }
}