package com.example.courtmate.model;

import java.util.ArrayList;
import java.util.List;

/** Một nhóm chat: mỗi CLB hoặc sân có một nhóm riêng. */
public class ChatGroup {

    public static final String TYPE_CLUB = "club";
    public static final String TYPE_COURT = "court";

    private final String id;
    private final String name;
    private final String type;

    public ChatGroup(String id, String name, String type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }

    /** Dữ liệu mẫu. Sau này có thể lấy từ Firestore. */
    public static List<ChatGroup> sampleGroups() {
        List<ChatGroup> groups = new ArrayList<>();
        groups.add(new ChatGroup("club_thu_duc_smash", "Thu Duc Smash", TYPE_CLUB));
        groups.add(new ChatGroup("club_sunday_pickle", "Sunday Pickle", TYPE_CLUB));
        groups.add(new ChatGroup("court_sports_center_2", "Sports Center - Court 2", TYPE_COURT));
        groups.add(new ChatGroup("court_mini_pitch_b", "Mini Pitch, Block B", TYPE_COURT));
        return groups;
    }
}