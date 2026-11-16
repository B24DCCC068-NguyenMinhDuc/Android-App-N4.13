package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;

public class DoctorSchedule {
    @SerializedName("id")
    private String id;

    @SerializedName("doctor_id")
    private String doctorId; // references profiles(id)

    @SerializedName("day_of_week")
    private int dayOfWeek; // 0=Sunday, 1=Monday ... 6=Saturday

    @SerializedName("start_time")
    private String startTime;

    @SerializedName("end_time")
    private String endTime;

    @SerializedName("room_number")
    private String roomNumber;

    @SerializedName("is_available")
    private Boolean isAvailable;

    @SerializedName("created_at")
    private String createdAt;

    // Embedded via PostgREST: select=*,doctor:profiles!doctor_id(*)
    @SerializedName("doctor")
    private Profile doctor;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getRoomNumber() { return roomNumber != null ? roomNumber : ""; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public Boolean getAvailable() { return isAvailable != null ? isAvailable : true; }
    public void setAvailable(Boolean available) { isAvailable = available; }

    public String getCreatedAt() { return createdAt; }

    public Profile getDoctor() { return doctor; }
    public void setDoctor(Profile doctor) { this.doctor = doctor; }

    /** Helper: formatted time range, e.g. "09:30 – 11:30" */
    public String getTimeRange() {
        String start = (startTime != null && startTime.length() >= 5) ? startTime.substring(0, 5) : startTime;
        String end   = (endTime   != null && endTime.length()   >= 5) ? endTime.substring(0, 5)   : endTime;
        return (start != null ? start : "") + " – " + (end != null ? end : "");
    }
}
