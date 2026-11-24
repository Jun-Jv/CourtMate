
package com.example.courtmate.model;

import java.util.ArrayList;
import java.util.List;

public class Club {

    private final String id;
    private final String name;
    private final String description;
    private final String sport;
    private int memberCount;
    private final int matchCount;
    private final int courtCount;
    private final String address;
    private final double latitude;
    private final double longitude;

    public Club(
            String id,
            String name,
            String description,
            String sport,
            int memberCount,
            int matchCount,
            int courtCount,
            String address,
            double latitude,
            double longitude) {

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

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getSport() {
        return sport;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public int getMatchCount() {
        return matchCount;
    }

    public int getCourtCount() {
        return courtCount;
    }

    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    private static List<Club> clubsCache;

    public static List<Club> sampleClubs() {

        if (clubsCache == null) {

            clubsCache = new ArrayList<>();

            // ================= BADMINTON =================

            clubsCache.add(new Club(
                    "club_nong_lam",
                    "Nhà thi đấu Trường Đại học Nông Lâm",
                    "Sân cầu lông tiêu chuẩn, không gian thoáng mát, phù hợp cho sinh viên và người chơi.",
                    "Badminton",
                    150, 5, 4,
                    "Khu phố 6, Phường Linh Trung, TP. Thủ Đức",
                    10.8704, 106.7892
            ));

            clubsCache.add(new Club(
                    "club_tan_binh",
                    "Tan Binh Badminton Club",
                    "Cộng đồng cầu lông dành cho người chơi ở nhiều trình độ.",
                    "Badminton",
                    128, 3, 2,
                    "Sân cầu lông Tân Bình, TP. Hồ Chí Minh",
                    10.8012, 106.6523
            ));

            clubsCache.add(new Club(
                    "club_thu_duc_badminton",
                    "Thu Duc Badminton Club",
                    "Giao lưu cầu lông, luyện tập kỹ thuật và kết nối người chơi.",
                    "Badminton",
                    95, 4, 3,
                    "Khu vực Linh Trung, TP. Thủ Đức",
                    10.8500, 106.7700
            ));

            // ================= PICKLEBALL =================

            clubsCache.add(new Club(
                    "club_thao_dien",
                    "Thao Dien Pickleball",
                    "Cộng đồng Pickleball thân thiện, phù hợp cả người mới bắt đầu.",
                    "Pickleball",
                    76, 1, 1,
                    "Khu vực Thảo Điền, TP. Thủ Đức",
                    10.8039, 106.7312
            ));

            clubsCache.add(new Club(
                    "club_binh_thanh_pickleball",
                    "Binh Thanh Pickleball Club",
                    "Giao lưu Pickleball cuối tuần và luyện tập theo nhóm.",
                    "Pickleball",
                    88, 3, 2,
                    "Khu vực Bình Thạnh, TP. Hồ Chí Minh",
                    10.8100, 106.7100
            ));

            clubsCache.add(new Club(
                    "club_district7_pickleball",
                    "Saigon Pickleball Community",
                    "Cộng đồng dành cho người yêu thích Pickleball ở nhiều trình độ.",
                    "Pickleball",
                    112, 4, 3,
                    "Khu vực Quận 7, TP. Hồ Chí Minh",
                    10.7300, 106.7200
            ));

            // ================= FOOTBALL =================

            clubsCache.add(new Club(
                    "club_phu_nhuan_football",
                    "Phu Nhuan Football Club",
                    "Cộng đồng bóng đá giao lưu, tổ chức các trận đấu sân mini.",
                    "Football",
                    135, 6, 3,
                    "Khu vực Phú Nhuận, TP. Hồ Chí Minh",
                    10.7993, 106.6801
            ));

            clubsCache.add(new Club(
                    "club_thu_duc_football",
                    "Thu Duc Football Community",
                    "Tìm đồng đội, tổ chức trận bóng và giao lưu cuối tuần.",
                    "Football",
                    160, 5, 4,
                    "Khu vực TP. Thủ Đức, TP. Hồ Chí Minh",
                    10.8500, 106.7600
            ));

            clubsCache.add(new Club(
                    "club_go_vap_football",
                    "Go Vap Football Club",
                    "Cộng đồng bóng đá phong trào dành cho người yêu thể thao.",
                    "Football",
                    105, 3, 2,
                    "Khu vực Gò Vấp, TP. Hồ Chí Minh",
                    10.8380, 106.6650
            ));

            // ================= VOLLEYBALL =================

            clubsCache.add(new Club(
                    "club_binh_thanh_volleyball",
                    "Binh Thanh Volleyball Club",
                    "Cộng đồng bóng chuyền giao lưu, phù hợp với nhiều trình độ.",
                    "Volleyball",
                    92, 3, 2,
                    "Khu vực Bình Thạnh, TP. Hồ Chí Minh",
                    10.8105, 106.7105
            ));

            clubsCache.add(new Club(
                    "club_thu_duc_volleyball",
                    "Thu Duc Volleyball Community",
                    "Tổ chức luyện tập và các trận bóng chuyền giao hữu.",
                    "Volleyball",
                    118, 4, 2,
                    "Khu vực TP. Thủ Đức, TP. Hồ Chí Minh",
                    10.8505, 106.7705
            ));

            clubsCache.add(new Club(
                    "club_go_vap_volleyball",
                    "Go Vap Volleyball Club",
                    "Kết nối người chơi bóng chuyền và tìm đội tham gia thi đấu.",
                    "Volleyball",
                    84, 2, 1,
                    "Khu vực Gò Vấp, TP. Hồ Chí Minh",
                    10.8380, 106.6650
            ));
        }

        return clubsCache;
    }
}
