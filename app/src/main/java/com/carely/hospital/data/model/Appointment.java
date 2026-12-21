package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;

public class Appointment {
    @SerializedName("id")
    private String id;

    @SerializedName("patient_id")
    private String patientId; // references patients(id)

    @SerializedName("doctor_id")
    private String doctorId;   // references profiles(id)

    @SerializedName("appointment_date")
    private String appointmentDate; // timestamptz: e.g. "2026-06-24T09:30:00+00:00"

    @SerializedName("queue_number")
    private Integer queueNumber;

    @SerializedName("status")
    private String status; // pending, confirmed, cancelled, completed

    @SerializedName("reason")
    private String reason;

    @SerializedName("created_at")
    private String createdAt;

    // Embedded via PostgREST: select=*,patient:patients(*),doctor:profiles!doctor_id(*)
    @SerializedName("patient")
    private Patient patient;

    @SerializedName("doctor")
    private Profile doctor;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public String getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(String appointmentDate) { this.appointmentDate = appointmentDate; }

    public Integer getQueueNumber() { return queueNumber != null ? queueNumber : 0; }
    public void setQueueNumber(Integer queueNumber) { this.queueNumber = queueNumber; }

    public String getStatus() { return status != null ? status : "pending"; }
    public void setStatus(String status) { this.status = status; }

    public String getReason() { return reason != null ? reason : ""; }
    public void setReason(String reason) { this.reason = reason; }

    public String getCreatedAt() { return createdAt; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public Profile getDoctor() { return doctor; }
    public void setDoctor(Profile doctor) { this.doctor = doctor; }

    /** Helper: get patient name whether embedded or fallback */
    public String getPatientName() {
        if (patient != null && patient.getFullName() != null) {
            return patient.getFullName();
        }
        return "Patient";
    }

    /** Helper: get doctor name */
    public String getDoctorName() {
        if (doctor != null && doctor.getFullName() != null) {
            return "Dr. " + doctor.getFullName();
        }
        return "Doctor";
    }

    /**
     * Giờ hẹn theo GIỜ CỦA MÁY (Supabase trả về giờ UTC, vd "2026-12-21T08:51:00+00:00").
     * Hôm nay: "15:51". Ngày khác: "22/12 15:51".
     */
    public String getDisplayTime() {
        long millis = getAppointmentMillis();
        if (millis <= 0L) {
            // Không đọc được thì giữ cách cũ: cắt phần giờ trong chuỗi
            if (appointmentDate != null && appointmentDate.contains("T")) {
                String timePart = appointmentDate.split("T")[1];
                if (timePart.length() >= 5) return timePart.substring(0, 5);
            }
            return appointmentDate != null ? appointmentDate : "";
        }

        java.util.Calendar appt = java.util.Calendar.getInstance();
        appt.setTimeInMillis(millis);
        java.util.Calendar now = java.util.Calendar.getInstance();
        boolean sameDay = appt.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)
                && appt.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR);

        String pattern = sameDay ? "HH:mm" : "dd/MM HH:mm";
        return new java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault())
                .format(new java.util.Date(millis));
    }

    /** Thời điểm hẹn (epoch millis), 0 nếu không đọc được. */
    public long getAppointmentMillis() {
        if (appointmentDate == null || appointmentDate.trim().isEmpty()) return 0L;
        String normalized = appointmentDate.trim();

        // Bỏ phần lẻ của giây (".123456") vì SimpleDateFormat không đọc được micro giây
        int dotIdx = normalized.indexOf('.');
        if (dotIdx > 0) {
            int tzIdx = -1;
            for (int i = dotIdx + 1; i < normalized.length(); i++) {
                char c = normalized.charAt(i);
                if (c == '+' || c == '-' || c == 'Z') { tzIdx = i; break; }
            }
            normalized = tzIdx > 0
                    ? normalized.substring(0, dotIdx) + normalized.substring(tzIdx)
                    : normalized.substring(0, dotIdx);
        }

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss"
        };
        for (String p : patterns) {
            try {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(p, java.util.Locale.US);
                // Chuỗi không có múi giờ: Supabase lưu theo UTC
                if (p.endsWith("'Z'") || !p.endsWith("XXX")) {
                    sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                }
                java.util.Date d = sdf.parse(normalized);
                if (d != null) return d.getTime();
            } catch (Exception ignored) {}
        }
        return 0L;
    }
}
