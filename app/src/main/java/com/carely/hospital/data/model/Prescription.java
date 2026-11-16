package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class Prescription {
    @SerializedName("id")
    private String id;

    @SerializedName("medical_record_id")
    private String medicalRecordId;

    @SerializedName("notes")
    private String notes;

    @SerializedName("created_at")
    private String createdAt;

    // Embedded via PostgREST: select=*,prescription_items(*)
    @SerializedName("prescription_items")
    private List<PrescriptionItem> items;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMedicalRecordId() { return medicalRecordId; }
    public void setMedicalRecordId(String medicalRecordId) { this.medicalRecordId = medicalRecordId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getCreatedAt() { return createdAt; }

    public List<PrescriptionItem> getItems() { return items; }
    public void setItems(List<PrescriptionItem> items) { this.items = items; }
}
