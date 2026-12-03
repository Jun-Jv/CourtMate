package com.example.courtmate.ai;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.Club;
import com.example.courtmate.model.Match;
import com.example.courtmate.utils.CourtBookingStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LocalKnowledgeEngine {

    public static class LocalAnswer {
        public final String text;
        public final List<String> quickPrompts;

        public LocalAnswer(String text, List<String> quickPrompts) {
            this.text = text;
            this.quickPrompts = quickPrompts != null ? quickPrompts : new ArrayList<>();
        }
    }

    // Chỉ dùng khi ngoại tuyến (offline fallback) hoặc khi AI API gặp lỗi
    public static LocalAnswer queryOfflineKnowledge(String prompt) {
        if (prompt == null) {
            return getDefaultFallbackAnswer();
        }

        String lower = prompt.toLowerCase(Locale.ROOT).trim();

        if (lower.contains("pickleball") && (lower.contains("luật") || lower.contains("chơi") || lower.contains("cách"))) {
            String answer = "🎾 **[Chế độ Offline] Luật chơi Pickleball cơ bản:**\n\n" +
                    "1. **Sân & Vợt**: Chơi trên sân tương tự cầu lông, dùng vợt phẳng và bóng nhựa có lỗ.\n" +
                    "2. **Khu vực Kichen (Non-Volley Zone)**: Vùng 2.1m tính từ lưới. Không được đứng trong vùng này volley bóng.\n" +
                    "3. **Quy tắc 2 lần nẩy**: Giao bóng xong, bên nhận và bên giao đều phải chờ bóng nẩy 1 lần.\n" +
                    "4. **Tính điểm**: Chỉ bên giao bóng mới được tính điểm. Đội đạt 11 điểm trước thắng set.";
            return new LocalAnswer(answer, getDefaultPrompts());
        }

        if (lower.contains("cầu lông") && (lower.contains("luật") || lower.contains("chơi") || lower.contains("cách"))) {
            String answer = "🏸 **[Chế độ Offline] Luật chơi Cầu lông cơ bản:**\n- Thi đấu 3 set thắng 2, mỗi set 21 điểm. Giao cầu dưới thắt lưng.";
            return new LocalAnswer(answer, getDefaultPrompts());
        }

        if (lower.contains("đặt sân") || lower.contains("hướng dẫn")) {
            String answer = "📱 **[Chế độ Offline] Hướng dẫn đặt sân CourtMate:**\n- Vào tab Play -> Chọn sân -> Chọn khung giờ -> Xác nhận thanh toán tại sân.";
            return new LocalAnswer(answer, getDefaultPrompts());
        }

        return getDefaultFallbackAnswer();
    }

    public static String formatCourtSearchResult(List<AppDatabase.SanField> fields, String filterContext) {
        if (fields == null || fields.isEmpty()) {
            return "🏢 **Thông tin CourtMate:** Hiện tại trên hệ thống chưa tìm thấy sân thể thao phù hợp với tiêu chí " +
                    (filterContext != null ? filterContext : "") + ".";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("🏢 **Danh sách sân thể thao phù hợp trên CourtMate:**\n\n");
        for (int i = 0; i < Math.min(fields.size(), 5); i++) {
            AppDatabase.SanField field = fields.get(i);
            sb.append(i + 1).append(". **").append(field.name).append("** (").append(field.type != null ? field.type : "Thể thao").append(")\n")
                    .append("   📍 Địa chỉ: ").append(field.address != null ? field.address : "TP.HCM").append("\n")
                    .append("   💵 Giá thuê: ").append(CourtBookingStore.formatVnd((int) field.price)).append("/giờ\n")
                    .append("   ⏰ Giờ mở cửa: ").append(field.openTime != null ? field.openTime : "06:00").append(" - ").append(field.closeTime != null ? field.closeTime : "23:00").append("\n\n");
        }
        sb.append("💡 *Bạn có thể chọn sân và tiến hành đặt khung giờ trực tiếp trên ứng dụng CourtMate.*");
        return sb.toString();
    }

    public static LocalAnswer getDefaultFallbackAnswer() {
        String text = "🤖 **Trợ lý AI CourtMate (Chế độ Offline):**\n\nKết nối mạng đang không khả dụng hoặc chưa cấu hình API Key. Tôi có thể giúp bạn:\n" +
                "• Tra cứu sân thể thao từ bộ nhớ cục bộ.\n" +
                "• Xem hướng dẫn cơ bản về luật chơi Pickleball, Cầu lông.\n" +
                "• Hướng dẫn quy trình đặt lịch trên ứng dụng.";
        return new LocalAnswer(text, getDefaultPrompts());
    }

    private static List<String> getDefaultPrompts() {
        List<String> list = new ArrayList<>();
        list.add("Tìm sân Pickleball");
        list.add("Tìm sân cầu lông");
        list.add("Luật chơi Pickleball");
        list.add("Hướng dẫn đặt sân");
        return list;
    }
}
