package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;

public class Profile {
    @SerializedName("id")
    private String id;

    @SerializedName("full_name")
    private String fullName;

    @SerializedName("role")
    private String role; // patient | doctor | admin

    @SerializedName("phone")
    private String phone;

    @SerializedName("avatar_url")
    private String avatarUrl;

    @SerializedName("specialty")
    private String specialty;

    @SerializedName("department")
    private String department;

    @SerializedName("consultation_fee")
    private Double consultationFee;

    @SerializedName("is_active")
    private Boolean isActive;

    @SerializedName("created_at")
    private String createdAt;

    // Getters & Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFullName() { return fullName != null ? fullName : ""; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getRole() { return role != null ? role : "patient"; }
    public void setRole(String role) { this.role = role; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Double getConsultationFee() { return consultationFee != null ? consultationFee : 0.0; }
    public void setConsultationFee(Double consultationFee) { this.consultationFee = consultationFee; }

    public Boolean getActive() { return isActive != null ? isActive : true; }
    public void setActive(Boolean active) { isActive = active; }

    public String getCreatedAt() { return createdAt; }

    /** Helper: 2-character initials for UI avatar */
    public String getInitials() {
        if (fullName == null || fullName.trim().isEmpty()) return "US";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
        return fullName.substring(0, Math.min(2, fullName.length())).toUpperCase();
    }

    /** Helper: Display specialty or department */
    public String getDisplaySpecialty() {
        if (specialty != null && !specialty.trim().isEmpty()) return specialty;
        if (department != null && !department.trim().isEmpty()) return department;
        return "Doctor";
    }
}
