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

            // --- 12 CLB GỐC (GIỮ NGUYÊN ID) ---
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

            // --- 12 SÂN / CLB MỚI ---
            // Badminton (+3)
            clubsCache.add(new Club(
                    "club_quan10_badminton",
                    "CLB Cầu lông Quận 10 Arena",
                    "Cụm 6 sân thảm PVC đạt chuẩn, đèn chống chói, tổ chức kèo đánh đôi mỗi tối.",
                    "Badminton",
                    142, 6, 6,
                    "Đường Thành Thái, Quận 10, TP. Hồ Chí Minh",
                    10.7735, 106.6675
            ));

            clubsCache.add(new Club(
                    "club_binh_thanh_badminton",
                    "Binh Thanh Smash Hub",
                    "Sân cầu lông trong nhà có bãi đỗ xe rộng, nhận giao lưu vãng lai và thuê theo tháng.",
                    "Badminton",
                    108, 4, 5,
                    "Đường Điện Biên Phủ, Bình Thạnh, TP. Hồ Chí Minh",
                    10.8065, 106.7140
            ));

            clubsCache.add(new Club(
                    "club_quan9_badminton",
                    "Linh Trung - Quận 9 Badminton",
                    "Không gian thoáng, giá mềm cho sinh viên khu vực Thủ Đức và Quận 9.",
                    "Badminton",
                    130, 5, 4,
                    "Đường Lê Văn Việt, TP. Thủ Đức",
                    10.8460, 106.7860
            ));

            // Pickleball (+3)
            clubsCache.add(new Club(
                    "club_lang_dh_pickleball",
                    "Làng Đại Học Pickleball Club",
                    "Cụm sân Pickleball ngoài trời có mái che, giao lưu sôi nổi buổi chiều tối.",
                    "Pickleball",
                    96, 4, 4,
                    "Khu đô thị ĐHQG, TP. Thủ Đức - Dĩ An",
                    10.8780, 106.8010
            ));

            clubsCache.add(new Club(
                    "club_an_phu_pickleball",
                    "An Phu Pickleball Court",
                    "Mặt sân tiêu chuẩn thi đấu, có cho thuê vợt và bóng tại quầy lễ tân.",
                    "Pickleball",
                    124, 5, 4,
                    "Phường An Phú, TP. Thủ Đức",
                    10.7985, 106.7480
            ));

            clubsCache.add(new Club(
                    "club_tan_phu_pickleball",
                    "Tan Phu Pickleball Social",
                    "Nhóm chơi hòa đồng, có hướng dẫn luật cơ bản cho người mới tập làm quen.",
                    "Pickleball",
                    78, 3, 3,
                    "Đường Lũy Bán Bích, Quận Tân Phú, TP. Hồ Chí Minh",
                    10.7910, 106.6280
            ));

            // Football (+3)
            clubsCache.add(new Club(
                    "club_khu_b_football",
                    "Sân bóng đá Sinh viên Khu B",
                    "Cụm sân 5 và sân 7 cỏ nhân tạo mới thay, phục vụ kèo sinh viên cả tuần.",
                    "Football",
                    210, 8, 5,
                    "Khu vực Ký túc xá Khu B ĐHQG, TP. Thủ Đức",
                    10.8820, 106.7830
            ));

            clubsCache.add(new Club(
                    "club_quan9_football",
                    "Thu Duc 7v7 Football Arena",
                    "Hệ thống sân 7 rộng rãi, đèn LED sáng rõ, có căn-tin và khu nghỉ mát.",
                    "Football",
                    148, 6, 4,
                    "Đường Đỗ Xuân Hợp, TP. Thủ Đức",
                    10.8425, 106.7950
            ));

            clubsCache.add(new Club(
                    "club_quan7_football",
                    "District 7 Mini Pitch Club",
                    "Cộng đồng đá phủi lịch sự, chia đội cân bằng, thường xuyên tổ chức giải giao hữu.",
                    "Football",
                    132, 5, 3,
                    "Đường Nguyễn Thị Thập, Quận 7, TP. Hồ Chí Minh",
                    10.7290, 106.7120
            ));

            // Volleyball (+3)
            clubsCache.add(new Club(
                    "club_phu_tho_volleyball",
                    "Phu Tho Volleyball Club",
                    "Sân bóng chuyền trong nhà mặt gỗ tiêu chuẩn, quy tụ nhiều đội trình độ khá.",
                    "Volleyball",
                    145, 5, 3,
                    "Đường Lý Thường Kiệt, Quận 11, TP. Hồ Chí Minh",
                    10.7685, 106.6575
            ));

            clubsCache.add(new Club(
                    "club_quan3_volleyball",
                    "District 3 Volleyball Squad",
                    "Nhóm bóng chuyền giao lưu sau giờ làm, không khí vui vẻ và hỗ trợ kỹ thuật.",
                    "Volleyball",
                    89, 3, 2,
                    "Đường Võ Văn Tần, Quận 3, TP. Hồ Chí Minh",
                    10.7820, 106.6880
            ));

            clubsCache.add(new Club(
                    "club_binh_tan_volleyball",
                    "Binh Tan Volleyball Center",
                    "Sân rộng, có cả bóng chuyền da và bóng chuyền hơi cho mọi lứa tuổi.",
                    "Volleyball",
                    94, 4, 2,
                    "Đường Tên Lửa, Quận Bình Tân, TP. Hồ Chí Minh",
                    10.7650, 106.6050
            ));
        }

        return clubsCache;
    }
}
