# CourtMate — Guidebook ôn tập

Tài liệu này giải thích các phần cần nắm cho buổi trình bày: màn hình chính, Profile, lưu dữ liệu, Room, đồng bộ và định vị/bản đồ. Nội dung mô tả code hiện tại trong dự án, không phải kiến trúc Android chung chung.

## 1. Bản đồ kiến trúc trong một phút

```text
XML layout
   ↓ hiển thị View và gán ID
Fragment / Activity
   ↓ xử lý click, lifecycle, cấp dữ liệu cho View
Repository / Store
   ├── Room (SQLite cục bộ)
   ├── SharedPreferences (dữ liệu nhỏ theo thiết bị/tài khoản)
   └── Firebase Auth / Firestore (tài khoản hoặc một số dữ liệu cloud)
```

Ba điều không nên nhầm:

1. **Room không phải Firebase.** Room là database trên thiết bị; dữ liệu Room không tự đồng bộ giữa các máy.
2. **SharedPreferences không phải Room.** Đây là kho key-value phù hợp cho thông tin nhỏ như tên hiển thị, danh sách lựa chọn hay cờ trạng thái.
3. **Có lớp tên Repository không có nghĩa là dữ liệu đã lên cloud.** Cần lần tiếp tới code thực sự ghi Firestore hoặc gọi dịch vụ mạng.

## 2. Điều hướng và màn hình chính

### Các file nên mở

| File | Vai trò |
|---|---|
| [activity_main.xml](../app/src/main/res/layout/activity_main.xml) | Khung chứa `NavHostFragment` và thanh điều hướng dưới. |
| [MainActivity.java](../app/src/main/java/com/example/courtmate/ui/main/MainActivity.java) | Thiết lập bốn nút điều hướng, xử lý trạng thái tab và intent mở màn Kèo. |
| [main_nav_graph.xml](../app/src/main/res/navigation/main_nav_graph.xml) | Khai báo Home, Play, Chat, Profile; Home là điểm bắt đầu. |
| [fragment_home.xml](../app/src/main/res/layout/fragment_home.xml) | Bố cục giao diện trang chủ. |
| [HomeFragment.java](../app/src/main/java/com/example/courtmate/ui/home/HomeFragment.java) | Gắn sự kiện vào các View và chuẩn bị dữ liệu lời chào. |
| [BannerAdapter.java](../app/src/main/java/com/example/courtmate/ui/home/BannerAdapter.java) | Dựng nội dung ba banner cho `ViewPager2` bằng Java. |

### Luồng khi mở Home

1. `MainActivity` đặt `activity_main.xml` làm nội dung.
2. `NavHostFragment` đọc `main_nav_graph.xml`, tạo `HomeFragment`.
3. `HomeFragment` dùng constructor `super(R.layout.fragment_home)` để chọn layout.
4. Trong `onViewCreated()`, Fragment lấy View bằng ID, thiết lập nội dung và click listener.
5. Các click sẽ dẫn tới chức năng tương ứng:
   - chuông: `NotificationsActivity`;
   - avatar: `profileFragment`;
   - Explore và banner: `playFragment`, tất cả môn;
   - các thẻ Football/Badminton/Pickleball/Volleyball: mở Play và truyền mã môn trong `Bundle`;
   - thẻ AI: `AiChatActivity`.

Lời chào lấy tên từ `ProfileStore`; nếu chưa có tên đã lưu, dùng display name của Firebase Auth, rồi mới dùng tên mặc định. Code lấy từ cuối cùng trong tên đầy đủ làm tên gọi.

**XML và Java liên hệ với nhau bằng ID.** Ví dụ XML khai báo `@+id/cardFootball`; Fragment tìm nó bằng `findViewById(R.id.cardFootball)` rồi đặt `setOnClickListener`.

Banner không dùng layout item XML riêng: `BannerAdapter` tạo `MaterialCardView`, `FrameLayout` và `TextView` trực tiếp bằng Java. Nội dung chữ lấy từ string resources.

## 3. Profile và chỉnh sửa hồ sơ

### File giao diện và xử lý

| File | Vai trò |
|---|---|
| [fragment_profile_new.xml](../app/src/main/res/layout/fragment_profile_new.xml) | Bố cục Profile: thẻ người dùng, thống kê, menu. |
| [item_profile_stat.xml](../app/src/main/res/layout/item_profile_stat.xml) | Một thẻ số liệu, được include ba lần. |
| [item_profile_row.xml](../app/src/main/res/layout/item_profile_row.xml) | Một dòng menu có icon, nhãn và chevron. |
| [ProfileFragment.java](../app/src/main/java/com/example/courtmate/ui/profile/ProfileFragment.java) | Đổ dữ liệu vào header/statistics, gắn menu và làm mới khi quay lại. |
| [activity_edit_profile.xml](../app/src/main/res/layout/activity_edit_profile.xml) | Bố cục form sửa hồ sơ. |
| [EditProfileActivity.java](../app/src/main/java/com/example/courtmate/ui/profile/EditProfileActivity.java) | Đọc giá trị ban đầu, kiểm tra và lưu form. |
| [ProfileStore.java](../app/src/main/java/com/example/courtmate/ui/profile/ProfileStore.java) | API đọc/ghi profile qua SharedPreferences. |

### Profile làm gì?

- Header đọc Firebase Auth để hiện nhà cung cấp đăng nhập như Google/Facebook.
- `updateStats()` lấy ba số liệu từ ba nguồn khác nhau:
  - **Clubs:** `ClubManager` đếm danh sách CLB đã tham gia trong SharedPreferences.
  - **Rating:** `RatingStore` tính trung bình từ danh sách điểm đã lưu trong SharedPreferences.
  - **Matches:** `JoinedMatchRepository` lấy user nội bộ rồi đếm các trận có trạng thái `JOINED` trong Room.
- Menu mở trang đặt sân, cài đặt, thông báo, trợ giúp hoặc đăng xuất.
- `onResume()` tải lại tên và thống kê sau khi người dùng quay về từ màn khác.
- Nhấn avatar mở `EditProfileActivity`.

### Sửa hồ sơ lưu ở đâu?

`EditProfileActivity` lấy tên, phone, location và sports từ `ProfileStore`. Email lấy từ Firebase Auth và được khóa không cho sửa. Nút Save kiểm tra tên không rỗng rồi gọi `ProfileStore.save()`.

`ProfileStore` dùng SharedPreferences tên `ProfilePrefs`. Key có dạng:

```text
<Firebase UID hoặc guest>:<field>
```

Các field gồm `full_name`, `phone`, `location`, `sports`. Danh sách môn được đổi thành chuỗi key phân tách bằng dấu phẩy rồi lưu. Khi đăng nhập tài khoản khác, UID khác nên dữ liệu không đè lên profile tài khoản trước.

**Điểm cần nói rõ:** tên/phone/location/sports ở màn Edit Profile hiện được lưu cục bộ bằng SharedPreferences, không cập nhật Firebase Auth user profile hay Firestore. Đổi ảnh đại diện hiện mới báo “coming soon”.

## 4. Dữ liệu cục bộ và dữ liệu cloud

| Dữ liệu | Nơi lưu hiện tại | Có tự đồng bộ giữa máy không? |
|---|---|---|
| Thông tin profile chỉnh sửa | `ProfileStore` → SharedPreferences | Không |
| CLB đã tham gia | `ClubManager` → SharedPreferences | Không |
| Điểm đánh giá | `RatingStore` → SharedPreferences | Không; phản hồi đánh giá còn được gửi lên Firestore |
| Thông báo trong app | `NotificationStore` → SharedPreferences JSON | Không |
| Booking, người tham gia, slot, joined matches | Room / SQLite | Không tự đồng bộ |
| Danh tính tài khoản | Firebase Auth | Có theo tài khoản Firebase |
| Chat messages/chat groups | Firestore | Có qua Firebase |

Vì vậy trong dự án có nhiều kiểu persistence. Muốn biết dữ liệu nào sync, hãy tìm tới **đoạn ghi cụ thể**: `SharedPreferences.Editor`, Room DAO, `FirebaseFirestore.collection(...)`, hoặc Worker.

## 5. RoomDatabase: Entity → DAO → Database → Repository

Các lớp Room được gom làm lớp lồng nhau trong [AppDatabase.java](../app/src/main/java/com/example/courtmate/db/AppDatabase.java), không tách thành một file cho từng Entity/DAO.

### Khái niệm

- **Entity:** định nghĩa bảng và cột; `@Entity` đánh dấu class, `@PrimaryKey` đánh dấu khóa chính.
- **DAO:** định nghĩa lệnh truy vấn/ghi; Room sinh implementation từ `@Query`, `@Insert`, v.v.
- **Database:** `@Database` liệt kê Entity, version, cung cấp DAO.
- **Repository:** phối hợp các thao tác dữ liệu để UI không phải tự viết SQL.
- **LiveData:** phát dữ liệu mới cho observer khi Room phát hiện bảng liên quan thay đổi.

### Những bảng chính

| Entity | Ý nghĩa |
|---|---|
| `User` | Người dùng nội bộ của app; liên kết với Firebase UID hoặc guest key. |
| `SanField` | Sân/địa điểm và tọa độ, giá, giờ hoạt động. |
| `TimeSlot` | Khung giờ của một sân; foreign key trỏ về `SanField`. |
| `Booking` | Thông tin booking, chủ booking, trạng thái, giá, tọa độ và cờ sync. |
| `BookingSlot` | Bảng nối booking với một hay nhiều slot. |
| `BookingParticipant` | Bảng nối user với booking, có trạng thái tham gia/thanh toán. |
| `JoinedMatch` | Trận người dùng đã tham gia hoặc rời; có `userId`, `matchId`, trạng thái. |
| `MigrationMarker` | Đánh dấu đã chuyển dữ liệu cũ để không nhập lặp. |
| `AiConversation`, `AiChatMessage` | Lịch sử hội thoại AI lưu cục bộ. |

Room khai báo foreign key/index để ràng buộc quan hệ và tăng hiệu quả truy vấn. Ví dụ `BookingSlot` nối booking với slot; xóa booking sẽ xóa slot nối tương ứng theo cascade.

### DAO đáng chú ý

- `BookingDao.observeMyBookings(userId)` trả `LiveData<List<Booking>>`, lọc booking qua bảng `booking_participants`.
- `BookingDao.getPendingSyncBookings()` lấy booking còn trạng thái chờ.
- `JoinedMatchDao.countJoinedMatches(userId)` dùng cho số liệu trên Profile.
- Các DAO khác xử lý users, sân, time slots, participant, migration marker và lịch sử AI.

### Khởi tạo và migration

`AppDatabase` là singleton, database tên `san_booking.db`, hiện version 10. `getInstance()` dùng `Room.databaseBuilder(...)` và đăng ký migration từ 1→2 đến 9→10. Khi schema đổi, cần tăng version và cung cấp migration để giữ dữ liệu cũ; không nên tùy tiện xóa app/database để né lỗi migration.

`databaseWriteExecutor` là pool 4 thread dành cho tác vụ Room. `seedCallback` khởi tạo dữ liệu sân mẫu khi database mới được tạo và bảng sân còn trống.

## 6. Repository và luồng booking/join match

### Tạo booking

Luồng màn hình hiện tại:

```text
BookCourtActivity → ReviewBookingActivity → PayAtCourtActivity
  → BookingRepository.createDirectCourtBooking()
  → db.runInTransaction(...)
  → Booking + BookingParticipant
  → callback về main thread
  → enqueue SyncWorker
```

`BookingRepository.createBookingWithSlots()` là một đường ghi khác: kiểm tra slot đã được đặt rồi ghi `Booking`, `BookingSlot` và `BookingParticipant` trong transaction. Màn hình hiện tại chưa gọi đường slot-based này. Transaction gom nhiều thay đổi thành một thao tác logic: nếu một phần lỗi, không để booking chỉ được lưu một nửa. `observeMyBookings()` trả LiveData để danh sách trên [MyBookingsActivity.java](../app/src/main/java/com/example/courtmate/ui/play/MyBookingsActivity.java) được cập nhật theo Room.

### User nội bộ

`UserRepository.getOrCreateUserForSession()` chuyển Firebase user hoặc guest hiện tại thành `userId` nội bộ trong Room. Các bảng booking/join dùng `userId` này làm khóa liên kết.

### Tham gia trận

`JoinedMatchRepository` lấy `userId`, rồi insert/update `JoinedMatch` trong Room. Profile đọc số trận qua DAO này. Luồng joined match hiện là cục bộ; không thấy nó enqueue đồng bộ lên Firestore.

## 7. Đồng bộ WorkManager và Firebase: giới hạn hiện tại

`BookingRepository` enqueue `SyncWorker` sau khi tạo booking. Worker yêu cầu có mạng, chạy nền, dùng exponential backoff khi retry.

Trong code hiện tại, `SyncWorker`:

1. Đọc các booking còn `PENDING_SYNC`.
2. Nếu phòng chat đang chờ, gọi `ChatRepository.createRoom(...)`.
3. Cập nhật các cờ sync trên booking Room.

`ChatRepository` ghi `chat_groups` và `messages` lên Firestore. **Worker này không upload toàn bộ booking record lên Firestore**; tên `syncStatus` có thể khiến người đọc tưởng booking đã được đồng bộ cloud đầy đủ, nhưng cần xem chính xác thao tác trong Worker.

Ngoài ra, `RatingStore` ghi phản hồi vào collection `feedbacks`. Đây là một luồng Firestore riêng, không phải Room sync.

### Room và Firestore khác nhau ở đâu?

| Khía cạnh | Room | Cloud Firestore |
|---|---|---|
| Vị trí | Database SQLite nằm trên thiết bị. | Database cloud của Firebase, truy cập qua mạng. |
| Mô hình dữ liệu | Quan hệ: bảng, cột, kiểu dữ liệu, khóa chính/ngoại. | NoSQL: collection chứa document; document chứa field và có thể có subcollection. |
| Truy vấn | DAO chạy query SQL; có thể JOIN các bảng đã thiết kế quan hệ. | Query theo field trong document/collection; không có JOIN hay foreign key như SQL. |
| Khóa/quan hệ | Có thể enforce bằng foreign key và transaction. | App tự quản lý liên kết ID giữa document; transaction/batch phải được gọi rõ ràng. |
| Cách nhận kết quả | DAO đồng bộ trên background thread hoặc `LiveData` quan sát thay đổi local. | API bất đồng bộ trả `Task`, hoặc `addSnapshotListener` để nghe thay đổi remote. |
| Khi offline | Dữ liệu Room vẫn đọc/ghi trực tiếp trên thiết bị. | Firestore SDK có thể có offline cache, nhưng điều đó không tự đồng bộ với Room của app. |
| Schema | Entity và migration định nghĩa cấu trúc; đổi schema cần migration/version. | Document linh hoạt hơn, nhưng app vẫn phải thống nhất tên field, kiểu dữ liệu và quy tắc bảo mật. |

Hai hệ thống có thể cùng tồn tại, nhưng không tự biết về nhau. Việc ghi một row vào Room **không** tự tạo document Firestore; việc Firestore nhận document **không** tự cập nhật Room.

### Nhìn vào code CourtMate

- Booking, time slot, participant và joined match được thiết kế thành các bảng quan hệ trong [AppDatabase.java](../app/src/main/java/com/example/courtmate/db/AppDatabase.java).
- [BookingRepository.java](../app/src/main/java/com/example/courtmate/repository/BookingRepository.java) ghi booking vào Room bằng transaction; [MyBookingsActivity.java](../app/src/main/java/com/example/courtmate/ui/play/MyBookingsActivity.java) quan sát dữ liệu Room.
- [ChatRepository.java](../app/src/main/java/com/example/courtmate/repository/ChatRepository.java) dùng Firestore cho `chat_groups/{roomId}/messages`. `listenForMessages()` nghe snapshot; `sendMessage()` ghi message rồi cập nhật last message của room.
- [SyncWorker.java](../app/src/main/java/com/example/courtmate/sync/SyncWorker.java) là cầu nối có giới hạn: đọc booking pending, tạo chat room Firestore nếu cờ chat room đang pending, sau đó cập nhật cờ trong Room. Nó **không** serialize và upload đầy đủ các field booking như ngày, giờ, sân, giá, participants.
- [RatingStore.java](../app/src/main/java/com/example/courtmate/utils/RatingStore.java) lưu danh sách điểm cục bộ rồi gửi một bản feedback lên Firestore. Đây là thao tác ghi cloud riêng, không phải đồng bộ hai chiều với Room.
- [ProfileStore.java](../app/src/main/java/com/example/courtmate/ui/profile/ProfileStore.java) dùng SharedPreferences. Không có luồng Room/Firestore sync cho các field profile đang chỉnh ở màn Profile.

Do đó, mô tả sát nhất là: **CourtMate hiện dùng Room làm local storage cho các nghiệp vụ có cấu trúc, đồng thời dùng Firestore cho chat và một số dữ liệu cloud; chưa có cơ chế đồng bộ Room–Firestore tổng quát cho toàn bộ booking/profile/joined match.**

### Muốn đồng bộ Room ↔ Firestore đầy đủ cần thêm gì?

Một thiết kế đồng bộ thật sự thường phải giải quyết những việc sau:

1. **Chọn source of truth:** khi online/offline, dữ liệu local hay server là bản chuẩn?
2. **ID ổn định:** map local ID sang remote ID. `bookingId` của Room là số tự tăng trên từng thiết bị nên không nên mặc định nó duy nhất toàn hệ thống; nếu booking cần chia sẻ giữa nhiều máy, dùng UUID hoặc ID do server cấp.
3. **Outbox/pending state:** khi save local, ghi trạng thái pending và enqueue unique WorkManager job. Nếu app bị tắt hoặc mất mạng, job có thể chạy lại sau.
4. **Idempotency:** retry cùng một booking không được tạo nhiều document hoặc nhiều chat room trùng nhau. Dùng ID ổn định và thao tác upsert có chủ đích.
5. **Push và pull:** upload local changes lên Firestore; tải remote changes về rồi upsert vào Room. Chỉ push một chiều thì máy khác vẫn không nhận cập nhật.
6. **Xung đột:** nếu cùng booking được sửa trên hai thiết bị, phải chọn quy tắc như version, `updatedAt`, server timestamp hoặc yêu cầu người dùng giải quyết.
7. **Xóa và quyền truy cập:** xác định cách đồng bộ cancel/delete; kiểm tra Firebase Auth UID trong Firestore Security Rules, không tin client tự gửi `userId`.

Luồng mẫu cho một hệ thống local-first sẽ là:

```text
UI → Repository → Room transaction (ghi local + PENDING_SYNC)
                         ↓
                    WorkManager
                         ↓ mạng sẵn sàng
                    Firestore upsert
                         ↓ thành công
                    Room: SYNCED
                         ↑
Firestore listener/pull → Room upsert → LiveData → UI
```

Trong CourtMate hiện tại, phần `Firestore upsert` booking và phần pull Firestore về Room **chưa có** trong [SyncWorker.java](../app/src/main/java/com/example/courtmate/sync/SyncWorker.java). Sơ đồ trên là kiến trúc cần thêm nếu yêu cầu sản phẩm là booking phải xuất hiện đồng nhất trên nhiều thiết bị; không nên trình bày nó như tính năng đã hoàn thành.

## 8. Định vị, tìm sân gần đây và chỉ đường

### Giới thiệu module

Module dùng GPS của thiết bị để sắp xếp các sân `SanField` từ gần đến xa, hiển thị khoảng cách và mở chỉ đường tới sân được chọn. Nếu GPS không được cấp hoặc không khả dụng, màn hình tìm sân thử dùng khu vực đã lưu trong hồ sơ. Tính năng này được nối từ thẻ **Tìm sân gần đây** trên Home; màn hình đặt sân hiện có vẫn phụ trách chọn khung giờ và đặt sân.

### UC02 — Tìm sân gần đây theo vị trí

- **Tác nhân chính:** Người dùng.
- **Điểm bắt đầu:** Chọn **Tìm sân gần đây** ở Home.
- **Luồng chính:** App xin quyền vị trí nếu cần → lấy vị trí thiết bị → đọc danh sách sân từ Room → tính khoảng cách đường chim bay và sắp xếp gần nhất trước → hiển thị địa chỉ, giá, giờ mở cửa và khoảng cách theo mét/km. Người dùng có thể tìm theo tên, môn thể thao hoặc địa chỉ.
- **Chỉ đường:** Người dùng chọn một sân và bấm **Chỉ đường**. App truyền latitude/longitude của đúng `SanField` đã chọn sang `PathfindingActivity`; `GoogleMapsHelper` tạo URL có điểm đến đó để mở Google Maps.
- **Luồng thay thế:** Nếu người dùng từ chối quyền, Location Services tắt hoặc không lấy được GPS, app đọc khu vực lưu trong `ProfileStore` và lọc địa chỉ sân theo khu vực. Nếu không có sân khớp, app hiển thị tất cả sân, báo không có khoảng cách thay vì giả định một vị trí GPS.
- **Kết quả:** Danh sách sân phù hợp được hiển thị; khi có GPS, thứ tự là gần đến xa và khoảng cách được tính từ tọa độ thiết bị.

### Các hàm nghiệp vụ quan trọng

| Lớp / hàm | Vai trò trong luồng |
|---|---|
| `CourtFinderActivity.requestLocationOrFallback()` | Kiểm tra quyền; bắt đầu lấy vị trí hoặc chuyển sang khu vực hồ sơ. |
| `CourtFinderActivity.fetchCurrentLocation()` | Gọi `LocationUtils`, kiểm tra tọa độ nhận được và cập nhật trạng thái màn hình. |
| `CourtFinderActivity.useProfileAreaFallback()` | Bỏ tọa độ GPS và lấy khu vực người dùng đã lưu từ `ProfileStore`. |
| `CourtFinderActivity.renderCourts()` | Nhận dữ liệu sân, áp dụng sắp xếp GPS hoặc lọc khu vực, sau đó áp dụng tìm kiếm và vẽ danh sách. |
| `VenueRepository.observeAllFields()` | Quan sát các bản ghi sân trong Room để UI cập nhật theo dữ liệu. |
| `VenueRepository.sortFieldsByDistance()` | Sắp xếp sân theo khoảng cách GPS; sân thiếu tọa độ hợp lệ được đẩy xuống cuối. |
| `VenueRepository.distanceKm()` / `LocationUtils.calculateDistance()` | Tính khoảng cách Haversine theo km giữa hai cặp tọa độ. Đây là khoảng cách đường chim bay, không phải quãng đường lái xe. |
| `VenueRepository.filterFieldsByArea()` | So khớp địa chỉ với khu vực hồ sơ; chuẩn hóa chữ để không phân biệt dấu tiếng Việt. |
| `CourtFinderActivity.formatDistance()` | Hiển thị khoảng cách dưới 1 km theo mét, các khoảng cách còn lại theo km. |
| `CourtFinderActivity.openDirections()` | Gửi tọa độ đích và tên sân đã chọn sang `PathfindingActivity`. |
| `LocationUtils.getCurrentLocation()` | Kiểm tra Location Services và quyền; dùng vị trí gần đây còn mới hoặc yêu cầu Fused Location Provider lấy vị trí. Kết quả trả qua callback; nếu không lấy được thì trả `null`. |
| `CourtDataQueryHelper.queryDatabaseForUserPrompt(..., currentLocation)` | Dùng GPS để sắp xếp sân trong ngữ cảnh trả lời AI; nếu không có GPS thì thử dùng khu vực hồ sơ. |
| `GoogleMapsHelper.directionsUri()` | Tạo URL Google Maps với tọa độ đích; app không truyền origin cố định. |

### Phân biệt các loại khoảng cách

- **Sân đặt gần đây (UC02):** dùng tọa độ GPS và Haversine trong `VenueRepository`; không gọi GraphHopper.
- **Kèo:** `MatchFragment` dùng GPS để sắp xếp gần/xa theo khoảng cách đường chim bay; `MatchAdapter` có thể gọi `RouteHelper.getDistanceAsync()` để hiện khoảng cách đường đi.
- **Câu lạc bộ:** `ClubAdapter` tính khoảng cách đường chim bay bằng `LocationUtils.calculateDistance()`.
- **GraphHopper:** `RouteHelper` gọi API bất đồng bộ, cache tối đa 200 kết quả và gộp các request trùng đang chạy. Đây là luồng khoảng cách đường đi riêng, không phải luồng tìm `SanField` gần đây.
- **Google Maps:** `GoogleMapsHelper` chỉ tạo URL có destination và `travelmode=driving`; không dùng Maps SDK hay Google Routes API trong app. Google Maps tự xử lý điểm xuất phát theo thiết bị/quyền của ứng dụng Maps.

Sơ đồ lớp cập nhật: [classdiagram_vitri_bando.puml](./diagrams/classdiagram_vitri_bando.puml) và [classdiagram_vitri_bando.png](./diagrams/classdiagram_vitri_bando.png). Activity/Fragment không nằm trong sơ đồ lớp theo phạm vi đã chọn; luồng màn hình được mô tả ở UC02 phía trên.

## 9. Kèo và Câu lạc bộ

### Giới thiệu chức năng

Module **Kèo và Câu lạc bộ** giúp người dùng khám phá các câu lạc bộ thể thao, xem các trận đấu/kèo, lọc theo môn thể thao và thông tin phù hợp, tham gia hoặc rời kèo, đồng thời xem các kèo gắn với từng câu lạc bộ. Người dùng cũng có thể tham gia hoặc rời câu lạc bộ và mở chat nhóm của câu lạc bộ.

Trong source hiện tại, danh sách CLB và kèo được tạo từ dữ liệu mẫu trong `Club.sampleClubs()`, `Match.getGlobalMatches()` và `Match.getMatchesForClub()`, chưa phải truy vấn từ backend. Trạng thái tham gia kèo được lưu trong Room theo người dùng; trạng thái tham gia CLB và trạng thái tham gia chat CLB được lưu trong SharedPreferences.

### Các hàm chức năng chính

**Lọc và tìm kiếm**

- `ClubsFragment.applyFilterAndSearch()` áp dụng tìm kiếm và bộ lọc cho danh sách CLB trước khi cập nhật giao diện.
- `MatchFragment.applyFilterAndSearch()` lọc kèo theo từ khóa, môn thể thao, thời gian và trình độ; đồng thời áp dụng cách sắp xếp đang chọn.
- Khi chọn sắp xếp theo khoảng cách, `MatchFragment` dùng GPS và khoảng cách Haversine; khi không có vị trí, danh sách vẫn hiển thị. Các lựa chọn khác có thể sắp xếp theo giá sân.

**Quản lý câu lạc bộ**

- `Club.sampleClubs()` trong [Club.java](../app/src/main/java/com/example/courtmate/model/Club.java) cung cấp danh sách CLB mẫu lưu trong bộ nhớ.
- `ClubManager.isJoined()`, `joinClub()` và `leaveClub()` trong [ClubManager.java](../app/src/main/java/com/example/courtmate/utils/ClubManager.java) đọc và cập nhật trạng thái tham gia CLB theo tài khoản hiện tại.
- `ClubManager.getAdjustedMemberCount()` tính số thành viên hiển thị bằng số gốc của CLB cộng phần chênh lệch do thao tác tham gia/rời trên thiết bị.
- `ClubChatManager.isJoined()`, `joinChat()` và `leaveChat()` trong [ClubChatManager.java](../app/src/main/java/com/example/courtmate/utils/ClubChatManager.java) lưu trạng thái tham gia chat CLB cục bộ. Việc lưu cờ này không đồng nghĩa với dữ liệu hội thoại; phần tin nhắn realtime thuộc module Chat.

**Dữ liệu kèo và giá**

- `Match.getGlobalMatches()` tạo danh sách kèo mẫu; `Match.getMatchesForClub(club)` tạo/lấy danh sách kèo mẫu tương ứng một CLB.
- `Match.syncJoinedState()` đồng bộ cờ tham gia trên đối tượng kèo với trạng thái đã lưu.
- `MatchPricing.calculateTotalCourtPrice()` tính tổng tiền thuê sân theo giá giờ và thời lượng.
- `MatchPricing.getShareCount()` ước lượng số người chia tiền, có tính trường hợp người đang xem đã tham gia kèo hay chưa.
- `MatchPricing.calculatePerPersonShare()` chia tiền thuê sân và làm tròn phần tiền mỗi người lên đơn vị 1.000 đồng.

**Tham gia hoặc rời kèo**

- `JoinedMatchRepository.joinMatch()` xác định user hiện tại, sau đó dùng transaction Room để tạo hoặc cập nhật bản ghi tham gia; nếu thành công, repository phát thông báo tham gia kèo.
- `JoinedMatchRepository.leaveMatch()` cập nhật trạng thái tham gia thành `LEFT` trong Room.
- `JoinedMatchRepository.isJoined()` kiểm tra user hiện tại đã tham gia kèo hay chưa.
- `JoinedMatchRepository.getActiveJoinedMatchIdsForUser()` lấy các ID kèo đang tham gia; hàm cũng xử lý chuyển dữ liệu tham gia cũ nếu cần.

Sơ đồ lớp: [classdiagram_keo_caulacbo.puml](./diagrams/classdiagram_keo_caulacbo.puml) và [classdiagram_keo_caulacbo.png](./diagrams/classdiagram_keo_caulacbo.png). Sơ đồ tập trung vào Model, Repository, Room và logic hỗ trợ; Fragment, Activity, Adapter và ViewHolder được loại khỏi sơ đồ.

## 10. Chat nhóm

### Giới thiệu chức năng

Module **Chat** cho phép người dùng đã đăng nhập mở phòng chat nhóm và trao đổi tin nhắn realtime. Danh sách phòng trong `ChatListFragment` hiện được tạo từ các câu lạc bộ mẫu mà người dùng đã tham gia; khi mở một phòng, `ChatRoomActivity` nhận ID phòng rồi theo dõi tin nhắn trên Firestore. Gửi tin nhắn sẽ tạo document mới trong collection của phòng.

Luồng tin nhắn nhóm dùng Firebase Cloud Firestore, khác với lịch sử hội thoại của Trợ lý AI vốn lưu trong Room và gọi Gemini. Trong code hiện tại, `ChatRoomActivity` tự đọc/ghi Firestore trực tiếp; `ChatRepository` có các hàm truy cập Firestore riêng nhưng màn hình chat hiện chưa gọi các hàm `listenForMessages()` hoặc `sendMessage()` của repository.

### Các hàm chức năng chính

**Danh sách phòng chat**

- `ChatListFragment.loadChatGroups()` duyệt `Club.sampleClubs()` và chỉ đưa những CLB mà `ClubManager.isJoined()` trả về đúng vào danh sách chat.
- `ChatListFragment.openGroup()` mở `ChatRoomActivity`, truyền ID và tên của phòng được chọn.
- `ChatGroup.sampleGroups()` trong [ChatGroup.java](../app/src/main/java/com/example/courtmate/model/ChatGroup.java) tạo danh sách mẫu, nhưng luồng hiện tại của `ChatListFragment` không sử dụng hàm này.

**Phòng chat realtime**

- `ChatRoomActivity.listenForMessages()` đăng ký Firestore snapshot listener trên `chat_groups/{groupId}/messages`, sắp xếp theo `createdAt` tăng dần rồi đưa dữ liệu vào adapter để hiển thị.
- `ChatRoomActivity.sendMessage()` bỏ qua nội dung rỗng, chặn gửi lặp trong lúc request đang chạy và ghi `senderId`, `senderName`, `text`, `createdAt` vào Firestore.
- `ChatRoomActivity.onDestroy()` gỡ `ListenerRegistration` khi đóng màn hình để ngừng nhận cập nhật.
- `ChatMessage` trong [ChatMessage.java](../app/src/main/java/com/example/courtmate/model/ChatMessage.java) là model ánh xạ document tin nhắn Firestore; các field public giúp Firestore chuyển document thành object.

**Truy cập Firestore**

- `ChatRepository.getMessagesReference(groupId)` tạo tham chiếu tới collection tin nhắn của phòng.
- `ChatRepository.listenForMessages()` cung cấp snapshot listener realtime, sắp xếp tin nhắn theo thời gian tăng dần.
- `ChatRepository.sendMessage()` ghi tin nhắn rồi cập nhật `lastMessage` và `lastMessageTime` trên document phòng. Lưu ý: màn hình hiện tại gửi trực tiếp bằng `ChatRoomActivity.sendMessage()`, nên không đi qua bước cập nhật metadata này của repository.
- `ChatRepository.roomId(bookingId)` tạo ID phòng booking theo dạng `booking_<id>`; `createRoom()` khởi tạo phòng booking và `addMember()` thêm ID thành viên. `SyncWorker` gọi `createRoom()` trong luồng booking.

Sơ đồ lớp: [classdiagram_chat.puml](./diagrams/classdiagram_chat.puml) và [classdiagram_chat.png](./diagrams/classdiagram_chat.png). Activity, Fragment và Adapter được giải thích ở trên nhưng không đưa vào sơ đồ lớp theo phạm vi đã chọn. Module AI Chat được tách riêng.

## 11. Trợ lý AI

### Giới thiệu chức năng

Module **Trợ lý AI** cho phép người dùng hỏi về cách sử dụng CourtMate, sân thể thao, giá/khu vực sân và kiến thức thể thao. Lịch sử hội thoại được lưu cục bộ trong Room. Khi có API key và kết nối mạng, ứng dụng gửi câu hỏi cùng ngữ cảnh liên quan đến Gemini; nếu không gọi được Gemini, ứng dụng tạo câu trả lời dự phòng bằng kiến thức offline và dữ liệu sân cục bộ khi phù hợp.

Trợ lý chỉ giải thích và hướng dẫn thao tác; code hiện tại không để AI tự tạo hoặc hủy booking. Đây là luồng riêng với chat nhóm: lịch sử AI nằm trong Room, còn tin nhắn nhóm nằm trên Firestore.

### Các hàm chức năng chính

**Quản lý hội thoại và gửi câu hỏi**

- `AiChatActivity.loadActiveConversation()` gọi repository lấy hội thoại mới nhất hoặc tạo hội thoại đầu tiên.
- `AiChatActivity.observeMessages()` quan sát `LiveData` tin nhắn Room, cập nhật danh sách hiển thị và cuộn tới tin mới nhất.
- `AiChatActivity.sendUserMessage()` kiểm tra nội dung, hiển thị trạng thái đang trả lời rồi chuyển câu hỏi cho repository.
- `AiChatActivity.clearHistory()` xóa tin nhắn và hội thoại hiện tại khỏi Room rồi tạo lại hội thoại mới.
- `AiChatRepository.getOrCreateActiveConversation()` lấy hội thoại gần nhất; nếu chưa có thì tạo hội thoại và lời chào ban đầu.
- `AiChatRepository.observeMessages()` chuyển entity Room thành model `AiChatMessage`, đồng thời giải mã danh sách quick prompt từ JSON.
- `AiChatRepository.sendMessage()` lưu câu hỏi người dùng trước, chuẩn bị ngữ cảnh, gọi Gemini và lưu câu trả lời. Với câu hỏi liên quan sân/vị trí/khoảng cách, hàm thử lấy GPS trước khi truy vấn dữ liệu.

**Lấy ngữ cảnh dữ liệu CourtMate**

- `CourtDataQueryHelper.queryDatabaseForUserPrompt()` lọc sân Room theo môn thể thao và mức giá. Nếu có GPS thì sắp xếp sân theo khoảng cách; nếu không thì thử dùng khu vực hồ sơ. Hàm cũng bổ sung dữ liệu CLB/kèo mẫu và thông tin sử dụng khung giờ khi câu hỏi liên quan lịch.
- Kết quả được gom vào `CourtDataQueryHelper.QueryResult` gồm danh sách sân, CLB, kèo và phần tóm tắt để đưa vào prompt.
- `AiChatMessage.isUser()` và `isTyping()` trong [AiChatMessage.java](../app/src/main/java/com/example/courtmate/model/AiChatMessage.java) giúp phân biệt tin nhắn người dùng, bot và trạng thái đang nhập.

**Gọi Gemini và trả lời offline**

- `GeminiApiClient.getApiKey()` ưu tiên key tùy chỉnh lưu trong SharedPreferences; nếu không có thì dùng cấu hình BuildConfig.
- `GeminiApiClient.generateResponse()` tạo request gửi prompt, lịch sử và ngữ cảnh đến Gemini.
- `GeminiApiClient.executeWithRetry()` chạy request bất đồng bộ và thử lại tối đa hai lần với lỗi mạng hoặc một số mã HTTP như 429, 500, 503.
- `LocalKnowledgeEngine.queryOfflineKnowledge()` trả lời offline cho một số luật chơi và hướng dẫn sử dụng.
- `LocalKnowledgeEngine.formatCourtSearchResult()` định dạng danh sách sân cục bộ thành câu trả lời khi có sân phù hợp.
- Khi Gemini lỗi, `AiChatRepository` gọi fallback offline rồi vẫn lưu câu trả lời vào Room.

Sơ đồ lớp: [classdiagram_ai.puml](./diagrams/classdiagram_ai.puml) và [classdiagram_ai.png](./diagrams/classdiagram_ai.png). Activity và Adapter được giải thích trong luồng trên nhưng không đưa vào sơ đồ lớp theo phạm vi đã chọn.

## 12. Đặt sân và quản lý lịch đặt

### Giới thiệu chức năng

Module **Đặt sân** cho phép người dùng chọn ngày, sân/khung sân và khung giờ, xem lại thông tin liên hệ và chi phí, xác nhận hình thức thanh toán tại sân, sau đó theo dõi hoặc hủy lịch đã tạo. Booking được lưu trong Room cùng người tạo và trạng thái tham gia; lịch sử đặt sân được quan sát lại từ Room để hiển thị danh sách sắp tới/đã qua. Sau xác nhận, app cũng đặt nhắc lịch trước giờ chơi.

### Các hàm chức năng chính

**Chọn ngày, sân và giờ chơi**

- `BookCourtActivity.renderDays()` dựng các ngày có thể chọn; `showMonthPicker()` cho phép chuyển tháng.
- `BookCourtActivity.renderCourts()` hiển thị các lựa chọn sân của màn hình đặt sân.
- `BookCourtActivity.renderSlots()` dựng danh sách khung giờ và cập nhật trạng thái chọn/bỏ chọn.
- `BookCourtActivity.updateSummary()` tính số giờ và tổng tiền theo lựa chọn hiện tại.
- `BookCourtActivity.openReviewScreen()` chuyển sân, địa chỉ, ngày, giờ, giá, thông tin tọa độ và thời điểm bắt đầu sang `ReviewBookingActivity`.

**Rà soát và xác nhận**

- `ReviewBookingActivity` hiển thị lại sân, ngày, khung giờ, số giờ, giá và thông tin liên hệ; `showEditContactDialog()` cho phép sửa tên/số điện thoại liên hệ.
- Nút tiếp tục chuyển thông tin sang `PayAtCourtActivity`. Luồng hiện tại là thanh toán tại sân, không phải tích hợp cổng thanh toán online.
- Trong call path của màn hình hiện tại, `PayAtCourtActivity` gọi `BookingRepository.createDirectCourtBooking()`. Hàm này tạo Booking và BookingParticipant trong transaction Room, sau đó ghi thông báo xác nhận, enqueue `SyncWorker` và trả kết quả về main thread.

**Dữ liệu booking và danh sách lịch**

- `UserRepository.getOrCreateUserForSession()` ánh xạ phiên Firebase/guest thành `userId` nội bộ dùng trong các bảng Room.
- `BookingRepository.createBookingWithSlots()` là luồng repository khác: kiểm tra sân và slot, kiểm tra slot đã được đặt, tính tổng tiền/chia tiền, rồi ghi Booking, BookingSlot và BookingParticipant trong một transaction. Tuy nhiên, màn hình `BookCourtActivity → ReviewBookingActivity → PayAtCourtActivity` hiện chưa gọi hàm slot-based này; nó dùng nhánh `createDirectCourtBooking()`.
- `MyBookingsActivity.setupDataObservation()` quan sát booking và kèo đã tham gia qua LiveData; `filterAndSetItems()` phân loại lịch sắp tới/đã qua rồi dựng các `BookingItem` để hiển thị.
- `BookingRepository.cancelBooking(bookingId, userId, callback)` cập nhật trạng thái hủy và hoàn trạng thái thanh toán của participant trong transaction. Khi thành công, `CancelBookingActivity` hủy reminder và thêm thông báo hủy.
- `MatchReminderScheduler.scheduleReminders()` tạo nhắc trước giờ chơi 2 tiếng, 1 tiếng và 30 phút; `cancelReminders()` gỡ các nhắc của booking khi hủy.

**Lưu ý đúng theo source:** chưa thấy `CancelPolicy`, `ThreeHourCancelPolicy` hoặc kiểm tra giới hạn hủy trước 3 tiếng trong luồng hủy hiện tại. Booking được lưu trong Room; `SyncWorker` không upload toàn bộ booking lên Firestore mà chỉ xử lý đồng bộ hạn chế như đã giải thích ở mục 7.

Sơ đồ lớp: [classdiagram_datsan.puml](./diagrams/classdiagram_datsan.puml) và [classdiagram_datsan.png](./diagrams/classdiagram_datsan.png). Activity và màn hình được trình bày ở trên; sơ đồ tập trung vào repository, Room, model và logic hỗ trợ.

## 13. Hồ sơ, thông báo và cài đặt

### Giới thiệu chức năng

Module này gom các thao tác cá nhân sau đăng nhập: xem và sửa thông tin hồ sơ, xem thông báo trong ứng dụng, gửi đánh giá/góp ý, chọn ngôn ngữ và giao diện, cũng như cấu hình một số loại thông báo. Hồ sơ, lịch sử thông báo, điểm đánh giá và lựa chọn cài đặt chủ yếu được lưu cục bộ bằng `SharedPreferences`; danh tính người dùng lấy từ Firebase Auth. Lịch nhắc lịch chơi được tạo riêng bằng `AlarmManager` và phát qua `MatchReminderReceiver`.

### Các hàm chức năng chính

**Hồ sơ**

- `ProfileFragment.applyStoredName()` nạp tên đã lưu, dùng display name hoặc email từ Firebase Auth làm giá trị dự phòng.
- `ProfileFragment.updateStats()` tổng hợp số CLB đã tham gia, điểm đánh giá trung bình và số kèo đã tham gia từ các Store/Repository tương ứng.
- `EditProfileActivity.save()` kiểm tra tên không rỗng rồi gọi `ProfileStore.save()` để lưu tên, số điện thoại, khu vực và môn thể thao yêu thích.
- `ProfileStore.getFullName()`, `getPhone()`, `getLocation()` và `getSports()` đọc các trường hồ sơ; `save()` ghi chúng thành các key theo UID Firebase (hoặc `guest`). Danh sách môn thể thao được lưu bằng các key do `Sport` định nghĩa.

**Thông báo và nhắc lịch**

- `NotificationStore.addAndNotify()` tạo `AppNotification`, thêm vào đầu lịch sử JSON trong SharedPreferences rồi hiển thị thông báo hệ thống.
- `NotificationStore.getByCategory()` lọc thông báo theo danh mục; `NotificationsActivity.refreshList()` dùng kết quả để cập nhật danh sách khi mở trang hoặc đổi tab.
- `NotificationStore.markAsRead()` cập nhật trạng thái đã đọc. `getLocalizedMessage()` và `formatRelativeTime()` hỗ trợ hiển thị nội dung và thời gian tương đối.
- `MatchReminderScheduler.scheduleReminders()` đặt nhắc trước giờ chơi 2 tiếng, 1 tiếng và 30 phút; `cancelReminders()` hủy các alarm theo booking.
- `MatchReminderReceiver.onReceive()` nhận alarm, dựng thông báo hệ thống và thêm nội dung nhắc lịch vào lịch sử trong app.

**Cài đặt và góp ý**

- `LocaleHelper.getLanguage()` / `setLanguage()` đọc và lưu ngôn ngữ; `onAttach()` áp dụng locale cho Context.
- `ThemeHelper.getMode()` / `setMode()` đọc và lưu chế độ sáng/tối/theo hệ thống; `applySaved()` áp dụng chế độ đã lưu.
- `SettingsActivity` ghi các công tắc thông báo vào `SettingsPrefs`. Hiện `MatchReminderScheduler` chưa đọc công tắc nhắc lịch; các cờ thông báo sân mới và thông báo CLB cũng mới được lưu, chưa thấy luồng phát tương ứng.
- `RatingStore.getFormattedAverageRating()` tính điểm trung bình để Profile hiển thị. `submitRatingAndFeedback()` lưu điểm trên thiết bị, đánh dấu mục tiêu đã được đánh giá nếu có ID, thử gửi góp ý lên Firestore và tạo thông báo cảm ơn. Lỗi khi gửi Firestore hiện bị bỏ qua trong lớp này.

**Lưu ý về dữ liệu:** thông tin hồ sơ và lịch sử thông báo không tự đồng bộ giữa thiết bị. Code hiện không có `SettingsStore` riêng; `SettingsActivity` ghi trực tiếp các tùy chọn thông báo, còn `LocaleHelper` và `ThemeHelper` quản lý ngôn ngữ/giao diện.

Sơ đồ lớp: [classdiagram_profile_notifications.puml](./diagrams/classdiagram_profile_notifications.puml) và [classdiagram_profile_notifications.png](./diagrams/classdiagram_profile_notifications.png). Sơ đồ tập trung vào Model, Store, helper và luồng nhắc lịch; Activity, Fragment và Adapter được giải thích ở trên nhưng không đưa vào sơ đồ.

## 14. Room Database

### Giới thiệu chức năng

Module **Room Database** là lớp lưu trữ dữ liệu quan hệ cục bộ của CourtMate. `AppDatabase` khai báo 10 Entity, cung cấp các DAO để đọc/ghi và quản lý nâng cấp schema bằng migration. Room giữ booking, sân, khung giờ, người tham gia, kèo đã tham gia và lịch sử hội thoại AI trên thiết bị; Room không tự đồng bộ các bảng này lên Firestore.

### Các hàm chức năng chính

- [`AppDatabase.getInstance()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) tạo và trả về database singleton `san_booking.db`; schema hiện ở version 10 và đăng ký migration từ các version cũ.
- [`databaseWriteExecutor`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) là executor 4 thread để chạy các thao tác ghi/đọc Room ngoài main thread.
- [`FieldDao.observeAll()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) cung cấp danh sách sân dạng LiveData để UI nhận thay đổi từ Room.
- [`BookingDao.observeMyBookings()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) truy vấn booking của người dùng qua `booking_participants` và chỉ lấy participant đang ở trạng thái `JOINED`.
- [`BookingDao.getSlotUsage()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) tổng hợp số participant theo slot/ngày/sân để phần nghiệp vụ kiểm tra tình trạng khung giờ.
- [`ParticipantDao.pay()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) cập nhật trạng thái thanh toán; `refundAll()` đánh dấu hoàn tiền cho participant đã thanh toán khi booking bị hủy.
- [`JoinedMatchDao.countJoinedMatches()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) đếm các kèo có trạng thái `JOINED`; [`AiChatMessageDao.observeMessages()`](../app/src/main/java/com/example/courtmate/db/AppDatabase.java) phát lịch sử tin nhắn AI theo hội thoại.
- `seedCallback` thêm dữ liệu sân và khung giờ mẫu khi database mới được tạo và bảng sân còn trống.

### Khóa chính, khóa ngoại và lực lượng quan hệ

Trong sơ đồ, **PK** là khóa chính, **FK** là khóa ngoại, **UQ** là unique index. `1 → N` nghĩa là một bản ghi cha có thể liên kết với nhiều bản ghi con; `0..1` nghĩa là liên kết cha có thể không có.

| Quan hệ | Lực lượng | Cách triển khai |
|---|---:|---|
| `User` → `Booking` | 1 → N | `Booking.userId` là FK bắt buộc; xóa User thì Booking bị cascade. |
| `SanField` → `TimeSlot` | 1 → N | `TimeSlot.sanId` là FK; xóa sân thì các slot cascade. |
| `SanField` → `Booking` | 1 → 0..N | `Booking.sanId` là FK nullable; xóa sân thì FK được đặt `NULL`. |
| `Booking` ↔ `TimeSlot` | N ↔ N | Bảng nối `BookingSlot`; PK ghép `(bookingId, slotId)`, cả hai cột cũng là FK. |
| `Booking` ↔ `User` | N ↔ N | Bảng nối `BookingParticipant`; PK tự tăng `id`, đồng thời có unique `(bookingId, userId)` để không tạo trùng cặp. |
| `User` → `JoinedMatch` | 1 → N | `JoinedMatch.userId` là FK; `matchId` chỉ là mã tham chiếu, không phải FK Room. |
| `AiConversation` → `AiChatMessage` | 1 → N | `AiChatMessage.conversationId` là FK; xóa hội thoại thì tin nhắn cascade. |

Schema hiện tại **không có quan hệ 1–1**. Bảng `MigrationMarker` độc lập, dùng `markerKey` làm PK. `SlotUsage` là kiểu projection nhận kết quả truy vấn, không phải Entity/bảng trong `@Database`.

Các PK chính: `userId`, `sanId`, `slotId`, `bookingId`, `id` của participant/joined match, `conversationId`, `messageId` đều tự tăng; riêng `BookingSlot` dùng PK ghép và `MigrationMarker` dùng PK chuỗi `markerKey`. Ngoài ra, `User` có unique index trên `phone`, `firebaseUid`, `guestKey`; `Booking` có unique `inviteCode` và `(legacyBookingId, userId)`.

Sơ đồ lớp: [classdiagram_room_database.puml](./diagrams/classdiagram_room_database.puml) và [classdiagram_room_database.png](./diagrams/classdiagram_room_database.png). Sơ đồ đánh dấu PK/FK/UQ ngay trên từng Entity và ghi multiplicity trên các quan hệ.

## 15. Cách tự lần theo một chức năng

Khi được hỏi “nút này hoạt động thế nào?”, lần theo bốn điểm:

1. **XML:** tìm ID của nút trong layout.
2. **View binding:** tìm `findViewById(R.id...)` trong Fragment/Activity.
3. **Event:** tìm `setOnClickListener`.
4. **Dữ liệu:** lần theo Repository/Store đến Room, SharedPreferences hoặc Firebase.

Ví dụ Profile → My bookings:

```text
fragment_profile_new.xml: rowBookings
  → ProfileFragment.bindMenu()
  → Intent(MyBookingsActivity)
  → UserRepository lấy userId
  → BookingRepository / JoinedMatchRepository
  → DAO Room + LiveData
  → BookingAdapter hiển thị
```

Ví dụ sửa tên:

```text
activity_edit_profile.xml: fieldName, btnSave
  → EditProfileActivity
  → ProfileStore.save(...)
  → SharedPreferences theo UID
  → ProfileFragment.onResume() đọc lại tên
```

## 16. Câu hỏi mẫu và câu trả lời ngắn

**Room khác SharedPreferences thế nào?**  
Room là SQLite có schema, bảng, quan hệ, DAO và truy vấn; phù hợp dữ liệu có cấu trúc như booking. SharedPreferences là key-value nhỏ; phù hợp thiết lập và profile cục bộ.

**Repository dùng để làm gì?**  
Tách cách lấy/lưu dữ liệu khỏi UI. Fragment gọi repository thay vì tự viết SQL hoặc xử lý Firestore trực tiếp.

**`LiveData` giúp gì?**  
UI observe dữ liệu; khi Room phát hiện kết quả query đổi, observer nhận danh sách mới mà không cần tự polling.

**Room tự đồng bộ lên cloud không?**  
Không. Cần code riêng gọi Firebase/API hoặc dùng Worker. Trong dự án, Worker hiện tạo chat room Firestore và cập nhật trạng thái Room; không upload booking record đầy đủ.

**Tại sao Profile có dữ liệu từ nhiều nơi?**  
Màn này là tổng hợp: Auth cho provider, SharedPreferences cho profile/CLB/rating, Room cho số trận.

**Tại sao khoảng cách hiện `-- km` dù đã có vị trí?**  
`-- km` cũng là kết quả khi route API lỗi. Kiểm tra Logcat tag `RouteHelper`; HTTP 429 là giới hạn/quota của GraphHopper.

## 17. Thứ tự ôn trong khoảng 45 phút

1. **10 phút:** `activity_main.xml` → `main_nav_graph.xml` → `MainActivity.java`.
2. **10 phút:** `fragment_home.xml` → `HomeFragment.java` → `BannerAdapter.java`.
3. **10 phút:** `fragment_profile_new.xml` → `ProfileFragment.java` → `EditProfileActivity.java` → `ProfileStore.java`.
4. **10 phút:** `AppDatabase.java` → `UserRepository.java` → `BookingRepository.java` → `MyBookingsActivity.java`.
5. **5 phút:** `SyncWorker.java` → `ChatRepository.java` → `LocationUtils.java` → `RouteHelper.java` → `GoogleMapsHelper.java`.

## 18. Bài nói mẫu 30 giây

> “CourtMate dùng Fragment làm các tab chính, XML mô tả giao diện và Navigation Component chuyển màn hình. Profile lấy dữ liệu tổng hợp từ Firebase Auth, SharedPreferences và Room. Room được định nghĩa bằng Entity, DAO và một AppDatabase singleton; Repository gọi DAO ở background và LiveData cập nhật UI. Booking lưu cục bộ trước; WorkManager xử lý tạo chat room trên Firestore, nhưng hiện chưa đồng bộ toàn bộ booking lên cloud. Khoảng cách dùng vị trí thiết bị và GraphHopper; nút chỉ đường mở Google Maps URL để Maps tự dùng vị trí hiện tại.”
