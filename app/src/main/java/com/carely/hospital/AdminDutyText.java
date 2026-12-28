
package com.carely.hospital;

public final class AdminDutyText {

    private AdminDutyText() {
    }

    // =====================================
    // CHUAN HOA TEN BAC SI
    // =====================================

    public static String doctor(String rawName) {

        if (rawName == null
                || rawName.trim().isEmpty()) {

            return "Chưa cập nhật bác sĩ";
        }

        String name = rawName.trim();

        // Xoa cac tien to da ton tai
        // VD: BS. BS. Alex Rivera
        name = name.replaceFirst(
                "(?iu)^(?:(?:BS\\.?|Bác\\s+sĩ)\\s*)+",
                ""
        ).trim();

        if (name.isEmpty()) {
            return "Chưa cập nhật bác sĩ";
        }

        return "BS. " + name;
    }

    // =====================================
    // CHUAN HOA TEN PHONG
    // =====================================

    public static String room(String rawRoom) {

        if (rawRoom == null
                || rawRoom.trim().isEmpty()) {

            return "Chưa cập nhật phòng";
        }

        String room = rawRoom.trim();

        // Xoa tien to Phong/P. bi lap
        // VD: Phong Phong 105
        room = room.replaceFirst(
                "(?iu)^(?:(?:Phòng|P\\.)\\s*)+",
                ""
        ).trim();

        if (room.isEmpty()) {
            return "Chưa cập nhật phòng";
        }

        return "Phòng " + room;
    }
}
