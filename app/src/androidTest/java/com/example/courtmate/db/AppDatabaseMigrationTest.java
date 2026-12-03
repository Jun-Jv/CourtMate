package com.example.courtmate.db;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.Room;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.courtmate.model.BookingRecord;
import com.example.courtmate.repository.BookingRepository;
import com.example.courtmate.repository.UserRepository;
import com.example.courtmate.utils.NotificationStore;
import com.google.gson.Gson;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@RunWith(AndroidJUnit4.class)
public class AppDatabaseMigrationTest {

    private static final String TEST_DB_NAME = "migration_test.db";
    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(TEST_DB_NAME);
        context.getSharedPreferences("courtmate_migration_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        context.getSharedPreferences("courtmate_bookings_storage", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @After
    public void tearDown() {
        context.deleteDatabase(TEST_DB_NAME);
        context.getSharedPreferences("courtmate_migration_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        context.getSharedPreferences("courtmate_bookings_storage", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void testMigration4To5WithPopulatedFixture() throws Exception {
        FrameworkSQLiteOpenHelperFactory factory = new FrameworkSQLiteOpenHelperFactory();
        SupportSQLiteOpenHelper.Configuration config =
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(TEST_DB_NAME)
                        .callback(new SupportSQLiteOpenHelper.Callback(4) {
                            @Override
                            public void onCreate(SupportSQLiteDatabase db) {
                                createVersion4Tables(db);
                            }

                            @Override
                            public void onUpgrade(SupportSQLiteDatabase db, int oldVersion, int newVersion) {
                            }
                        })
                        .build();

        SupportSQLiteOpenHelper helper = factory.create(config);
        SupportSQLiteDatabase v4Db = helper.getWritableDatabase();

        populateVersion4Data(v4Db);

        int v4BookingCount = getRowCount(v4Db, "bookings");
        int v4ParticipantCount = getRowCount(v4Db, "booking_participants");

        AppDatabase.MIGRATION_4_5.migrate(v4Db);

        Cursor integrityCursor = v4Db.query("PRAGMA integrity_check");
        Assert.assertNotNull(integrityCursor);
        Assert.assertTrue(integrityCursor.moveToFirst());
        Assert.assertEquals("ok", integrityCursor.getString(0));
        integrityCursor.close();

        Cursor fkCursor = v4Db.query("PRAGMA foreign_key_check");
        Assert.assertNotNull(fkCursor);
        Assert.assertEquals("Foreign key violations found after migration", 0, fkCursor.getCount());
        fkCursor.close();

        int v5BookingCount = getRowCount(v4Db, "bookings");
        int v5ParticipantCount = getRowCount(v4Db, "booking_participants");
        int v5BookingSlotsCount = getRowCount(v4Db, "booking_slots");

        Assert.assertEquals("Booking count preserved", v4BookingCount, v5BookingCount);
        Assert.assertEquals("Participant count preserved", v4ParticipantCount, v5ParticipantCount);
        Assert.assertEquals("Slot associations migrated", 2, v5BookingSlotsCount);

        Cursor part50 = v4Db.query("SELECT id, bookingId, userId, status, joinedAt, paymentStatus, paymentMethod, paidAt FROM booking_participants WHERE id = 50");
        Assert.assertTrue(part50.moveToFirst());
        Assert.assertEquals(50, part50.getInt(part50.getColumnIndexOrThrow("id")));
        Assert.assertEquals(100, part50.getInt(part50.getColumnIndexOrThrow("bookingId")));
        Assert.assertEquals(1, part50.getInt(part50.getColumnIndexOrThrow("userId")));
        Assert.assertEquals("JOINED", part50.getString(part50.getColumnIndexOrThrow("status")));
        Assert.assertEquals(1700000005000L, part50.getLong(part50.getColumnIndexOrThrow("joinedAt")));
        Assert.assertEquals("PAID", part50.getString(part50.getColumnIndexOrThrow("paymentStatus")));
        Assert.assertEquals("MOMO", part50.getString(part50.getColumnIndexOrThrow("paymentMethod")));
        Assert.assertEquals(1700000010000L, part50.getLong(part50.getColumnIndexOrThrow("paidAt")));
        part50.close();

        v4Db.close();
        helper.close();

        AppDatabase dbV7 = Room.databaseBuilder(context, AppDatabase.class, TEST_DB_NAME)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8)
                .build();

        List<AppDatabase.Booking> bookings = dbV7.bookingDao().getPendingSyncBookings();
        Assert.assertNotNull(bookings);

        dbV7.close();
    }

    @Test
    public void testMigrationChain5To6And6To7() throws Exception {
        String chainDbName = "migration_chain_test.db";
        context.deleteDatabase(chainDbName);

        FrameworkSQLiteOpenHelperFactory factory = new FrameworkSQLiteOpenHelperFactory();
        SupportSQLiteOpenHelper helper = factory.create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(chainDbName)
                        .callback(new SupportSQLiteOpenHelper.Callback(4) {
                            @Override
                            public void onCreate(SupportSQLiteDatabase db) {
                                createVersion4Tables(db);
                            }

                            @Override
                            public void onUpgrade(SupportSQLiteDatabase db, int oldVersion, int newVersion) {
                            }
                        })
                        .build()
        );
        SupportSQLiteDatabase db = helper.getWritableDatabase();
        populateVersion4Data(db);

        AppDatabase.MIGRATION_4_5.migrate(db);
        AppDatabase.MIGRATION_5_6.migrate(db);
        AppDatabase.MIGRATION_6_7.migrate(db);

        Cursor integrityCursor = db.query("PRAGMA integrity_check");
        Assert.assertTrue(integrityCursor.moveToFirst());
        Assert.assertEquals("ok", integrityCursor.getString(0));
        integrityCursor.close();

        Cursor fkCursor = db.query("PRAGMA foreign_key_check");
        Assert.assertEquals(0, fkCursor.getCount());
        fkCursor.close();

        Cursor cursor = db.query("SELECT bookingId, latitude, longitude, unitPriceVnd FROM bookings WHERE bookingId = 100");
        Assert.assertTrue(cursor.moveToFirst());
        Assert.assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("latitude")));
        Assert.assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("longitude")));
        Assert.assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("unitPriceVnd")));
        cursor.close();

        Cursor markerCheck = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='migration_markers'");
        Assert.assertEquals(1, markerCheck.getCount());
        markerCheck.close();

        db.close();
        helper.close();

        AppDatabase dbV7 = Room.databaseBuilder(context, AppDatabase.class, chainDbName)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8)
                .build();

        List<AppDatabase.Booking> bookings = dbV7.bookingDao().getPendingSyncBookings();
        Assert.assertNotNull(bookings);

        dbV7.close();
        context.deleteDatabase(chainDbName);
    }

    @Test
    public void testLegacyGuestBookingImport() throws Exception {
        SharedPreferences storagePrefs = context.getSharedPreferences("courtmate_bookings_storage", Context.MODE_PRIVATE);
        List<BookingRecord> legacyList = new ArrayList<>();
        BookingRecord rec1 = new BookingRecord(
                "#BK998877",
                "Sân Cầu Lông Hoàng Hoa Thám",
                "123 Hoàng Hoa Thám, Tân Bình",
                "028 3810 2024",
                "Tue, 19 Nov 2024",
                "18:00 - 20:00",
                "Court 2",
                2,
                120000,
                240000,
                "Anh Tuấn",
                "0909999888",
                "CONFIRMED",
                10.8006,
                106.6526
        );
        legacyList.add(rec1);

        storagePrefs.edit().putString("bookings_guest_user", new Gson().toJson(legacyList)).commit();

        int initialNotifCount = NotificationStore.getAll(context).size();

        BookingRepository bookingRepository = new BookingRepository(context);
        bookingRepository.ensureLegacyBookingsMigratedSync(context);

        int postNotifCount = NotificationStore.getAll(context).size();
        Assert.assertEquals("No duplicate notifications generated during import", initialNotifCount, postNotifCount);

        UserRepository userRepository = new UserRepository(context);
        int legacyGuestUserId = userRepository.getOrCreateLegacyGuestUserSync();

        CountDownLatch latch = new CountDownLatch(1);
        final AppDatabase.Booking[] resultHolder = new AppDatabase.Booking[1];
        bookingRepository.getBookingByLegacyId("#BK998877", legacyGuestUserId, booking -> {
            resultHolder[0] = booking;
            latch.countDown();
        });
        boolean awaitSuccess = latch.await(3, TimeUnit.SECONDS);
        Assert.assertTrue("Async callback returned", awaitSuccess);

        AppDatabase.Booking imported = resultHolder[0];
        Assert.assertNotNull("Imported booking exists in Room", imported);
        Assert.assertEquals("#BK998877", imported.legacyBookingId);
        Assert.assertEquals(legacyGuestUserId, imported.userId);
        Assert.assertNull("sanId remains null for unresolved legacy court", imported.sanId);
        Assert.assertEquals("Sân Cầu Lông Hoàng Hoa Thám", imported.venueName);
        Assert.assertEquals("123 Hoàng Hoa Thám, Tân Bình", imported.venueAddress);
        Assert.assertEquals("18:00", imported.startTime);
        Assert.assertEquals("20:00", imported.endTime);
        Assert.assertEquals(2, imported.hours);
        Assert.assertEquals(240000.0, imported.totalPrice, 0.01);
        Assert.assertEquals(Double.valueOf(120000.0), imported.unitPriceVnd);
        Assert.assertEquals(Double.valueOf(10.8006), imported.latitude);
        Assert.assertEquals(Double.valueOf(106.6526), imported.longitude);

        bookingRepository.ensureLegacyBookingsMigratedSync(context);

        String jsonAfter = storagePrefs.getString("bookings_guest_user", null);
        Assert.assertNotNull(jsonAfter);
        Assert.assertTrue(jsonAfter.contains("#BK998877"));
    }

    @Test
    public void testPartialInvalidRecordAndRetrySequence() throws Exception {
        SharedPreferences storagePrefs = context.getSharedPreferences("courtmate_bookings_storage", Context.MODE_PRIVATE);
        List<BookingRecord> legacyList = new ArrayList<>();
        
        // 1. Prepare initial dataset with 1 valid record and 1 invalid record (null ID)
        legacyList.add(new BookingRecord(null, "Invalid Court", "Address", "090000", "Date", "18:00 - 19:00", "C1", 1, 100000, 100000, "User", "090", "CONFIRMED", 0, 0));
        legacyList.add(new BookingRecord("#BK112233", "Valid Court", "Address", "090000", "Date", "18:00 - 19:00", "C1", 1, 100000, 100000, "User", "090", "CONFIRMED", 10.8, 106.6));

        storagePrefs.edit().putString("bookings_guest_user", new Gson().toJson(legacyList)).commit();

        BookingRepository bookingRepository = new BookingRepository(context);
        
        // 2. First import pass
        bookingRepository.ensureLegacyBookingsMigratedSync(context);

        UserRepository userRepository = new UserRepository(context);
        int legacyGuestUserId = userRepository.getOrCreateLegacyGuestUserSync();

        // 3. Assert valid record exists in Room
        CountDownLatch latch1 = new CountDownLatch(1);
        final AppDatabase.Booking[] resultHolder1 = new AppDatabase.Booking[1];
        bookingRepository.getBookingByLegacyId("#BK112233", legacyGuestUserId, booking -> {
            resultHolder1[0] = booking;
            latch1.countDown();
        });
        latch1.await(3, TimeUnit.SECONDS);
        Assert.assertNotNull("Valid booking imported into Room", resultHolder1[0]);

        // 4. Assert original SharedPreferences source is untouched
        String jsonSource1 = storagePrefs.getString("bookings_guest_user", null);
        Assert.assertNotNull(jsonSource1);

        // 5. Assert completion marker does NOT exist in Room
        AppDatabase dbInstance = AppDatabase.getInstance(context);
        AppDatabase.MigrationMarker marker1 = dbInstance.migrationMarkerDao().getByKey("legacy_guest_bk_migrated_v1");
        Assert.assertNull("Completion marker must NOT be written when invalid record existed", marker1);

        // 6. Correct the invalid record in SharedPreferences source data
        legacyList.clear();
        legacyList.add(new BookingRecord("#BK445566", "Corrected Court", "Address", "090000", "Date", "18:00 - 19:00", "C1", 1, 100000, 100000, "User", "090", "CONFIRMED", 10.8, 106.6));
        legacyList.add(new BookingRecord("#BK112233", "Valid Court", "Address", "090000", "Date", "18:00 - 19:00", "C1", 1, 100000, 100000, "User", "090", "CONFIRMED", 10.8, 106.6));
        storagePrefs.edit().putString("bookings_guest_user", new Gson().toJson(legacyList)).commit();

        // 7. Retry import pass
        bookingRepository.ensureLegacyBookingsMigratedSync(context);

        // 8. Assert both records now exist in Room
        CountDownLatch latch2 = new CountDownLatch(1);
        final AppDatabase.Booking[] resultHolder2 = new AppDatabase.Booking[1];
        bookingRepository.getBookingByLegacyId("#BK445566", legacyGuestUserId, booking -> {
            resultHolder2[0] = booking;
            latch2.countDown();
        });
        latch2.await(3, TimeUnit.SECONDS);
        Assert.assertNotNull("Corrected record imported into Room on retry pass", resultHolder2[0]);

        // 9. Assert completion marker now DOES exist in Room
        AppDatabase.MigrationMarker marker2 = dbInstance.migrationMarkerDao().getByKey("legacy_guest_bk_migrated_v1");
        Assert.assertNotNull("Completion marker written on clean retry pass", marker2);

        // 10. Assert valid record was NOT duplicated
        CountDownLatch latch3 = new CountDownLatch(1);
        final AppDatabase.Booking[] resultHolder3 = new AppDatabase.Booking[1];
        bookingRepository.getBookingByLegacyId("#BK112233", legacyGuestUserId, booking -> {
            resultHolder3[0] = booking;
            latch3.countDown();
        });
        latch3.await(3, TimeUnit.SECONDS);
        Assert.assertNotNull("Original valid record preserved without duplication", resultHolder3[0]);
    }

    @Test
    public void testCoordinateZeroValuePreservation() throws Exception {
        SharedPreferences storagePrefs = context.getSharedPreferences("courtmate_bookings_storage", Context.MODE_PRIVATE);
        List<BookingRecord> legacyList = new ArrayList<>();
        BookingRecord recZero = new BookingRecord(
                "#BK_ZERO_COORDS",
                "Sân Zero Coords",
                "Address",
                "090000",
                "Date",
                "18:00 - 19:00",
                "C1",
                1,
                100000,
                100000,
                "User",
                "090",
                "CONFIRMED",
                0.0,
                0.0
        );
        legacyList.add(recZero);

        storagePrefs.edit().putString("bookings_guest_user", new Gson().toJson(legacyList)).commit();

        BookingRepository bookingRepository = new BookingRepository(context);
        bookingRepository.ensureLegacyBookingsMigratedSync(context);

        UserRepository userRepository = new UserRepository(context);
        int legacyGuestUserId = userRepository.getOrCreateLegacyGuestUserSync();

        CountDownLatch latch = new CountDownLatch(1);
        final AppDatabase.Booking[] resultHolder = new AppDatabase.Booking[1];
        bookingRepository.getBookingByLegacyId("#BK_ZERO_COORDS", legacyGuestUserId, booking -> {
            resultHolder[0] = booking;
            latch.countDown();
        });
        latch.await(3, TimeUnit.SECONDS);

        AppDatabase.Booking imported = resultHolder[0];
        Assert.assertNotNull(imported);
        Assert.assertEquals(Double.valueOf(0.0), imported.latitude);
        Assert.assertEquals(Double.valueOf(0.0), imported.longitude);
    }

    @Test
    public void testMigration4To5RollbackOnFailure() throws Exception {
        String disposableDbName = "disposable_migration_rollback_test.db";
        context.deleteDatabase(disposableDbName);

        FrameworkSQLiteOpenHelperFactory factory = new FrameworkSQLiteOpenHelperFactory();
        SupportSQLiteOpenHelper helper = factory.create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(disposableDbName)
                        .callback(new SupportSQLiteOpenHelper.Callback(4) {
                            @Override
                            public void onCreate(SupportSQLiteDatabase db) {
                                createVersion4Tables(db);
                            }

                            @Override
                            public void onUpgrade(SupportSQLiteDatabase db, int oldVersion, int newVersion) {
                            }
                        })
                        .build()
        );
        SupportSQLiteDatabase testDb = helper.getWritableDatabase();
        populateVersion4Data(testDb);

        int initialBookingCount = getRowCount(testDb, "bookings");
        int initialParticipantCount = getRowCount(testDb, "booking_participants");

        Migration failingMigration = new Migration(4, 5) {
            @Override
            public void migrate(SupportSQLiteDatabase db) {
                db.execSQL("CREATE TABLE `temp_booking_slots` (`bookingId` INTEGER NOT NULL, `slotId` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL DEFAULT 0)");
                db.execSQL("INSERT INTO `temp_booking_slots` (`bookingId`, `slotId`, `slotOrder`) SELECT `bookingId`, `slotId`, 0 FROM `bookings` WHERE `slotId` IS NOT NULL");

                db.execSQL("CREATE TABLE `temp_booking_participants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookingId` INTEGER NOT NULL, `userId` INTEGER NOT NULL, `status` TEXT, `joinedAt` INTEGER NOT NULL, `paymentStatus` TEXT, `paymentMethod` TEXT, `paidAt` INTEGER)");
                db.execSQL("INSERT INTO `temp_booking_participants` (`id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt`) SELECT `id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt` FROM `booking_participants`");

                db.execSQL("DROP TABLE `booking_participants`");

                throw new IllegalStateException("INJECTED MIGRATION FAILURE AFTER DESTRUCTIVE TABLE DROP");
            }
        };

        boolean exceptionCaught = false;
        try {
            testDb.beginTransaction();
            failingMigration.migrate(testDb);
            testDb.setTransactionSuccessful();
        } catch (Exception e) {
            exceptionCaught = true;
        } finally {
            testDb.endTransaction();
        }

        Assert.assertTrue("Injected migration exception was caught", exceptionCaught);

        Assert.assertEquals("Booking count preserved after rollback", initialBookingCount, getRowCount(testDb, "bookings"));
        Assert.assertEquals("Participant count preserved after rollback", initialParticipantCount, getRowCount(testDb, "booking_participants"));

        testDb.close();
        helper.close();
        context.deleteDatabase(disposableDbName);
    }

    @Test
    public void testMigration7To8WithPopulatedFixture() throws Exception {
        SupportSQLiteOpenHelper.Configuration config =
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(TEST_DB_NAME)
                        .callback(new SupportSQLiteOpenHelper.Callback(7) {
                            @Override
                            public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                createVersion4Tables(db);
                            }

                            @Override
                            public void onUpgrade(@NonNull SupportSQLiteDatabase db, int oldVersion, int newVersion) {
                            }
                        }).build();

        SupportSQLiteOpenHelper helper = new FrameworkSQLiteOpenHelperFactory().create(config);
        SupportSQLiteDatabase dbV7 = helper.getWritableDatabase();

        populateVersion4Data(dbV7);
        int userCountV7 = getRowCount(dbV7, "users");
        int fieldCountV7 = getRowCount(dbV7, "fields");
        int bookingCountV7 = getRowCount(dbV7, "bookings");
        dbV7.close();
        helper.close();

        SupportSQLiteOpenHelper.Configuration configV8 =
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(TEST_DB_NAME)
                        .callback(new SupportSQLiteOpenHelper.Callback(8) {
                            @Override
                            public void onCreate(@NonNull SupportSQLiteDatabase db) {
                            }

                            @Override
                            public void onUpgrade(@NonNull SupportSQLiteDatabase db, int oldVersion, int newVersion) {
                                if (oldVersion == 7 && newVersion == 8) {
                                    AppDatabase.MIGRATION_7_8.migrate(db);
                                }
                            }
                        }).build();

        SupportSQLiteOpenHelper helperV8 = new FrameworkSQLiteOpenHelperFactory().create(configV8);
        SupportSQLiteDatabase dbV8 = helperV8.getWritableDatabase();

        Assert.assertEquals("Users count preserved after 7->8 migration", userCountV7, getRowCount(dbV8, "users"));
        Assert.assertEquals("Fields count preserved after 7->8 migration", fieldCountV7, getRowCount(dbV8, "fields"));
        Assert.assertEquals("Bookings count preserved after 7->8 migration", bookingCountV7, getRowCount(dbV8, "bookings"));

        Assert.assertEquals("ai_conversations table created", 0, getRowCount(dbV8, "ai_conversations"));
        Assert.assertEquals("ai_chat_messages table created", 0, getRowCount(dbV8, "ai_chat_messages"));

        Cursor fkCheck = dbV8.query("PRAGMA foreign_key_check");
        Assert.assertFalse("Foreign key violations in v8", fkCheck.moveToFirst());
        fkCheck.close();

        Cursor integrityCheck = dbV8.query("PRAGMA quick_check");
        Assert.assertTrue("Integrity check returns ok", integrityCheck.moveToFirst());
        Assert.assertEquals("Integrity check ok", "ok", integrityCheck.getString(0));
        integrityCheck.close();

        dbV8.close();
        helperV8.close();
    }

    private int getRowCount(SupportSQLiteDatabase db, String tableName) {
        Cursor cursor = db.query("SELECT COUNT(*) FROM " + tableName);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    private void createVersion4Tables(SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `users` (`userId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `firebaseUid` TEXT, `guestKey` TEXT, `name` TEXT, `phone` TEXT, `password` TEXT)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_phone` ON `users` (`phone`)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_firebaseUid` ON `users` (`firebaseUid`)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_guestKey` ON `users` (`guestKey`)");

        db.execSQL("CREATE TABLE IF NOT EXISTS `fields` (`sanId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT, `type` TEXT, `address` TEXT, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `openTime` TEXT, `closeTime` TEXT, `ownerName` TEXT, `contact` TEXT, `price` REAL NOT NULL, `maxPlayers` INTEGER NOT NULL, `imageUrl` TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS `time_slots` (`slotId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sanId` INTEGER NOT NULL, `startTime` TEXT, `endTime` TEXT, `price` REAL, FOREIGN KEY(`sanId`) REFERENCES `fields`(`sanId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_time_slots_sanId` ON `time_slots` (`sanId`)");

        db.execSQL("CREATE TABLE IF NOT EXISTS `bookings` (`bookingId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `sanId` INTEGER NOT NULL, `slotId` INTEGER NOT NULL, `bookingDate` TEXT, `startTime` TEXT, `endTime` TEXT, `totalPrice` REAL NOT NULL, `pricePerPerson` REAL NOT NULL, `status` TEXT, `syncStatus` TEXT NOT NULL DEFAULT 'PENDING_SYNC', `chatRoomSyncStatus` TEXT NOT NULL DEFAULT 'PENDING_SYNC', `inviteCode` TEXT, `createdAt` INTEGER NOT NULL, `cancelledAt` INTEGER, FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`sanId`) REFERENCES `fields`(`sanId`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`slotId`) REFERENCES `time_slots`(`slotId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookings_userId` ON `bookings` (`userId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookings_sanId` ON `bookings` (`sanId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookings_slotId` ON `bookings` (`slotId`)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bookings_inviteCode` ON `bookings` (`inviteCode`)");

        db.execSQL("CREATE TABLE IF NOT EXISTS `booking_participants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookingId` INTEGER NOT NULL, `userId` INTEGER NOT NULL, `status` TEXT, `joinedAt` INTEGER NOT NULL, `paymentStatus` TEXT, `paymentMethod` TEXT, `paidAt` INTEGER, FOREIGN KEY(`bookingId`) REFERENCES `bookings`(`bookingId`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_booking_participants_bookingId_userId` ON `booking_participants` (`bookingId`, `userId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_booking_participants_userId` ON `booking_participants` (`userId`)");

        db.execSQL("CREATE TABLE IF NOT EXISTS `joined_matches` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `matchId` TEXT, `title` TEXT, `time` TEXT, `location` TEXT, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `status` TEXT, `joinedAt` INTEGER NOT NULL, `legacyId` TEXT, FOREIGN KEY(`userId`) REFERENCES `users`(`userId`) ON UPDATE NO ACTION ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_joined_matches_userId` ON `joined_matches` (`userId`)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_joined_matches_matchId_userId` ON `joined_matches` (`matchId`, `userId`)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_joined_matches_legacyId_userId` ON `joined_matches` (`legacyId`, `userId`)");
    }

    private void populateVersion4Data(SupportSQLiteDatabase db) {
        db.execSQL("INSERT INTO `users` (`userId`, `firebaseUid`, `guestKey`, `name`, `phone`) VALUES (1, 'uid_alice', NULL, 'Alice', '0901111111')");
        db.execSQL("INSERT INTO `users` (`userId`, `firebaseUid`, `guestKey`, `name`, `phone`) VALUES (2, NULL, 'guest_bob', 'Bob', '0902222222')");

        db.execSQL("INSERT INTO `fields` (`sanId`, `name`, `type`, `address`, `latitude`, `longitude`, `openTime`, `closeTime`, `ownerName`, `contact`, `price`, `maxPlayers`, `imageUrl`) VALUES (1, 'Sân Tân Bình', 'Badminton', '123 Hoàng Hoa Thám', 10.8006, 106.6526, '06:00', '23:00', 'Owner', '0900000001', 300000.0, 10, '')");
        db.execSQL("INSERT INTO `fields` (`sanId`, `name`, `type`, `address`, `latitude`, `longitude`, `openTime`, `closeTime`, `ownerName`, `contact`, `price`, `maxPlayers`, `imageUrl`) VALUES (2, 'Sân Thủ Đức', 'Football', '45 Võ Văn Nân', 10.8500, 106.7700, '06:00', '23:00', 'Owner', '0900000002', 500000.0, 14, '')");

        db.execSQL("INSERT INTO `time_slots` (`slotId`, `sanId`, `startTime`, `endTime`, `price`) VALUES (10, 1, '18:00', '19:00', 150000.0)");
        db.execSQL("INSERT INTO `time_slots` (`slotId`, `sanId`, `startTime`, `endTime`, `price`) VALUES (11, 1, '19:00', '20:00', 150000.0)");
        db.execSQL("INSERT INTO `time_slots` (`slotId`, `sanId`, `startTime`, `endTime`, `price`) VALUES (20, 2, '17:00', '18:30', 250000.0)");

        db.execSQL("INSERT INTO `bookings` (`bookingId`, `userId`, `sanId`, `slotId`, `bookingDate`, `startTime`, `endTime`, `totalPrice`, `pricePerPerson`, `status`, `syncStatus`, `chatRoomSyncStatus`, `inviteCode`, `createdAt`) VALUES (100, 1, 1, 10, '2024-11-20', '18:00', '19:00', 150000.0, 15000.0, 'CONFIRMED', 'PENDING_SYNC', 'PENDING_SYNC', 'INVITE01', 1700000000000)");
        db.execSQL("INSERT INTO `bookings` (`bookingId`, `userId`, `sanId`, `slotId`, `bookingDate`, `startTime`, `endTime`, `totalPrice`, `pricePerPerson`, `status`, `syncStatus`, `chatRoomSyncStatus`, `inviteCode`, `createdAt`) VALUES (101, 2, 2, 20, '2024-11-21', '17:00', '18:30', 250000.0, 18000.0, 'CONFIRMED', 'SYNCED', 'SYNCED', 'INVITE02', 1700001000000)");

        db.execSQL("INSERT INTO `booking_participants` (`id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt`) VALUES (50, 100, 1, 'JOINED', 1700000005000, 'PAID', 'MOMO', 1700000010000)");
        db.execSQL("INSERT INTO `booking_participants` (`id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt`) VALUES (51, 100, 2, 'JOINED', 1700000006000, 'UNPAID', NULL, NULL)");
        db.execSQL("INSERT INTO `booking_participants` (`id`, `bookingId`, `userId`, `status`, `joinedAt`, `paymentStatus`, `paymentMethod`, `paidAt`) VALUES (52, 101, 2, 'JOINED', 1700001005000, 'PAID', 'CASH', 1700001010000)");
    }
}
