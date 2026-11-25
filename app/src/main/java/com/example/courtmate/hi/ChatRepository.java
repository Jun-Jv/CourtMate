package com.example.courtmate.hi;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.ServerTimestamp;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Toàn bộ phần dữ liệu CHAT (Cloud Firestore) trong 1 file.
 *
 * Cấu trúc trên Firestore:
 *   chat_rooms/{chatId}                 -> ChatRoom   (chatId = "booking_" + bookingId)
 *   chat_rooms/{chatId}/messages/{id}   -> Message
 *
 * Firestore không cần tạo bảng trước: ghi dữ liệu lần đầu là nó tự tạo.
 */
public class ChatRepository {

    private static final String ROOMS = "chat_rooms";
    private static final String MESSAGES = "messages";

    // =====================================================================
    // 1. CẤU TRÚC DỮ LIỆU (như "bảng")
    //    Firestore bắt buộc: class public, có constructor rỗng, field public.
    // =====================================================================

    /** Một phòng chat, gắn với 1 đơn đặt sân. */
    public static class ChatRoom {
        public String chatId;                           // "booking_12"
        public int bookingId;                           // liên kết bookings.bookingId (Room)
        public int sanId;                               // liên kết fields.sanId (Room)
        public List<Integer> memberIds = new ArrayList<>(); // các userId đang trong phòng
        public String lastMessage;
        @ServerTimestamp
        public Date lastMessageTime;

        public ChatRoom() {}
    }

    /** Một tin nhắn trong phòng. */
    public static class Message {
        public String messageId;
        public int senderId;                            // liên kết users.userId (Room)
        public String senderName;
        public String content;
        @ServerTimestamp
        public Date timestamp;                          // server tự điền giờ khi gửi

        public Message() {}
    }

    // =====================================================================
    // 2. CÁC HÀM GHI DỮ LIỆU
    // =====================================================================

    private static FirebaseFirestore fs() {
        return FirebaseFirestore.getInstance();
    }

    /** Mã phòng chat suy ra trực tiếp từ mã đơn, khỏi phải lưu thêm ở Room. */
    public static String roomId(int bookingId) {
        return "booking_" + bookingId;
    }

    /** Tạo phòng chat. Gọi ngay sau khi tạo đơn (db.createBooking) thành công. */
    public static Task<Void> createRoom(int bookingId, int sanId, int creatorUserId) {
        ChatRoom room = new ChatRoom();
        room.chatId = roomId(bookingId);
        room.bookingId = bookingId;
        room.sanId = sanId;
        room.memberIds.add(creatorUserId);
        room.lastMessage = "";
        return fs().collection(ROOMS).document(room.chatId).set(room);
    }

    /** Thêm người vào phòng (khi bạn bè tham gia qua lời mời). Thêm trùng thì tự bỏ qua. */
    public static Task<Void> addMember(int bookingId, int userId) {
        return fs().collection(ROOMS).document(roomId(bookingId))
                .update("memberIds", FieldValue.arrayUnion(userId));
    }

    /** Gửi tin nhắn + cập nhật lastMessage của phòng (làm cùng lúc, hoặc cùng thành công, hoặc cùng thất bại). */
    public static Task<Void> sendMessage(int bookingId, int senderId, String senderName, String content) {
        DocumentReference roomRef = fs().collection(ROOMS).document(roomId(bookingId));
        DocumentReference msgRef = roomRef.collection(MESSAGES).document();

        Message m = new Message();
        m.messageId = msgRef.getId();
        m.senderId = senderId;
        m.senderName = senderName;
        m.content = content;

        Map<String, Object> roomUpdate = new HashMap<>();
        roomUpdate.put("lastMessage", content);
        roomUpdate.put("lastMessageTime", FieldValue.serverTimestamp());

        WriteBatch batch = fs().batch();
        batch.set(msgRef, m);
        batch.update(roomRef, roomUpdate);
        return batch.commit();
    }

    // =====================================================================
    // 3. CÁC HÀM ĐỌC REALTIME (nhớ gọi registration.remove() trong onDestroy/onStop)
    // =====================================================================

    public interface MessagesListener {
        void onMessages(List<Message> messages);
    }

    public interface RoomsListener {
        void onRooms(List<ChatRoom> rooms);
    }

    /** Lắng nghe tin nhắn của 1 phòng, cũ đến mới. Có tin mới là callback chạy lại. */
    public static ListenerRegistration listenMessages(int bookingId, MessagesListener listener) {
        return fs().collection(ROOMS).document(roomId(bookingId)).collection(MESSAGES)
                .orderBy("timestamp")
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    List<Message> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Message m = d.toObject(Message.class);
                        if (m != null) list.add(m);
                    }
                    listener.onMessages(list);
                });
    }

    /** Lắng nghe danh sách phòng chat mà user này là thành viên (màn hình danh sách chat). */
    public static ListenerRegistration listenMyRooms(int userId, RoomsListener listener) {
        return fs().collection(ROOMS).whereArrayContains("memberIds", userId)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    List<ChatRoom> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        ChatRoom r = d.toObject(ChatRoom.class);
                        if (r != null) list.add(r);
                    }
                    // Phòng có tin mới nhất lên đầu (sắp ở máy, đỡ phải tạo index trên Firestore)
                    Collections.sort(list, (a, b) -> {
                        if (a.lastMessageTime == null) return -1;
                        if (b.lastMessageTime == null) return 1;
                        return b.lastMessageTime.compareTo(a.lastMessageTime);
                    });
                    listener.onRooms(list);
                });
    }
}