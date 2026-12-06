# CourtMate diagrams

The `.drawio` files are standalone diagrams.net/draw.io documents. Open them with **File → Open From → Device** (or drag a file into diagrams.net).

| File | Contents |
| --- | --- |
| [00_courtmate_functional_overview.drawio](./00_courtmate_functional_overview.drawio) | App-level functional flows and external services |
| [01_auth_navigation_home.drawio](./01_auth_navigation_home.drawio) | Authentication, session, main navigation, and Home classes |
| [02_booking.drawio](./02_booking.drawio) | Court-booking activities, repository, Room, sync, and reminders |
| [03_clubs_matches.drawio](./03_clubs_matches.drawio) | Club and match browsing, detail screens, and joined-match data |
| [04_profile_notifications_settings.drawio](./04_profile_notifications_settings.drawio) | Profile, local preferences, notification list, and reminders |
| [05_chat_ai.drawio](./05_chat_ai.drawio) | Firestore group chat and Room/Gemini AI chat |
| [06_room_repositories_sync.drawio](./06_room_repositories_sync.drawio) | Room entities, repositories, WorkManager, and current sync behavior |
| [07_location_maps_routes.drawio](./07_location_maps_routes.drawio) | Device location, nearby-court search, distance, and Google Maps navigation |

The source-based class diagram for the location/nearby-court module is also available as [classdiagram_vitri_bando.puml](./classdiagram_vitri_bando.puml) and [classdiagram_vitri_bando.png](./classdiagram_vitri_bando.png). The diagram focuses on models, data access, repositories, and logic helpers; screen classes are documented in the guidebook instead.

The source-based class diagram for the combined clubs/matches module is available as [classdiagram_keo_caulacbo.puml](./classdiagram_keo_caulacbo.puml) and [classdiagram_keo_caulacbo.png](./classdiagram_keo_caulacbo.png). It excludes screen and adapter classes.

The source-based class diagram for group chat is available as [classdiagram_chat.puml](./classdiagram_chat.puml) and [classdiagram_chat.png](./classdiagram_chat.png). AI chat is documented separately because it uses Room and Gemini rather than the Firestore group-chat flow.

The source-based class diagram for the AI assistant is available as [classdiagram_ai.puml](./classdiagram_ai.puml) and [classdiagram_ai.png](./classdiagram_ai.png). It covers Room conversation history, local app context, Gemini requests, and offline fallback logic.

The source-based class diagram for court booking is available as [classdiagram_datsan.puml](./classdiagram_datsan.puml) and [classdiagram_datsan.png](./classdiagram_datsan.png). It covers the Room booking model, repositories, slot/participant data, and reminder/sync support.

The source-based class diagram for profile, notifications, and settings is available as [classdiagram_profile_notifications.puml](./classdiagram_profile_notifications.puml) and [classdiagram_profile_notifications.png](./classdiagram_profile_notifications.png). It covers profile/preferences storage, notification history, booking reminders, and language/theme helpers. Screen classes are documented in the guidebook instead.

The Room Database schema diagram is available as [classdiagram_room_database.puml](./classdiagram_room_database.puml) and [classdiagram_room_database.png](./classdiagram_room_database.png). It marks primary keys, foreign keys, unique indexes, delete rules, and relationship multiplicities for all Room entities.

These diagrams represent the current source implementation. In particular, Room and Firestore are separate data stores, and `SyncWorker` does not implement full booking synchronization.
