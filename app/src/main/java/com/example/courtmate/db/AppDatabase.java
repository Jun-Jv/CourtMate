package com.example.courtmate.db;

import android.content.Context;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.ColumnInfo;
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
                AppDatabase.BookingParticipant.class,
                AppDatabase.JoinedMatch.class,
                AppDatabase.BookingSlot.class,
                AppDatabase.MigrationMarker.class,
                AppDatabase.AiConversation.class,
                AppDatabase.AiChatMessage.class
        },
        version = 10,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    @Entity(
            tableName = "users",
            indices = {
                    @Index(value = {"phone"}, unique = true),
                    @Index(value = {"firebaseUid"}, unique = true),
                    @Index(value = {"guestKey"}, unique = true)
            }
    )
    public static class User {
        @PrimaryKey(autoGenerate = true)
        public int userId;
        public String firebaseUid;
        public String guestKey;
        public String name;
        public String phone;
        public String password;

        public User() {
        }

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
        public long price;
        public int maxPlayers;
        public String imageUrl;

        public SanField() {
        }

        @Ignore
        public SanField(String name, String type, String address, double latitude, double longitude,
                        String openTime, String closeTime, String ownerName, String contact,
                        long price, int maxPlayers, String imageUrl) {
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
        public Long price;

        public TimeSlot() {
        }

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
                    @ForeignKey(
                            entity = User.class,
                            parentColumns = "userId",
                            childColumns = "userId",
                            onDelete = ForeignKey.CASCADE
                    ),
                    @ForeignKey(
                            entity = SanField.class,
                            parentColumns = "sanId",
                            childColumns = "sanId",
                            onDelete = ForeignKey.SET_NULL
                    )
            },
            indices = {
                    @Index("userId"),
                    @Index("sanId"),
                    @Index(value = {"inviteCode"}, unique = true),
                    @Index(value = {"legacyBookingId", "userId"}, unique = true)
            }
    )
    public static class Booking {
        @PrimaryKey(autoGenerate = true)
        public int bookingId;
        public String legacyBookingId;
        public int userId;
        public Integer sanId;
        public String bookingDate;
        public String startTime;
        public String endTime;
        public String venueName;
        public String venueAddress;
        public String courtName;
        public String contactName;
        public String contactPhone;
        public String receptionPhone;
        @ColumnInfo(defaultValue = "1")
        public int hours = 1;
        public long totalPrice;
        public long pricePerPerson;
        public Long unitPriceVnd;
        public String status = "CONFIRMED";
        @NonNull
        @ColumnInfo(defaultValue = "PENDING_SYNC")
        public String syncStatus = "PENDING_SYNC";
        @NonNull
        @ColumnInfo(defaultValue = "PENDING_SYNC")
        public String chatRoomSyncStatus = "PENDING_SYNC";
        public String inviteCode;
        public long createdAt = System.currentTimeMillis();
        public Long cancelledAt;
        public Double latitude;
        public Double longitude;
    }

    @Entity(
            tableName = "booking_slots",
            primaryKeys = {"bookingId", "slotId"},
            foreignKeys = {
                    @ForeignKey(
                            entity = Booking.class,
                            parentColumns = "bookingId",
                            childColumns = "bookingId",
                            onDelete = ForeignKey.CASCADE
                    ),
                    @ForeignKey(
                            entity = TimeSlot.class,
                            parentColumns = "slotId",
                            childColumns = "slotId",
                            onDelete = ForeignKey.CASCADE
                    )
            },
            indices = {
                    @Index("bookingId"),
                    @Index("slotId")
            }
    )
    public static class BookingSlot {
        public int bookingId;
        public int slotId;
        @ColumnInfo(defaultValue = "0")
        public int slotOrder = 0;

        public BookingSlot() {
        }

        @Ignore
        public BookingSlot(int bookingId, int slotId, int slotOrder) {
            this.bookingId = bookingId;
            this.slotId = slotId;
            this.slotOrder = slotOrder;
        }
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

        public BookingParticipant() {
        }

        @Ignore
        public BookingParticipant(int bookingId, int userId) {
            this.bookingId = bookingId;
            this.userId = userId;
        }
    }

    @Entity(
            tableName = "joined_matches",
            foreignKeys = {
                    @ForeignKey(
                            entity = User.class,
                            parentColumns = "userId",
                            childColumns = "userId",
                            onDelete = ForeignKey.CASCADE
                    )
            },
            indices = {
                    @Index(value = {"userId"}),
                    @Index(value = {"matchId", "userId"}, unique = true),
                    @Index(value = {"legacyId", "userId"}, unique = true)
            }
    )
    public static class JoinedMatch {
        @PrimaryKey(autoGenerate = true)
        public int id;
        public int userId;
        public String matchId;
        public String title;
        public String time;
        public String location;
        public double latitude;
        public double longitude;
        public String status = "JOINED";
        public long joinedAt = System.currentTimeMillis();
        public String legacyId;

        @ColumnInfo(defaultValue = "0")
        public long startMillis;
    }

    @Entity(tableName = "migration_markers")
    public static class MigrationMarker {
        @PrimaryKey
        @NonNull
        public String markerKey;
        public long migratedAt;

        public MigrationMarker() {
            this.markerKey = "";
        }

        @Ignore
        public MigrationMarker(@NonNull String markerKey, long migratedAt) {
            this.markerKey = markerKey;
            this.migratedAt = migratedAt;
        }
    }

    @Entity(tableName = "ai_conversations")
    public static class AiConversation {
        @PrimaryKey(autoGenerate = true)
        public int conversationId;
        public String title;
        public long createdAt = System.currentTimeMillis();
        public long updatedAt = System.currentTimeMillis();
        public String lastMessage;

        public AiConversation() {
        }

        @Ignore
        public AiConversation(String title, String lastMessage) {
            this.title = title;
            this.lastMessage = lastMessage;
            this.createdAt = System.currentTimeMillis();
            this.updatedAt = System.currentTimeMillis();
        }
    }

    @Entity(
            tableName = "ai_chat_messages",
            foreignKeys = {
                    @ForeignKey(
                            entity = AiConversation.class,
                            parentColumns = "conversationId",
                            childColumns = "conversationId",
                            onDelete = ForeignKey.CASCADE
                    )
            },
            indices = {
                    @Index("conversationId")
            }
    )
    public static class AiChatMessage {
        @PrimaryKey(autoGenerate = true)
        public int messageId;
        public int conversationId;
        public String senderType;
        public String text;
        public long timestamp = System.currentTimeMillis();
        public String quickPromptsJson;

        public AiChatMessage() {
        }

        @Ignore
        public AiChatMessage(int conversationId, String senderType, String text, String quickPromptsJson) {
            this.conversationId = conversationId;
            this.senderType = senderType;
            this.text = text;
            this.quickPromptsJson = quickPromptsJson;
            this.timestamp = System.currentTimeMillis();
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

        @Query("SELECT * FROM users WHERE guestKey = :guestKey LIMIT 1")
        User getByGuestKey(String guestKey);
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

        @Query("SELECT * FROM bookings WHERE bookingId = :id AND userId = :userId LIMIT 1")
        Booking getByIdAndUserId(int id, int userId);

        @Query("SELECT * FROM bookings WHERE legacyBookingId = :legacyId AND userId = :userId LIMIT 1")
        Booking getByLegacyId(String legacyId, int userId);

        @Query("SELECT * FROM bookings WHERE inviteCode = :code LIMIT 1")
        Booking getByInviteCode(String code);

        @Query("SELECT * FROM bookings WHERE inviteCode = :code AND userId = :userId LIMIT 1")
        Booking getByInviteCodeAndUserId(String code, int userId);

        @Query("SELECT b.* FROM bookings b " +
                "JOIN booking_participants p ON p.bookingId = b.bookingId " +
                "WHERE p.userId = :userId AND p.status = 'JOINED' " +
                "ORDER BY b.bookingDate DESC, b.createdAt DESC")
        LiveData<List<Booking>> observeMyBookings(int userId);

        @Query("SELECT bs.slotId AS slotId, COUNT(p.id) AS joined " +
                "FROM booking_slots bs " +
                "JOIN bookings b ON b.bookingId = bs.bookingId " +
                "LEFT JOIN booking_participants p ON p.bookingId = b.bookingId AND p.status = 'JOINED' " +
                "WHERE b.sanId = :sanId AND b.bookingDate = :date AND b.status != 'CANCELLED' " +
                "GROUP BY bs.slotId")
        List<SlotUsage> getSlotUsage(int sanId, String date);

        @Query("SELECT * FROM bookings WHERE syncStatus = 'PENDING_SYNC' OR chatRoomSyncStatus = 'PENDING_SYNC'")
        List<Booking> getPendingSyncBookings();

        @Query("UPDATE bookings SET syncStatus = :syncStatus, chatRoomSyncStatus = :chatStatus WHERE bookingId = :bookingId")
        void updateSyncStatus(int bookingId, String syncStatus, String chatStatus);

        @Query("UPDATE bookings SET status = 'CANCELLED', cancelledAt = :time WHERE bookingId = :id")
        void cancel(int id, long time);

        @Query("UPDATE bookings SET status = 'CANCELLED', cancelledAt = :time WHERE bookingId = :id AND userId = :userId")
        int cancelForUser(int id, int userId, long time);
    }

    @Dao
    public interface BookingSlotDao {
        @Insert(onConflict = OnConflictStrategy.IGNORE)
        long insert(BookingSlot bookingSlot);

        @Insert(onConflict = OnConflictStrategy.IGNORE)
        void insertAll(List<BookingSlot> bookingSlots);

        @Query("SELECT slotId FROM booking_slots WHERE bookingId = :bookingId ORDER BY slotOrder ASC")
        List<Integer> getSlotIdsForBooking(int bookingId);

        @Query("DELETE FROM booking_slots WHERE bookingId = :bookingId")
        void deleteForBooking(int bookingId);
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

    @Dao
    public interface JoinedMatchDao {
        @Insert(onConflict = OnConflictStrategy.IGNORE)
        long insert(JoinedMatch match);

        @Query("SELECT * FROM joined_matches WHERE userId = :userId AND status = 'JOINED' ORDER BY joinedAt DESC")
        LiveData<List<JoinedMatch>> observeJoinedMatches(int userId);

        @Query("SELECT * FROM joined_matches WHERE userId = :userId ORDER BY joinedAt DESC")
        LiveData<List<JoinedMatch>> observeAllMatches(int userId);

        @Query("SELECT * FROM joined_matches WHERE userId = :userId AND status = 'JOINED' ORDER BY joinedAt DESC")
        List<JoinedMatch> getJoinedMatchesSync(int userId);

        @Query("SELECT COUNT(*) FROM joined_matches WHERE userId = :userId AND status = 'JOINED'")
        int countJoinedMatches(int userId);

        @Query("SELECT * FROM joined_matches WHERE userId = :userId AND matchId = :matchId LIMIT 1")
        JoinedMatch getByMatchId(int userId, String matchId);

        @Query("SELECT * FROM joined_matches WHERE legacyId = :legacyId AND userId = :userId LIMIT 1")
        JoinedMatch getByLegacyId(String legacyId, int userId);

        @Query("UPDATE joined_matches SET status = 'LEFT' WHERE userId = :userId AND matchId = :matchId")
        int leaveMatch(int userId, String matchId);

        @Query("UPDATE joined_matches SET status = 'JOINED', joinedAt = :time WHERE userId = :userId AND matchId = :matchId")
        int updateJoinedStatus(int userId, String matchId, long time);

        @Query("UPDATE joined_matches SET time = :time, startMillis = :startMillis WHERE userId = :userId AND matchId = :matchId")
        int refreshMatchInfo(int userId, String matchId, String time, long startMillis);
    }

    @Dao
    public interface MigrationMarkerDao {
        @Insert(onConflict = OnConflictStrategy.IGNORE)
        long insert(MigrationMarker marker);

        @Query("SELECT * FROM migration_markers WHERE markerKey = :key LIMIT 1")
        MigrationMarker getByKey(String key);
    }

    @Dao
    public interface AiConversationDao {
        @Insert
        long insert(AiConversation conversation);

        @Query("SELECT * FROM ai_conversations ORDER BY updatedAt DESC")
        LiveData<List<AiConversation>> observeAll();

        @Query("SELECT * FROM ai_conversations ORDER BY updatedAt DESC LIMIT 1")
        AiConversation getLatestConversationSync();

        @Query("SELECT * FROM ai_conversations WHERE conversationId = :id LIMIT 1")
        AiConversation getById(int id);

        @Query("UPDATE ai_conversations SET lastMessage = :lastMessage, updatedAt = :updatedAt WHERE conversationId = :id")
        void updateLastMessage(int id, String lastMessage, long updatedAt);

        @Query("DELETE FROM ai_conversations WHERE conversationId = :id")
        void deleteById(int id);

        @Query("DELETE FROM ai_conversations")
        void deleteAll();
    }

    @Dao
    public interface AiChatMessageDao {
        @Insert
        long insert(AiChatMessage message);

        @Query("SELECT * FROM ai_chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
        LiveData<List<AiChatMessage>> observeMessages(int conversationId);

        @Query("SELECT * FROM ai_chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
        List<AiChatMessage> getMessagesSync(int conversationId);

        @Query("DELETE FROM ai_chat_messages WHERE conversationId = :conversationId")
        void deleteByConversation(int conversationId);

        @Query("DELETE FROM ai_chat_messages")
        void deleteAll();
    }

    public abstract UserDao userDao();

    public abstract FieldDao fieldDao();

    public abstract TimeSlotDao timeSlotDao();

    public abstract BookingDao bookingDao();

    public abstract BookingSlotDao bookingSlotDao();

    public abstract ParticipantDao participantDao();

    public abstract JoinedMatchDao joinedMatchDao();

    public abstract MigrationMarkerDao migrationMarkerDao();

    public abstract AiConversationDao aiConversationDao();

    public abstract AiChatMessageDao aiChatMessageDao();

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

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `joined_matches` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`userId` INTEGER NOT NULL, " +
                    "`matchId` TEXT, " +
                    "`title` TEXT, " +
                    "`time` TEXT, " +
                    "`location` TEXT, " +
                    "`latitude` REAL NOT NULL, " +
                    "`longitude` REAL NOT NULL, " +
                    "`status` TEXT, " +
                    "`joinedAt` INTEGER NOT NULL, " +
                    "`legacyId` TEXT, " +
                    "FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_joined_matches_userId` ON `joined_matches` (`userId`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_joined_matches_matchId_userId` ON `joined_matches` (`matchId`, `userId`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_joined_matches_legacyId` ON `joined_matches` (`legacyId`)");
        }
    };

    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `users` ADD COLUMN `guestKey` TEXT");
            db.execSQL("UPDATE `users` SET `guestKey` = CASE " +
                    "WHEN EXISTS (SELECT 1 FROM `users` u2 WHERE u2.`guestKey` = 'guest_user') THEN 'legacy_guest_user_' || `userId` " +
                    "ELSE 'guest_user' END, `firebaseUid` = NULL WHERE `firebaseUid` = 'guest_user'");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_guestKey` ON `users` (`guestKey`)");
            db.execSQL("DROP INDEX IF EXISTS `index_joined_matches_legacyId`");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_joined_matches_legacyId_userId` ON `joined_matches` (`legacyId`, `userId`)");
        }
    };

    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE `temp_booking_slots` (" +
                    "`bookingId` INTEGER NOT NULL, " +
                    "`slotId` INTEGER NOT NULL, " +
                    "`slotOrder` INTEGER NOT NULL DEFAULT 0)");

            db.execSQL("INSERT INTO `temp_booking_slots` (`bookingId`, `slotId`, `slotOrder`) " +
                    "SELECT `bookingId`, `slotId`, 0 FROM `bookings` WHERE `slotId` IS NOT NULL");

            db.execSQL("CREATE TABLE `temp_booking_participants` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`bookingId` INTEGER NOT NULL, " +
                    "`userId` INTEGER NOT NULL, " +
                    "`status` TEXT, " +
                    "`joinedAt` INTEGER NOT NULL, " +
                    "`paymentStatus` TEXT, " +
                    "`paymentMethod` TEXT, " +
                    "`paidAt` INTEGER)");

            db.execSQL("INSERT INTO `temp_booking_participants` (`id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt`) " +
                    "SELECT `id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt` " +
                    "FROM `booking_participants`");

            db.execSQL("DROP TABLE `booking_participants`");

            db.execSQL("CREATE TABLE `new_bookings` (" +
                    "`bookingId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`legacyBookingId` TEXT, " +
                    "`userId` INTEGER NOT NULL, " +
                    "`sanId` INTEGER, " +
                    "`bookingDate` TEXT, " +
                    "`startTime` TEXT, " +
                    "`endTime` TEXT, " +
                    "`venueName` TEXT, " +
                    "`venueAddress` TEXT, " +
                    "`courtName` TEXT, " +
                    "`contactName` TEXT, " +
                    "`contactPhone` TEXT, " +
                    "`receptionPhone` TEXT, " +
                    "`hours` INTEGER NOT NULL DEFAULT 1, " +
                    "`totalPrice` REAL NOT NULL, " +
                    "`pricePerPerson` REAL NOT NULL, " +
                    "`status` TEXT, " +
                    "`syncStatus` TEXT NOT NULL DEFAULT 'PENDING_SYNC', " +
                    "`chatRoomSyncStatus` TEXT NOT NULL DEFAULT 'PENDING_SYNC', " +
                    "`inviteCode` TEXT, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`cancelledAt` INTEGER, " +
                    "FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`sanId`) REFERENCES `fields`(`sanId`) ON UPDATE NO ACTION ON DELETE SET NULL)");

            db.execSQL("INSERT INTO `new_bookings` (" +
                    "`bookingId`, `userId`, `sanId`, `bookingDate`, `startTime`, `endTime`, " +
                    "`totalPrice`, `pricePerPerson`, `status`, `syncStatus`, `chatRoomSyncStatus`, " +
                    "`inviteCode`, `createdAt`, `cancelledAt`) " +
                    "SELECT `bookingId`, `userId`, `sanId`, `bookingDate`, `startTime`, `endTime`, " +
                    "`totalPrice`, `pricePerPerson`, `status`, `syncStatus`, `chatRoomSyncStatus`, " +
                    "`inviteCode`, `createdAt`, `cancelledAt` FROM `bookings`");

            db.execSQL("DROP TABLE `bookings`");

            db.execSQL("ALTER TABLE `new_bookings` RENAME TO `bookings`");

            db.execSQL("CREATE TABLE `booking_slots` (" +
                    "`bookingId` INTEGER NOT NULL, " +
                    "`slotId` INTEGER NOT NULL, " +
                    "`slotOrder` INTEGER NOT NULL DEFAULT 0, " +
                    "PRIMARY KEY(`bookingId`, `slotId`), " +
                    "FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`bookingId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`slotId`) REFERENCES `time_slots`(`slotId`) ON UPDATE NO ACTION ON DELETE CASCADE)");

            db.execSQL("INSERT INTO `booking_slots` (`bookingId`, `slotId`, `slotOrder`) " +
                    "SELECT `bookingId`, `slotId`, `slotOrder` FROM `temp_booking_slots`");

            db.execSQL("DROP TABLE `temp_booking_slots`");

            db.execSQL("CREATE TABLE `booking_participants` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`bookingId` INTEGER NOT NULL, " +
                    "`userId` INTEGER NOT NULL, " +
                    "`status` TEXT, " +
                    "`joinedAt` INTEGER NOT NULL, " +
                    "`paymentStatus` TEXT, " +
                    "`paymentMethod` TEXT, " +
                    "`paidAt` INTEGER, " +
                    "FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`bookingId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE)");

            db.execSQL("INSERT INTO `booking_participants` (`id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt`) " +
                    "SELECT `id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt` FROM `temp_booking_participants`");

            db.execSQL("DROP TABLE `temp_booking_participants`");

            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookings_userId` ON `bookings` (`userId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookings_sanId` ON `bookings` (`sanId`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bookings_inviteCode` ON `bookings` (`inviteCode`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bookings_legacyBookingId_userId` ON `bookings` (`legacyBookingId`, `userId`)");

            db.execSQL("CREATE INDEX IF NOT EXISTS `index_booking_slots_bookingId` ON `booking_slots` (`bookingId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_booking_slots_slotId` ON `booking_slots` (`slotId`)");

            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_booking_participants_bookingId_userId` ON `booking_participants` (`bookingId`, `userId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_booking_participants_userId` ON `booking_participants` (`userId`)");
        }
    };

    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `bookings` ADD COLUMN `latitude` REAL");
            db.execSQL("ALTER TABLE `bookings` ADD COLUMN `longitude` REAL");
        }
    };

    public static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `bookings` ADD COLUMN `unitPriceVnd` REAL");
            db.execSQL("CREATE TABLE IF NOT EXISTS `migration_markers` (`markerKey` TEXT NOT NULL, `migratedAt` INTEGER NOT NULL, PRIMARY KEY(`markerKey`))");
        }
    };

    /**
     * Đổi các cột giá từ REAL sang INTEGER (phiên bản dùng kiểu long).
     */
    private static void convertPricesToInteger(SupportSQLiteDatabase db) {
        db.execSQL("CREATE TEMP TABLE `v8_booking_slots` AS " +
                "SELECT `bookingId`, `slotId`, `slotOrder` FROM `booking_slots`");
        db.execSQL("CREATE TEMP TABLE `v8_booking_participants` AS " +
                "SELECT `id`, `bookingId`, `userId`, `status`, `joinedAt`, " +
                "`paymentStatus`, `paymentMethod`, `paidAt` FROM `booking_participants`");
        db.execSQL("CREATE TEMP TABLE `v8_bookings` AS SELECT * FROM `bookings`");
        db.execSQL("CREATE TEMP TABLE `v8_time_slots` AS SELECT * FROM `time_slots`");
        db.execSQL("CREATE TEMP TABLE `v8_fields` AS SELECT * FROM `fields`");

        db.execSQL("DROP TABLE `booking_slots`");
        db.execSQL("DROP TABLE `booking_participants`");
        db.execSQL("DROP TABLE `bookings`");
        db.execSQL("DROP TABLE `time_slots`");
        db.execSQL("DROP TABLE `fields`");

        db.execSQL("CREATE TABLE `fields` (" +
                "`sanId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT, `type` TEXT, `address` TEXT, " +
                "`latitude` REAL NOT NULL, `longitude` REAL NOT NULL, " +
                "`openTime` TEXT, `closeTime` TEXT, `ownerName` TEXT, `contact` TEXT, " +
                "`price` INTEGER NOT NULL, `maxPlayers` INTEGER NOT NULL, `imageUrl` TEXT)");
        db.execSQL("INSERT INTO `fields` " +
                "SELECT `sanId`, `name`, `type`, `address`, `latitude`, `longitude`, " +
                "`openTime`, `closeTime`, `ownerName`, `contact`, CAST(ROUND(`price`) AS INTEGER), " +
                "`maxPlayers`, `imageUrl` FROM `v8_fields`");

        db.execSQL("CREATE TABLE `time_slots` (" +
                "`slotId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`sanId` INTEGER NOT NULL, `startTime` TEXT, `endTime` TEXT, `price` INTEGER, " +
                "FOREIGN KEY(`sanId`) REFERENCES `fields`(`sanId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("INSERT INTO `time_slots` " +
                "SELECT `slotId`, `sanId`, `startTime`, `endTime`, " +
                "CASE WHEN `price` IS NULL THEN NULL ELSE CAST(ROUND(`price`) AS INTEGER) END " +
                "FROM `v8_time_slots`");
        db.execSQL("CREATE INDEX `index_time_slots_sanId` ON `time_slots` (`sanId`)");

        db.execSQL("CREATE TABLE `bookings` (" +
                "`bookingId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`legacyBookingId` TEXT, `userId` INTEGER NOT NULL, `sanId` INTEGER, " +
                "`bookingDate` TEXT, `startTime` TEXT, `endTime` TEXT, " +
                "`venueName` TEXT, `venueAddress` TEXT, `courtName` TEXT, " +
                "`contactName` TEXT, `contactPhone` TEXT, `receptionPhone` TEXT, " +
                "`hours` INTEGER NOT NULL DEFAULT 1, `totalPrice` INTEGER NOT NULL, " +
                "`pricePerPerson` INTEGER NOT NULL, `unitPriceVnd` INTEGER, `status` TEXT, " +
                "`syncStatus` TEXT NOT NULL DEFAULT 'PENDING_SYNC', " +
                "`chatRoomSyncStatus` TEXT NOT NULL DEFAULT 'PENDING_SYNC', " +
                "`inviteCode` TEXT, `createdAt` INTEGER NOT NULL, `cancelledAt` INTEGER, " +
                "`latitude` REAL, `longitude` REAL, " +
                "FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`sanId`) REFERENCES `fields`(`sanId`) ON UPDATE NO ACTION ON DELETE SET NULL)");
        db.execSQL("INSERT INTO `bookings` (" +
                "`bookingId`, `legacyBookingId`, `userId`, `sanId`, `bookingDate`, `startTime`, `endTime`, " +
                "`venueName`, `venueAddress`, `courtName`, `contactName`, `contactPhone`, `receptionPhone`, " +
                "`hours`, `totalPrice`, `pricePerPerson`, `unitPriceVnd`, `status`, `syncStatus`, " +
                "`chatRoomSyncStatus`, `inviteCode`, `createdAt`, `cancelledAt`, `latitude`, `longitude`) " +
                "SELECT `bookingId`, `legacyBookingId`, `userId`, `sanId`, `bookingDate`, `startTime`, `endTime`, " +
                "`venueName`, `venueAddress`, `courtName`, `contactName`, `contactPhone`, `receptionPhone`, " +
                "`hours`, CAST(ROUND(`totalPrice`) AS INTEGER), CAST(ROUND(`pricePerPerson`) AS INTEGER), " +
                "CASE WHEN `unitPriceVnd` IS NULL THEN NULL ELSE CAST(ROUND(`unitPriceVnd`) AS INTEGER) END, " +
                "`status`, `syncStatus`, `chatRoomSyncStatus`, `inviteCode`, `createdAt`, `cancelledAt`, " +
                "`latitude`, `longitude` FROM `v8_bookings`");
        db.execSQL("CREATE INDEX `index_bookings_userId` ON `bookings` (`userId`)");
        db.execSQL("CREATE INDEX `index_bookings_sanId` ON `bookings` (`sanId`)");
        db.execSQL("CREATE UNIQUE INDEX `index_bookings_inviteCode` ON `bookings` (`inviteCode`)");
        db.execSQL("CREATE UNIQUE INDEX `index_bookings_legacyBookingId_userId` ON `bookings` (`legacyBookingId`, `userId`)");

        db.execSQL("CREATE TABLE `booking_slots` (" +
                "`bookingId` INTEGER NOT NULL, `slotId` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(`bookingId`, `slotId`), " +
                "FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`bookingId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`slotId`) REFERENCES `time_slots`(`slotId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("INSERT INTO `booking_slots` SELECT `bookingId`, `slotId`, `slotOrder` FROM `v8_booking_slots`");
        db.execSQL("CREATE INDEX `index_booking_slots_bookingId` ON `booking_slots` (`bookingId`)");
        db.execSQL("CREATE INDEX `index_booking_slots_slotId` ON `booking_slots` (`slotId`)");

        db.execSQL("CREATE TABLE `booking_participants` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookingId` INTEGER NOT NULL, " +
                "`userId` INTEGER NOT NULL, `status` TEXT, `joinedAt` INTEGER NOT NULL, " +
                "`paymentStatus` TEXT, `paymentMethod` TEXT, `paidAt` INTEGER, " +
                "FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`bookingId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("INSERT INTO `booking_participants` " +
                "SELECT `id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt` " +
                "FROM `v8_booking_participants`");
        db.execSQL("CREATE UNIQUE INDEX `index_booking_participants_bookingId_userId` ON `booking_participants` (`bookingId`, `userId`)");
        db.execSQL("CREATE INDEX `index_booking_participants_userId` ON `booking_participants` (`userId`)");

        db.execSQL("DROP TABLE `v8_booking_slots`");
        db.execSQL("DROP TABLE `v8_booking_participants`");
        db.execSQL("DROP TABLE `v8_bookings`");
        db.execSQL("DROP TABLE `v8_time_slots`");
        db.execSQL("DROP TABLE `v8_fields`");
    }

    private static String columnType(SupportSQLiteDatabase db, String table, String column) {
        try (Cursor c = db.query("PRAGMA table_info(`" + table + "`)")) {
            int nameIdx = c.getColumnIndex("name");
            int typeIdx = c.getColumnIndex("type");
            while (c.moveToNext()) {
                if (column.equals(c.getString(nameIdx))) {
                    return c.getString(typeIdx);
                }
            }
        }
        return null;
    }

    private static boolean hasColumn(SupportSQLiteDatabase db, String table, String column) {
        return columnType(db, table, column) != null;
    }

    /**
     * Đưa DB về schema mới nhất. Việc nào đã làm rồi thì bỏ qua, nên chạy an toàn
     * cho máy đang ở bất kỳ phiên bản 7, 8 hoặc 9 nào (dù từ nhánh nào).
     */
    private static void ensureLatestSchema(SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `ai_conversations` (" +
                "`conversationId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "`lastMessage` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `ai_chat_messages` (" +
                "`messageId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`conversationId` INTEGER NOT NULL, " +
                "`senderType` TEXT, " +
                "`text` TEXT, " +
                "`timestamp` INTEGER NOT NULL, " +
                "`quickPromptsJson` TEXT, " +
                "FOREIGN KEY(`conversationId`) REFERENCES `ai_conversations`(`conversationId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_conversationId` ON `ai_chat_messages` (`conversationId`)");

        if (!hasColumn(db, "joined_matches", "startMillis")) {
            db.execSQL("ALTER TABLE `joined_matches` ADD COLUMN `startMillis` INTEGER NOT NULL DEFAULT 0");
        }

        db.execSQL("DROP TABLE IF EXISTS `match_return_confirmations`");

        if (!"INTEGER".equalsIgnoreCase(columnType(db, "fields", "price"))) {
            convertPricesToInteger(db);
        }
    }

    public static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            ensureLatestSchema(db);
        }
    };

    public static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            ensureLatestSchema(db);
        }
    };

    public static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            ensureLatestSchema(db);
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
                            .addMigrations(
                                    MIGRATION_1_2,
                                    MIGRATION_2_3,
                                    MIGRATION_3_4,
                                    MIGRATION_4_5,
                                    MIGRATION_5_6,
                                    MIGRATION_6_7,
                                    MIGRATION_7_8,
                                    MIGRATION_8_9,
                                    MIGRATION_9_10
                            )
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
        // Football
        fields.add(new SanField("Sân 5 Số 1", "Sân 5", "123 Đường A, Quận 1, TP.HCM",
                10.7769, 106.7009, "06:00", "23:00", "Anh Hùng", "0900000001",
                300000, 10, ""));
        fields.add(new SanField("Sân 7 Số 2", "Sân 7", "45 Đường B, Quận 3, TP.HCM",
                10.7840, 106.6860, "06:00", "23:00", "Chị Lan", "0900000002",
                500000, 14, ""));
        fields.add(new SanField("Sân bóng đá Khu B ĐHQG", "Sân 5 - Football", "KTX Khu B ĐHQG, TP. Thủ Đức",
                10.8820, 106.7830, "06:00", "22:30", "Anh Nam", "0900000003",
                220000, 10, ""));
        fields.add(new SanField("Thu Duc 7v7 Football Arena", "Sân 7 - Football", "Đỗ Xuân Hợp, TP. Thủ Đức",
                10.8425, 106.7950, "06:00", "23:00", "Anh Tuấn", "0900000004",
                320000, 14, ""));

        // Badminton
        fields.add(new SanField("Nhà thi đấu ĐH Nông Lâm", "Badminton", "KP6, Linh Trung, TP. Thủ Đức",
                10.8704, 106.7892, "06:00", "22:00", "Ban quản lý", "0900000005",
                80000, 8, ""));
        fields.add(new SanField("Sân cầu lông Tân Bình", "Badminton", "Hoàng Hoa Thám, Tân Bình, TP.HCM",
                10.8012, 106.6523, "05:30", "23:00", "Anh Minh", "0900000006",
                100000, 8, ""));
        fields.add(new SanField("CLB Cầu lông Quận 10 Arena", "Badminton", "Thành Thái, Quận 10, TP.HCM",
                10.7735, 106.6675, "06:00", "23:00", "Chị Thảo", "0900000007",
                130000, 8, ""));

        // Pickleball
        fields.add(new SanField("Sân Pickleball Thảo Điền", "Pickleball", "Thảo Điền, TP. Thủ Đức",
                10.8039, 106.7312, "06:00", "22:00", "Anh Khoa", "0900000008",
                160000, 8, ""));
        fields.add(new SanField("Làng Đại Học Pickleball Club", "Pickleball", "KĐT ĐHQG, TP. Thủ Đức",
                10.8780, 106.8010, "06:00", "22:00", "Anh Dũng", "0900000009",
                130000, 8, ""));
        fields.add(new SanField("Saigon Pickleball Hub", "Pickleball", "Nguyễn Thị Thập, Quận 7, TP.HCM",
                10.7345, 106.7215, "06:00", "22:30", "Chị Vy", "0900000010",
                200000, 8, ""));

        // Volleyball
        fields.add(new SanField("Nhà thi đấu Phú Thọ", "Volleyball", "Lý Thường Kiệt, Quận 11, TP.HCM",
                10.7685, 106.6575, "06:00", "21:30", "Ban quản lý", "0900000011",
                180000, 12, ""));
        fields.add(new SanField("Sân bóng chuyền Bình Thạnh", "Volleyball", "Điện Biên Phủ, Bình Thạnh, TP.HCM",
                10.8105, 106.7105, "06:00", "22:00", "Anh Phát", "0900000012",
                140000, 12, ""));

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

            long total = (slot.price != null) ? slot.price : field.price;
            long share = total / Math.max(1, field.maxPlayers);
            if (total % Math.max(1, field.maxPlayers) != 0) {
                share++;
            }
            long roundedThousands = share / 1_000L;
            if (share % 1_000L != 0) {
                roundedThousands++;
            }
            long perPerson = roundedThousands * 1_000L;

            Booking b = new Booking();
            b.userId = userId;
            b.sanId = field.sanId;
            b.bookingDate = date;
            b.startTime = slot.startTime;
            b.endTime = slot.endTime;
            b.totalPrice = total;
            b.unitPriceVnd = (slot.price != null) ? slot.price : field.price;
            b.pricePerPerson = perPerson;
            b.status = "CONFIRMED";
            b.syncStatus = "PENDING_SYNC";
            b.chatRoomSyncStatus = "PENDING_SYNC";
            b.inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            int bookingId = (int) bookingDao().insert(b);
            bookingSlotDao().insert(new BookingSlot(bookingId, slot.slotId, 0));
            participantDao().insert(new BookingParticipant(bookingId, userId));
            return bookingId;
        });
    }
}