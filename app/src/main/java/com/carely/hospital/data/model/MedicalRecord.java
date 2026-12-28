package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class MedicalRecord {
    @SerializedName("id")
    private String id;

    @SerializedName("appointment_id")
    private String appointmentId;

    @SerializedName("patient_id")
    private String patientId;

    @SerializedName("doctor_id")
    private String doctorId;

    @SerializedName("diagnosis")
    private String diagnosis;

    @SerializedName("symptoms")
    private String symptoms;

    @SerializedName("vital_signs")
    private Map<String, Object> vitalSigns;

    @SerializedName("notes")
    private String notes;

    @SerializedName("created_at")
    private String createdAt;

    // Embedded via PostgREST: select=*,doctor:profiles!doctor_id(*)
    @SerializedName("doctor")
    private Profile doctor;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAppointmentId() { return appointmentId; }
    public void setAppointmentId(String appointmentId) { this.appointmentId = appointmentId; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public String getDiagnosis() { return diagnosis != null ? diagnosis : ""; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public Map<String, Object> getVitalSigns() { return vitalSigns; }
    public void setVitalSigns(Map<String, Object> vitalSigns) { this.vitalSigns = vitalSigns; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getCreatedAt() { return createdAt; }

    public Profile getDoctor() { return doctor; }
    public void setDoctor(Profile doctor) { this.doctor = doctor; }
}
