package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;

public class Invoice {
    @SerializedName("id")
    private String id;

    @SerializedName("appointment_id")
    private String appointmentId;

    @SerializedName("patient_id")
    private String patientId;

    @SerializedName("doctor_id")
    private String doctorId;

    @SerializedName("examination_fee")
    private Double examinationFee;

    @SerializedName("medicine_fee")
    private Double medicineFee;

    @SerializedName("total_amount")
    private Double totalAmount;

    @SerializedName("payment_status")
    private String paymentStatus; // unpaid, paid, etc.

    @SerializedName("paid_at")
    private String paidAt;

    @SerializedName("created_at")
    private String createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAppointmentId() { return appointmentId; }
    public void setAppointmentId(String appointmentId) { this.appointmentId = appointmentId; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public Double getExaminationFee() { return examinationFee != null ? examinationFee : 0.0; }
    public void setExaminationFee(Double examinationFee) { this.examinationFee = examinationFee; }

    public Double getMedicineFee() { return medicineFee != null ? medicineFee : 0.0; }
    public void setMedicineFee(Double medicineFee) { this.medicineFee = medicineFee; }

    public Double getTotalAmount() { return totalAmount != null ? totalAmount : 0.0; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public String getPaymentStatus() { return paymentStatus != null ? paymentStatus : "unpaid"; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaidAt() { return paidAt; }
    public void setPaidAt(String paidAt) { this.paidAt = paidAt; }

    public String getCreatedAt() { return createdAt; }

    public String getFormattedTotal() {
        return String.format("$%,.0f", getTotalAmount());
    }
}
