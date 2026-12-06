package com.example.courtmate.ai;

import android.content.Context;
import android.location.Location;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.Club;
import com.example.courtmate.model.Match;
import com.example.courtmate.repository.VenueRepository;
import com.example.courtmate.ui.profile.ProfileStore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CourtDataQueryHelper {

    public static class QueryResult {
        public final List<AppDatabase.SanField> fields;
        public final List<Club> clubs;
        public final List<Match> matches;
        public final String contextSummary;

        public QueryResult(List<AppDatabase.SanField> fields, List<Club> clubs, List<Match> matches, String contextSummary) {
            this.fields = fields != null ? fields : new ArrayList<>();
            this.clubs = clubs != null ? clubs : new ArrayList<>();
            this.matches = matches != null ? matches : new ArrayList<>();
            this.contextSummary = contextSummary != null ? contextSummary : "";
        }
    }

    public static QueryResult queryDatabaseForUserPrompt(Context context, String prompt) {
        return queryDatabaseForUserPrompt(context, prompt, null);
    }

    public static QueryResult queryDatabaseForUserPrompt(
            Context context,
            String prompt,
            Location currentLocation
    ) {
        if (context == null || prompt == null) {
            return new QueryResult(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "");
        }

        AppDatabase db = AppDatabase.getInstance(context);
        String lower = prompt.toLowerCase(Locale.ROOT).trim();

        String sportType = null;
        if (lower.contains("pickleball")) {
            sportType = "Pickleball";
        } else if (lower.contains("cầu lông") || lower.contains("badminton")) {
            sportType = "Badminton";
        } else if (lower.contains("tennis")) {
            sportType = "Tennis";
        } else if (lower.contains("bóng đá") || lower.contains("sân 5") || lower.contains("sân 7") || lower.contains("football")) {
            sportType = "Football";
        } else if (lower.contains("bóng chuyền") || lower.contains("volleyball")) {
            sportType = "Volleyball";
        }

        double maxPrice = Double.MAX_VALUE;
        if (lower.contains("dưới 200k") || lower.contains("dưới 200.000") || lower.contains("dưới 200000")) {
            maxPrice = 200000;
        } else if (lower.contains("dưới 300k") || lower.contains("dưới 300.000") || lower.contains("dưới 300000")) {
            maxPrice = 300000;
        } else if (lower.contains("dưới 400k") || lower.contains("dưới 400.000") || lower.contains("dưới 400000")) {
            maxPrice = 400000;
        } else if (lower.contains("dưới 500k") || lower.contains("dưới 500.000") || lower.contains("dưới 500000")) {
            maxPrice = 500000;
        }

        String userLocation = ProfileStore.getLocation(context);

        List<AppDatabase.SanField> allFields = db.fieldDao().getAll();
        List<AppDatabase.SanField> matchedFields = new ArrayList<>();

        for (AppDatabase.SanField f : allFields) {
            boolean matchSport = (sportType == null) || 
                    ("Football".equalsIgnoreCase(sportType) && (f.type != null && (f.type.contains("5") || f.type.contains("7") || f.type.toLowerCase(Locale.ROOT).contains("football")))) ||
                    (f.type != null && f.type.toLowerCase(Locale.ROOT).contains(sportType.toLowerCase(Locale.ROOT)));
            boolean matchPrice = (f.price <= maxPrice);

            if (matchSport && matchPrice) {
                matchedFields.add(f);
            }
        }

        boolean areaFallbackMatched = false;
        if (currentLocation != null) {
            matchedFields = VenueRepository.sortFieldsByDistance(matchedFields, currentLocation);
        } else {
            List<AppDatabase.SanField> areaMatches =
                    VenueRepository.filterFieldsByArea(matchedFields, userLocation);
            if (!areaMatches.isEmpty()) {
                matchedFields = areaMatches;
                areaFallbackMatched = true;
            }
            matchedFields.sort((f1, f2) -> Double.compare(f1.price, f2.price));
        }

        List<Club> matchedClubs = new ArrayList<>();
        for (Club club : Club.sampleClubs()) {
            if (sportType == null || club.getSport().equalsIgnoreCase(sportType) || 
                    (userLocation != null && !userLocation.trim().isEmpty() && club.getAddress().toLowerCase(Locale.ROOT).contains(userLocation.toLowerCase(Locale.ROOT)))) {
                matchedClubs.add(club);
            }
        }
        matchedClubs.sort((c1, c2) -> Integer.compare(c2.getMemberCount(), c1.getMemberCount()));

        List<Match> matchedMatches = new ArrayList<>();
        for (Match m : Match.getGlobalMatches()) {
            if (sportType == null || m.getSport().equalsIgnoreCase(sportType)) {
                matchedMatches.add(m);
            }
        }

        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        StringBuilder summary = new StringBuilder();
        summary.append("[DỮ LIỆU THỰC TỪ ROOM DATABASE COURTMATE - NGÀY: ").append(todayDate).append("]\n");

        if (userLocation != null && !userLocation.trim().isEmpty()) {
            summary.append("Khu vực ưu tiên của người dùng: ").append(userLocation).append("\n");
        }
        if (currentLocation != null) {
            summary.append("Đã dùng vị trí GPS hiện tại; danh sách sân được sắp xếp gần đến xa.\n");
        } else if (areaFallbackMatched) {
            summary.append("Không có GPS; đã giới hạn sân theo khu vực trong hồ sơ.\n");
        } else if (userLocation != null && !userLocation.trim().isEmpty()) {
            summary.append("Không có sân khớp khu vực hồ sơ; giữ các sân khớp môn thể thao/giá.\n");
        }

        if (sportType != null) {
            summary.append("Môn thể thao yêu cầu: ").append(sportType).append("\n");
        }

        if (!matchedFields.isEmpty()) {
            summary.append("Danh sách sân đặt lịch thực tế khả dụng từ Room DB (")
                    .append(currentLocation != null
                            ? "đã sắp xếp theo khoảng cách GPS gần đến xa"
                            : "đã sắp xếp giá tăng dần")
                    .append("):\n");
            for (AppDatabase.SanField f : matchedFields) {
                summary.append("- Tên sân: ").append(f.name)
                        .append(" | Loại: ").append(f.type)
                        .append(" | Giá: ").append((int) f.price).append("đ/h")
                        .append(" | Địa chỉ: ").append(f.address)
                        .append(" | Giờ mở cửa: ").append(f.openTime).append("-").append(f.closeTime);
                if (currentLocation != null) {
                    Double distanceKm = VenueRepository.distanceKm(currentLocation, f);
                    if (distanceKm != null) {
                        summary.append(" | Cách vị trí hiện tại: ")
                                .append(String.format(Locale.getDefault(), "%.1f km", distanceKm));
                    }
                }

                if (lower.contains("lịch") || lower.contains("trống") || lower.contains("giờ") || lower.contains("đặt") || lower.contains("còn")) {
                    List<AppDatabase.SlotUsage> usage = db.bookingDao().getSlotUsage(f.sanId, todayDate);
                    if (!usage.isEmpty()) {
                        summary.append(" | Trạng thái ngày ").append(todayDate).append(": Đã có ").append(usage.size()).append(" khung giờ được đặt.");
                    } else {
                        summary.append(" | Trạng thái ngày ").append(todayDate).append(": Toàn bộ khung giờ trống (AVAILABLE).");
                    }
                }
                summary.append("\n");
            }
        } else {
            summary.append("LƯU Ý: Hệ thống Room Database hiện tại có dữ liệu đặt sân thật cho môn Bóng đá (Sân 5, Sân 7). Đối với các môn như Cầu lông, Pickleball, Tennis và Bóng chuyền, hệ thống chưa có dữ liệu đặt sân trực tiếp trong bảng fields mà hiện đang hiển thị qua các Câu lạc bộ cộng đồng.\n");
        }

        if (!matchedClubs.isEmpty()) {
            summary.append("\n[CÂU LẠC BỘ & ĐỊA ĐIỂM CỘNG ĐỒNG THAM KHẢO]:\n");
            for (int i = 0; i < Math.min(matchedClubs.size(), 4); i++) {
                Club c = matchedClubs.get(i);
                summary.append("- CLB: ").append(c.getName()).append(" (Môn: ").append(c.getSport()).append(") tại ").append(c.getAddress()).append(" (").append(c.getMemberCount()).append(" thành viên)\n");
            }
        }

        return new QueryResult(matchedFields, matchedClubs, matchedMatches, summary.toString());
    }
}
