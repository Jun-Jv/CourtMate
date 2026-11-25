package com.example.courtmate.hi;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.PrimaryKey;
import androidx.room.Query;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TOÀN BỘ cơ sở dữ liệu Room trong 1 file: 5 bảng + 5 DAO + dữ liệu mẫu + hàm tạo đơn.
 * Dùng ở nơi khác: AppDatabase.User, AppDatabase.SanField, ...
 * (hoặc import AppDatabase.User; cho gọn)
 */
@Database(
        entities = {
                AppDatabase.User.class,
                AppDatabase.SanField.class,
                AppDatabase.TimeSlot.class,
                AppDatabase.Booking.class,
                AppDatabase.BookingParticipant.class
        },
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    // =====================================================================
    // 1. CÁC BẢNG (ENTITY)
    // =====================================================================

    @Entity(tableName = "users", indices = {@Index(value = {"phone"}, unique = true)})
    public static class User {
        @PrimaryKey(autoGenerate = true)
        public int userId;
        public String name;
        public String phone;
        public String password; // demo thì để vậy, thực tế nên băm (hash)

        public User() {}

        @Ignore
        public User(String name, String phone, String password) {
            this.name = name;
            this.phone = phone;
            this.password = password;
        }
    }

    // Đặt tên SanField (không dùng "Field") để khỏi nhầm với java.lang.reflect.Field
    @Entity(tableName = "fields")
    public static class SanField {
        @PrimaryKey(autoGenerate = true)
        public int sanId;
        public String name;
        public String type;        // "Sân 5", "Sân 7", "Cầu lông"...
        public String address;
        public double latitude;    // vĩ độ
        public double longitude;   // kinh độ
        public String openTime;    // "06:00"
        public String closeTime;   // "23:00"
        public String ownerName;
        public String contact;
        public double price;       // giá mặc định theo ca
        public int maxPlayers;     // số người tối đa
        public String imageUrl;

        public SanField() {}

        @Ignore
        public SanField(String name, String type, String address, double latitude, double longitude,
                        String openTime, String closeTime, String ownerName, String contact,
                        double price, int maxPlayers, String imageUrl) {
            this.name = name;
            this.type = type;
            this.address = address;
            this.latitude = latitude;
            this.longitude = longitude;
            this.openTime = openTime;
            this.closeTime = closeTime;
            this.ownerName = ownerName;
            this.contact = contact;
            this.price = price;
            this.maxPlayers = maxPlayers;
            this.imageUrl = imageUrl;
        }
    }

    @Entity(
            tableName = "time_slots",
            foreignKeys = {
                    @ForeignKey(entity = SanField.class, parentColumns = "sanId",
                            childColumns = "sanId", onDelete = ForeignKey.CASCADE)
            },
            indices = {@Index("sanId")}
    )
    public static class TimeSlot {
        @PrimaryKey(autoGenerate = true)
        public int slotId;
        public int sanId;
        public String startTime;   // "17:00"
        public String endTime;     // "18:30"
        public Double price;       // null thì dùng SanField.price

        public TimeSlot() {}

        @Ignore
        public TimeSlot(int sanId, String startTime, String endTime) {
            this.sanId = sanId;
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }

    @Entity(
            tableName = "bookings",
            foreignKeys = {
                    @ForeignKey(entity = User.class, parentColumns = "userId",
                            childColumns = "userId", onDelete = ForeignKey.CASCADE),
                    @ForeignKey(entity = SanField.class, parentColumns = "sanId",
                            childColumns = "sanId", onDelete = ForeignKey.CASCADE),
                    @ForeignKey(entity = TimeSlot.class, parentColumns = "slotId",
                            childColumns = "slotId", onDelete = ForeignKey.CASCADE)
            },
            indices = {
                    @Index("userId"),
                    @Index("sanId"),
                    @Index("slotId"),
                    @Index(value = {"inviteCode"}, unique = true)
            }
    )
    public static class Booking {
        @PrimaryKey(autoGenerate = true)
        public int bookingId;
        public int userId;              // người tạo đơn
        public int sanId;
        public int slotId;
        public String bookingDate;      // "yyyy-MM-dd"
        public String startTime;        // giờ thực chọn (bỏ nếu chỉ cho chọn nguyên khung giờ)
        public String endTime;
        public double totalPrice;
        public double pricePerPerson;
        public String status = "CONFIRMED";   // "CONFIRMED" | "CANCELLED"
        public String inviteCode;       // dùng cho link chia sẻ, phải unique
        public long createdAt = System.currentTimeMillis();
        public Long cancelledAt;        // null nếu chưa hủy
    }

    @Entity(
            tableName = "booking_participants",
            foreignKeys = {
                    @ForeignKey(entity = Booking.class, parentColumns = "bookingId",
                            childColumns = "bookingId", onDelete = ForeignKey.CASCADE),
                    @ForeignKey(entity = User.class, parentColumns = "userId",
                            childColumns = "userId", onDelete = ForeignKey.CASCADE)
            },
            indices = {
                    @Index(value = {"bookingId", "userId"}, unique = true),
                    @Index("userId")
            }
    )
    public static class BookingParticipant {
        @PrimaryKey(autoGenerate = true)
        public int id;
        public int bookingId;
        public int userId;
        public String status = "JOINED";          // "INVITED" | "JOINED" | "LEFT"
        public long joinedAt = System.currentTimeMillis();
        public String paymentStatus = "UNPAID";   // "UNPAID" | "PAID" | "REFUNDED"
        public String paymentMethod;              // "CASH" | "BANK" | "MOMO" (null khi chưa trả)
        public Long paidAt;                       // null khi chưa trả

        public BookingParticipant() {}

        @Ignore
        public BookingParticipant(int bookingId, int userId) {
            this.bookingId = bookingId;
            this.userId = userId;
        }
    }

    /** Không phải bảng - chỉ là kết quả đếm người theo từng khung giờ đã có đơn. */
    public static class SlotUsage {
        public int slotId;
        public int joined;
    }

    // =====================================================================
    // 2. CÁC DAO (CÂU TRUY VẤN)
    // =====================================================================

    @Dao
    public interface UserDao {
        @Insert(onConflict = OnConflictStrategy.ABORT)
        long insert(User user);

        @Query("SELECT * FROM users WHERE phone = :phone AND password = :password LIMIT 1")
        User login(String phone, String password);

        @Query("SELECT * FROM users WHERE userId = :id")
        User getById(int id);
    }

    @Dao
    public interface FieldDao {
        @Insert
        List<Long> insertAll(List<SanField> fields);

        @Query("SELECT * FROM fields")
        List<SanField> getAll();

        @Query("SELECT * FROM fields")
        LiveData<List<SanField>> observeAll();

        @Query("SELECT * FROM fields WHERE sanId = :id")
        SanField getById(int id);
    }

    @Dao
    public interface TimeSlotDao {
        @Insert
        void insertAll(List<TimeSlot> slots);

        @Query("SELECT * FROM time_slots WHERE sanId = :sanId ORDER BY startTime")
        List<TimeSlot> getBySan(int sanId);

        @Query("SELECT * FROM time_slots WHERE slotId = :id")
        TimeSlot getById(int id);
    }

    @Dao
    public interface BookingDao {
        @Insert
        long insert(Booking booking);

        @Query("SELECT * FROM bookings WHERE bookingId = :id")
        Booking getById(int id);

        @Query("SELECT * FROM bookings WHERE inviteCode = :code LIMIT 1")
        Booking getByInviteCode(String code);

        /** Các đơn mà user là người tạo HOẶC người tham gia (người tạo cũng nằm trong participants). */
        @Query("SELECT b.* FROM bookings b " +
                "JOIN booking_participants p ON p.bookingId = b.bookingId " +
                "WHERE p.userId = :userId AND p.status = 'JOINED' " +
                "ORDER BY b.bookingDate DESC, b.startTime DESC")
        LiveData<List<Booking>> observeMyBookings(int userId);

        /** Các khung giờ đã có đơn (chưa hủy) của một sân trong một ngày, kèm số người đã tham gia. */
        @Query("SELECT b.slotId AS slotId, COUNT(p.id) AS joined " +
                "FROM bookings b " +
                "LEFT JOIN booking_participants p " +
                "       ON p.bookingId = b.bookingId AND p.status = 'JOINED' " +
                "WHERE b.sanId = :sanId AND b.bookingDate = :date AND b.status != 'CANCELLED' " +
                "GROUP BY b.bookingId, b.slotId")
        List<SlotUsage> getSlotUsage(int sanId, String date);

        @Query("UPDATE bookings SET status = 'CANCELLED', cancelledAt = :time WHERE bookingId = :id")
        void cancel(int id, long time);
    }

    @Dao
    public interface ParticipantDao {
        // Thêm trùng (bookingId, userId) thì bị bỏ qua, không báo lỗi
        @Insert(onConflict = OnConflictStrategy.IGNORE)
        long insert(BookingParticipant p);

        @Query("SELECT * FROM booking_participants WHERE bookingId = :bookingId")
        LiveData<List<BookingParticipant>> observeByBooking(int bookingId);

        @Query("SELECT COUNT(*) FROM booking_participants WHERE bookingId = :bookingId AND status = 'JOINED'")
        int countJoined(int bookingId);

        @Query("SELECT COUNT(*) FROM booking_participants WHERE bookingId = :bookingId AND paymentStatus = 'PAID'")
        LiveData<Integer> observePaidCount(int bookingId);

        @Query("UPDATE booking_participants " +
                "SET paymentStatus = 'PAID', paymentMethod = :method, paidAt = :time " +
                "WHERE bookingId = :bookingId AND userId = :userId")
        void pay(int bookingId, int userId, String method, long time);

        @Query("UPDATE booking_participants SET paymentStatus = 'REFUNDED' " +
                "WHERE bookingId = :bookingId AND paymentStatus = 'PAID'")
        void refundAll(int bookingId);
    }

    // =====================================================================
    // 3. DATABASE (khai báo DAO, singleton, dữ liệu mẫu)
    // =====================================================================

    public abstract UserDao userDao();
    public abstract FieldDao fieldDao();
    public abstract TimeSlotDao timeSlotDao();
    public abstract BookingDao bookingDao();
    public abstract ParticipantDao participantDao();

    private static volatile AppDatabase INSTANCE;

    // Room KHÔNG cho truy vấn trên main thread, nên chạy mọi thao tác DB qua executor này
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(4);

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "san_booking.db")
                            .addCallback(seedCallback)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    // Chạy 1 lần duy nhất, lúc database được tạo lần đầu
    private static final RoomDatabase.Callback seedCallback = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            databaseWriteExecutor.execute(() -> seed(INSTANCE));
        }
    };

    /** Dữ liệu mẫu. TỌA ĐỘ CHỈ LÀ VÍ DỤ - thay bằng tọa độ thật của từng sân (copy từ Google Maps). */
    private static void seed(AppDatabase db) {
        List<SanField> fields = new ArrayList<>();
        fields.add(new SanField("Sân 5 Số 1", "Sân 5", "123 Đường A, Quận 1, TP.HCM",
                10.7769, 106.7009, "06:00", "23:00", "Anh Hùng", "0900000001",
                300000, 10, ""));
        fields.add(new SanField("Sân 7 Số 2", "Sân 7", "45 Đường B, Quận 3, TP.HCM",
                10.7840, 106.6860, "06:00", "23:00", "Chị Lan", "0900000002",
                500000, 14, ""));
        // ... thêm tới 20-30 sân

        List<Long> ids = db.fieldDao().insertAll(fields);

        // Mỗi sân có chung các khung giờ mẫu
        String[][] times = {
                {"17:00", "18:30"}, {"18:30", "20:00"},
                {"20:00", "21:30"}, {"21:30", "23:00"}
        };
        List<TimeSlot> slots = new ArrayList<>();
        for (Long id : ids) {
            for (String[] t : times) {
                slots.add(new TimeSlot(id.intValue(), t[0], t[1]));
            }
        }
        db.timeSlotDao().insertAll(slots);
    }

    // =====================================================================
    // 4. HÀM TIỆN ÍCH (trạng thái lịch + tạo đơn)
    // =====================================================================

    /** Trạng thái hiển thị của một khung giờ: "AVAILABLE" (trống) | "BOOKED" (đã đặt) | "FULL" (đủ người). */
    public static String slotStatus(int slotId, List<SlotUsage> usage, int maxPlayers) {
        for (SlotUsage u : usage) {
            if (u.slotId == slotId) {
                return u.joined >= maxPlayers ? "FULL" : "BOOKED";
            }
        }
        return "AVAILABLE";
    }

    /**
     * Tạo đơn đặt sân, trả về bookingId. PHẢI gọi trên background thread
     * (ví dụ AppDatabase.databaseWriteExecutor). Chạy trong 1 transaction.
     * Ném IllegalStateException nếu khung giờ đã có người đặt.
     * Cách gọi: db.createBooking(userId, field, slot, "2026-11-25");
     */
    public int createBooking(int userId, SanField field, TimeSlot slot, String date) {
        return runInTransaction(() -> {
            List<SlotUsage> usage = bookingDao().getSlotUsage(field.sanId, date);
            for (SlotUsage u : usage) {
                if (u.slotId == slot.slotId) {
                    throw new IllegalStateException("Khung giờ đã có người đặt");
                }
            }

            double total = (slot.price != null) ? slot.price : field.price;
            double perPerson = Math.ceil(total / field.maxPlayers / 1000.0) * 1000;

            Booking b = new Booking();
            b.userId = userId;
            b.sanId = field.sanId;
            b.slotId = slot.slotId;
            b.bookingDate = date;
            b.startTime = slot.startTime;
            b.endTime = slot.endTime;
            b.totalPrice = total;
            b.pricePerPerson = perPerson;
            b.inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            int bookingId = (int) bookingDao().insert(b);
            // Người tạo đơn cũng là người tham gia đầu tiên
            participantDao().insert(new BookingParticipant(bookingId, userId));
            return bookingId;
        });
    }
}