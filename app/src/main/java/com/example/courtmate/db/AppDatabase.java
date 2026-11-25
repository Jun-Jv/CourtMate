package com.example.courtmate.db;

import android.content.Context;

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
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                AppDatabase.User.class,
                AppDatabase.SanField.class,
                AppDatabase.TimeSlot.class,
                AppDatabase.Booking.class,
                AppDatabase.BookingParticipant.class
        },
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    @Entity(
            tableName = "users",
            indices = {
                    @Index(value = {"phone"}, unique = true),
                    @Index(value = {"firebaseUid"}, unique = true)
            }
    )
    public static class User {
        @PrimaryKey(autoGenerate = true)
        public int userId;
        public String firebaseUid;
        public String name;
        public String phone;
        public String password;

        public User() {}

        @Ignore
        public User(String name, String phone, String password) {
            this.name = name;
            this.phone = phone;
            this.password = password;
        }
    }

    @Entity(tableName = "fields")
    public static class SanField {
        @PrimaryKey(autoGenerate = true)
        public int sanId;
        public String name;
        public String type;
        public String address;
        public double latitude;
        public double longitude;
        public String openTime;
        public String closeTime;
        public String ownerName;
        public String contact;
        public double price;
        public int maxPlayers;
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
        public String startTime;
        public String endTime;
        public Double price;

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
        public int userId;
        public int sanId;
        public int slotId;
        public String bookingDate;
        public String startTime;
        public String endTime;
        public double totalPrice;
        public double pricePerPerson;
        public String status = "CONFIRMED";
        public String syncStatus = "PENDING_SYNC";
        public String chatRoomSyncStatus = "PENDING_SYNC";
        public String inviteCode;
        public long createdAt = System.currentTimeMillis();
        public Long cancelledAt;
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
        public String status = "JOINED";
        public long joinedAt = System.currentTimeMillis();
        public String paymentStatus = "UNPAID";
        public String paymentMethod;
        public Long paidAt;

        public BookingParticipant() {}

        @Ignore
        public BookingParticipant(int bookingId, int userId) {
            this.bookingId = bookingId;
            this.userId = userId;
        }
    }

    public static class SlotUsage {
        public int slotId;
        public int joined;
    }

    @Dao
    public interface UserDao {
        @Insert(onConflict = OnConflictStrategy.ABORT)
        long insert(User user);

        @Query("SELECT * FROM users WHERE phone = :phone AND password = :password LIMIT 1")
        User login(String phone, String password);

        @Query("SELECT * FROM users WHERE userId = :id")
        User getById(int id);

        @Query("SELECT * FROM users WHERE firebaseUid = :firebaseUid LIMIT 1")
        User getByFirebaseUid(String firebaseUid);
    }

    @Dao
    public interface FieldDao {
        @Insert(onConflict = OnConflictStrategy.IGNORE)
        List<Long> insertAll(List<SanField> fields);

        @Query("SELECT * FROM fields")
        List<SanField> getAll();

        @Query("SELECT * FROM fields")
        LiveData<List<SanField>> observeAll();

        @Query("SELECT * FROM fields WHERE sanId = :id")
        SanField getById(int id);

        @Query("SELECT COUNT(*) FROM fields")
        int getRowCount();
    }

    @Dao
    public interface TimeSlotDao {
        @Insert(onConflict = OnConflictStrategy.IGNORE)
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

        @Query("SELECT b.* FROM bookings b " +
                "JOIN booking_participants p ON p.bookingId = b.bookingId " +
                "WHERE p.userId = :userId AND p.status = 'JOINED' " +
                "ORDER BY b.bookingDate DESC, b.startTime DESC")
        LiveData<List<Booking>> observeMyBookings(int userId);

        @Query("SELECT b.slotId AS slotId, COUNT(p.id) AS joined " +
                "FROM bookings b " +
                "LEFT JOIN booking_participants p " +
                "       ON p.bookingId = b.bookingId AND p.status = 'JOINED' " +
                "WHERE b.sanId = :sanId AND b.bookingDate = :date AND b.status != 'CANCELLED' " +
                "GROUP BY b.bookingId, b.slotId")
        List<SlotUsage> getSlotUsage(int sanId, String date);

        @Query("SELECT * FROM bookings WHERE syncStatus = 'PENDING_SYNC' OR chatRoomSyncStatus = 'PENDING_SYNC'")
        List<Booking> getPendingSyncBookings();

        @Query("UPDATE bookings SET syncStatus = :syncStatus, chatRoomSyncStatus = :chatStatus WHERE bookingId = :bookingId")
        void updateSyncStatus(int bookingId, String syncStatus, String chatStatus);

        @Query("UPDATE bookings SET status = 'CANCELLED', cancelledAt = :time WHERE bookingId = :id")
        void cancel(int id, long time);
    }

    @Dao
    public interface ParticipantDao {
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

    public abstract UserDao userDao();
    public abstract FieldDao fieldDao();
    public abstract TimeSlotDao timeSlotDao();
    public abstract BookingDao bookingDao();
    public abstract ParticipantDao participantDao();

    private static volatile AppDatabase INSTANCE;

    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(4);

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE users ADD COLUMN firebaseUid TEXT");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_firebaseUid` ON `users` (`firebaseUid`)");
            db.execSQL("ALTER TABLE bookings ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING_SYNC'");
            db.execSQL("ALTER TABLE bookings ADD COLUMN chatRoomSyncStatus TEXT NOT NULL DEFAULT 'PENDING_SYNC'");
        }
    };

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "san_booking.db")
                            .addMigrations(MIGRATION_1_2)
                            .addCallback(seedCallback)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    private static final Callback seedCallback = new Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            databaseWriteExecutor.execute(() -> seed(INSTANCE));
        }
    };

    private static void seed(AppDatabase db) {
        if (db.fieldDao().getRowCount() > 0) {
            return;
        }

        List<SanField> fields = new ArrayList<>();
        fields.add(new SanField("Sân 5 Số 1", "Sân 5", "123 Đường A, Quận 1, TP.HCM",
                10.7769, 106.7009, "06:00", "23:00", "Anh Hùng", "0900000001",
                300000, 10, ""));
        fields.add(new SanField("Sân 7 Số 2", "Sân 7", "45 Đường B, Quận 3, TP.HCM",
                10.7840, 106.6860, "06:00", "23:00", "Chị Lan", "0900000002",
                500000, 14, ""));

        List<Long> ids = db.fieldDao().insertAll(fields);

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

    public static String slotStatus(int slotId, List<SlotUsage> usage, int maxPlayers) {
        for (SlotUsage u : usage) {
            if (u.slotId == slotId) {
                return u.joined >= maxPlayers ? "FULL" : "BOOKED";
            }
        }
        return "AVAILABLE";
    }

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
            b.status = "CONFIRMED";
            b.syncStatus = "PENDING_SYNC";
            b.chatRoomSyncStatus = "PENDING_SYNC";
            b.inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            int bookingId = (int) bookingDao().insert(b);
            participantDao().insert(new BookingParticipant(bookingId, userId));
            return bookingId;
        });
    }
}
