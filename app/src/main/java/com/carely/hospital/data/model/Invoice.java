
package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;

import java.text.NumberFormat;
import java.util.Locale;

public class Invoice {

    // ====================================
    // 1. THONG TIN HOA DON
    // ====================================

    @SerializedName("id")
    private String id;

    @SerializedName("appointment_id")
    private String appointmentId;

    @SerializedName("patient_id")
    private String patientId;

    @SerializedName("doctor_id")
    private String doctorId;

    // ====================================
    // 2. THONG TIN VIEN PHI
    // ====================================

    @SerializedName("examination_fee")
    private Double examinationFee;

    @SerializedName("medicine_fee")
    private Double medicineFee;

    @SerializedName("total_amount")
    private Double totalAmount;

    // ====================================
    // 3. THONG TIN THANH TOAN - UC25
    // ====================================

    // unpaid, pending, paid
    @SerializedName("payment_status")
    private String paymentStatus;

    // cash, bank_transfer, card
    @SerializedName("payment_method")
    private String paymentMethod;

    @SerializedName("paid_at")
    private String paidAt;

    @SerializedName("created_at")
    private String createdAt;

    // ====================================
    // 4. GETTER VA SETTER MA HOA DON
    // ====================================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    // ====================================
    // 5. GETTER VA SETTER VIEN PHI
    // ====================================

    public Double getExaminationFee() {
        return examinationFee != null
                ? examinationFee : 0.0;
    }

    public void setExaminationFee(Double examinationFee) {
        this.examinationFee = examinationFee;
    }

    public Double getMedicineFee() {
        return medicineFee != null
                ? medicineFee : 0.0;
    }

    public void setMedicineFee(Double medicineFee) {
        this.medicineFee = medicineFee;
    }

    public Double getTotalAmount() {
        return totalAmount != null
                ? totalAmount : 0.0;
    }

    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }

    // ====================================
    // 6. TRANG THAI THANH TOAN
    // ====================================

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    // ====================================
    // 7. PHUONG THUC THANH TOAN
    // ====================================

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    // ====================================
    // 8. THOI GIAN THANH TOAN
    // ====================================

    public String getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(String paidAt) {
        this.paidAt = paidAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    // ====================================
    // 9. KIEM TRA TRANG THAI THANH TOAN
    // ====================================

    public boolean isPaid() {
        return "paid".equalsIgnoreCase(paymentStatus);
    }

    public boolean isUnpaid() {
        return "unpaid".equalsIgnoreCase(paymentStatus)
                || "pending".equalsIgnoreCase(paymentStatus);
    }

    // ====================================
    // 10. DINH DANG TIEN VIET NAM
    // ====================================

    public String getFormattedTotal() {

        if (totalAmount == null) {
            return "Chưa cập nhật";
        }

        NumberFormat formatter =
                NumberFormat.getNumberInstance(
                        new Locale("vi", "VN")
                );

        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(0);

        return formatter.format(totalAmount) + " đ";
    }
}
