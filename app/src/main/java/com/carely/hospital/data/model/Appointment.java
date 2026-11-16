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

    /** Helper: extract time representation from appointmentDate */
    public String getDisplayTime() {
        if (appointmentDate != null && appointmentDate.contains("T")) {
            try {
                String timePart = appointmentDate.split("T")[1];
                if (timePart.length() >= 5) {
                    return timePart.substring(0, 5);
                }
            } catch (Exception ignored) {}
        }
        return appointmentDate != null ? appointmentDate : "";
    }
}
