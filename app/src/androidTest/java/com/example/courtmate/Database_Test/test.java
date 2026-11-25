package com.example.courtmate.Database_Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.courtmate.hi.AppDatabase;
import com.example.courtmate.hi.ChatRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
@RunWith(AndroidJUnit4.class)
public class test {

        private AppDatabase db;

        @Before
        public void setUp() {
            Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
            // Database tạm trong RAM, test xong là mất, không đụng dữ liệu thật
            db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).build();
        }

        @After
        public void tearDown() {
            db.close();
        }

        @Test
        public void fullFlow() {
            // Chuẩn bị dữ liệu
            db.userDao().insert(new AppDatabase.User("An", "0900000000", "123"));
            AppDatabase.User user = db.userDao().login("0900000000", "123");
            assertNotNull(user);

            List<AppDatabase.SanField> fl = new ArrayList<>();
            fl.add(new AppDatabase.SanField("Sân 5 Số 1", "Sân 5", "123 Đường A",
                    10.7769, 106.7009, "06:00", "23:00", "Anh Hùng", "0900000001", 300000, 10, ""));
            db.fieldDao().insertAll(fl);
            AppDatabase.SanField field = db.fieldDao().getAll().get(0);

            List<AppDatabase.TimeSlot> sl = new ArrayList<>();
            sl.add(new AppDatabase.TimeSlot(field.sanId, "17:00", "18:30"));
            db.timeSlotDao().insertAll(sl);
            AppDatabase.TimeSlot slot = db.timeSlotDao().getBySan(field.sanId).get(0);

            String date = "2027-01-15";

            // Chưa đặt thì khung giờ trống
            assertEquals("AVAILABLE", status(field, slot, date));

            // Đặt sân
            int bookingId = db.createBooking(user.userId, field, slot, date);
            assertEquals(30000.0, db.bookingDao().getById(bookingId).pricePerPerson, 0.01);
            assertEquals(1, db.participantDao().countJoined(bookingId));
            assertEquals("BOOKED", status(field, slot, date));

            // Đặt trùng phải bị chặn
            try {
                db.createBooking(user.userId, field, slot, date);
                fail("Dat trung ma khong bi chan");
            } catch (IllegalStateException e) {
                // đúng như mong đợi
            }

            // Thanh toán, rồi hủy đơn
            db.participantDao().pay(bookingId, user.userId, "MOMO", System.currentTimeMillis());
            db.bookingDao().cancel(bookingId, System.currentTimeMillis());
            db.participantDao().refundAll(bookingId);
            assertEquals("CANCELLED", db.bookingDao().getById(bookingId).status);

            // Hủy xong thì khung giờ trống lại
            assertEquals("AVAILABLE", status(field, slot, date));
        }

        private String status(AppDatabase.SanField f, AppDatabase.TimeSlot s, String date) {
            return AppDatabase.slotStatus(s.slotId,
                    db.bookingDao().getSlotUsage(f.sanId, date), f.maxPlayers);
        }

    @Test
    public void chatFlow() throws Exception {
        int bookingId = (int) (System.currentTimeMillis() % 1000000); // đổi mỗi lần chạy
        com.google.android.gms.tasks.Tasks.await(ChatRepository.createRoom(bookingId, 1, 1));
        com.google.android.gms.tasks.Tasks.await(ChatRepository.addMember(bookingId, 2));
        com.google.android.gms.tasks.Tasks.await(
                ChatRepository.sendMessage(bookingId, 1, "An", "xin chao"));

        com.google.firebase.firestore.DocumentSnapshot snap =
                com.google.android.gms.tasks.Tasks.await(
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("chat_rooms").document(ChatRepository.roomId(bookingId)).get());
        ChatRepository.ChatRoom room = snap.toObject(ChatRepository.ChatRoom.class);

        assertEquals(2, room.memberIds.size());
        assertEquals("xin chao", room.lastMessage);
    }
    }



