
package com.carely.hospital.data.api;

import com.carely.hospital.AdminOverviewStats;

import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Invoice;
import com.carely.hospital.data.model.LoginRequest;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.MedicalRecord;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.model.SignUpRequest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface SupabaseApi {

    // ====================================
    // 1. AUTH - DANG NHAP / DANG KY
    // ====================================

    @POST("auth/v1/token?grant_type=password")
    Call<LoginResponse> login(
            @Body LoginRequest body
    );

    @POST("auth/v1/signup")
    Call<LoginResponse> signUp(
            @Body SignUpRequest body
    );


    // ====================================
    // 2. PROFILES - TAI KHOAN
    // ====================================

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfiles(
            @Query("select") String select
    );

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfileById(
            @Query("id") String idFilter,
            @Query("select") String select
    );

    @GET("rest/v1/profiles")
    Call<List<Profile>> getDoctors(
            @Query("role") String roleFilter,
            @Query("is_active") String activeFilter,
            @Query("select") String select
    );

    @PATCH("rest/v1/profiles")
    Call<Void> updateProfile(
            @Query("id") String idFilter,
            @Body Profile body
    );


    // ====================================
    // 3. PATIENTS - BENH NHAN
    // ====================================

    @GET("rest/v1/patients")
    Call<List<Patient>> getPatientByProfileId(
            @Query("profile_id") String profileIdFilter,
            @Query("select") String select
    );

    @GET("rest/v1/patients")
    Call<List<Patient>> getAllPatients(
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/patients")
    Call<List<Patient>> createPatient(
            @Body Patient patient
    );


    // ====================================
    // 4. DOCTOR SCHEDULES - LICH BAC SI
    // ====================================

    @GET("rest/v1/doctor_schedules")
    Call<List<DoctorSchedule>> getSchedulesByDoctor(
            @Query("doctor_id") String doctorIdFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/doctor_schedules")
    Call<List<DoctorSchedule>> createSchedule(
            @Body DoctorSchedule schedule
    );


    // ====================================
    // 5. ADMIN - QUAN LY LICH TRUC
    // ====================================

    @GET("rest/v1/doctor_schedules")
    Call<List<DoctorSchedule>> getAdminSchedulesForDay(
            @Query("day_of_week") String dayFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @PATCH("rest/v1/doctor_schedules")
    Call<List<DoctorSchedule>> updateAdminDutySchedule(
            @Query("id") String scheduleIdFilter,
            @Body JsonObject body
    );


    // ====================================
    // 6. APPOINTMENTS - LICH HEN
    // ====================================

    @GET("rest/v1/appointments")
    Call<List<Appointment>> getAppointmentsByPatient(
            @Query("patient_id") String patientIdFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @GET("rest/v1/appointments")
    Call<List<Appointment>> getAppointmentsByDoctor(
            @Query("doctor_id") String doctorIdFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @GET("rest/v1/appointments")
    Call<List<Appointment>> getAllAppointments(
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/appointments")
    Call<List<Appointment>> createAppointment(
            @Body Appointment body
    );

    @PATCH("rest/v1/appointments")
    Call<Void> updateAppointmentStatus(
            @Query("id") String idFilter,
            @Body Appointment body
    );

    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @PATCH("rest/v1/appointments")
    Call<List<JsonObject>> updateAdminAppointmentStatus(
            @Query("id") String idFilter,
            @Body JsonObject body
    );


    // ====================================
    // 7. MEDICAL RECORDS - HO SO BENH AN
    // ====================================

    @GET("rest/v1/medical_records")
    Call<List<MedicalRecord>> getMedicalRecordsByPatient(
            @Query("patient_id") String patientIdFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @GET("rest/v1/medical_records")
    Call<List<JsonObject>> getPatientMedicalHistoryRaw(
            @Query("patient_id") String patientIdFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @POST("rest/v1/medical_records")
    Call<List<JsonObject>> createMedicalRecord(
            @Body JsonObject body
    );


    // ====================================
    // 8. PRESCRIPTIONS - DON THUOC
    // ====================================

    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @POST("rest/v1/prescriptions")
    Call<List<JsonObject>> createPrescription(
            @Body JsonObject body
    );

    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @POST("rest/v1/prescription_items")
    Call<List<JsonObject>> createPrescriptionItems(
            @Body JsonArray items
    );
    @GET("rest/v1/prescription_items")
    Call<List<JsonObject>> getMedicineNames(
            @Query("select") String select,
            @Query("order") String order,
            @Query("limit") Integer limit
    );


    // ====================================
    // 9. UC24 - QUAN LY HOA DON VIEN PHI
    // ====================================

    @GET("rest/v1/invoices")
    Call<List<Invoice>> getAllInvoices(
            @Query("select") String select
    );
    @GET("rest/v1/invoices")
    Call<List<JsonObject>> getInvoicesRaw(
            @Query("select") String select,
            @Query("order") String order
    );

    @PATCH("rest/v1/invoices")
    Call<Void> updateInvoicePaymentStatus(
            @Query("id") String idFilter,
            @Body JsonObject body
    );


    // ====================================
    // 10. UC25 - XAC NHAN THANH TOAN
    // ====================================

    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @PATCH("rest/v1/invoices")
    Call<List<JsonObject>> confirmInvoicePayment(
            @Query("id") String invoiceIdFilter,
            @Query("payment_status") String statusFilter,
            @Body JsonObject update
    );


    // ====================================
    // 11. UC19 - DASHBOARD ADMIN
    // ====================================

    @POST("rest/v1/rpc/admin_overview_secure")
    Call<List<AdminOverviewStats>> getAdminOverviewStats(
            @Query("select") String select
    );

    // Hoa don phuc vu bieu do
    @GET("rest/v1/invoices")
    Call<List<JsonObject>> getAdminPaidInvoices(
            @Query("paid_at") String paidAfter,
            @Query("select") String select,
            @Query("order") String order
    );

    // Ho so Admin
    @GET("rest/v1/profiles")
    Call<List<JsonObject>> getAdminDashboardProfile(
            @Query("id") String idFilter,
            @Query("select") String select
    );

    // Lich truc bac si
    @GET("rest/v1/doctor_schedules")
    Call<List<JsonObject>> getAdminDashboardSchedules(
            @Query("select") String select
    );

    // Danh sach bac si
    @GET("rest/v1/profiles")
    Call<List<JsonObject>> getAdminDashboardDoctors(
            @Query("role") String roleFilter,
            @Query("is_active") String activeFilter,
            @Query("select") String select
    );

    // Hoa don da thanh toan
    @GET("rest/v1/invoices")
    Call<List<JsonObject>> getAdminDashboardPaidInvoices(
            @Query("paid_at") String paidAtFilter,
            @Query("select") String select
    );


    // ====================================
    // 12. UC21 - THEM BAC SI
    // ====================================

    @POST("functions/v1/create-doctor")
    Call<JsonObject> createDoctor(
            @Body JsonObject body
    );


    // ====================================
    // 13. UC22 - CAP NHAT BAC SI
    // ====================================

    @POST("functions/v1/update-doctor")
    Call<JsonObject> updateDoctor(
            @Body JsonObject body
    );


    // ====================================
    // 14. ADMIN - THEM BENH NHAN
    // ====================================

    @POST("functions/v1/create-patient")
    Call<JsonObject> adminCreatePatient(
            @Body JsonObject body
    );


    // ====================================
    // 15. THONG KE THU - CHI
    // ====================================

    @GET("rest/v1/expenses")
    Call<List<JsonObject>> getAllExpenses(
            @Query("select") String select,
            @Query("order") String order
    );


    // ====================================
    // 16. ADMIN - QUAN LY KHOA / PHONG BAN
    // ====================================

    // Xem danh sach khoa
    @GET("rest/v1/departments")
    Call<List<JsonObject>> getAdminDepartments(
            @Query("select") String select,
            @Query("order") String order
    );

    // Them khoa
    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @POST("rest/v1/departments")
    Call<List<JsonObject>> createAdminDepartment(
            @Body JsonObject body
    );

    // Sua ten khoa
    @Headers({
            "Content-Type: application/json",
            "Prefer: return=representation"
    })
    @PATCH("rest/v1/departments")
    Call<List<JsonObject>> updateAdminDepartment(
            @Query("id") String idFilter,
            @Body JsonObject body
    );

    // Xoa khoa
    @Headers({
            "Prefer: return=representation"
    })
    @DELETE("rest/v1/departments")
    Call<List<JsonObject>> deleteAdminDepartment(
            @Query("id") String idFilter
    );


    // ====================================
    // 17. ADMIN - DOC HO SO BENH NHAN
    // ====================================

    // Goi RPC de lay thong tin tu profiles
    // va patients theo profile_id.

    @Headers({
            "Content-Type: application/json"
    })
    @POST("rest/v1/rpc/admin_read_patient_for_edit")
    Call<JsonObject> adminReadPatientForEdit(
            @Body JsonObject body
    );


    // ====================================
    // 18. ADMIN - SUA HO SO BENH NHAN
    // ====================================

    // RPC cap nhat dong thoi hai bang:
    // public.profiles va public.patients.
    //
    // Body gui len co dang:
    // {
    //   "p_payload": {
    //     "profile_id": "...",
    //     "full_name": "...",
    //     "phone": "...",
    //     "date_of_birth": "2006-10-18",
    //     "gender": "female",
    //     "address": "...",
    //     "blood_type": "O+",
    //     "allergies": "..."
    //   }
    // }

    @Headers({
            "Content-Type: application/json"
    })
    @POST("rest/v1/rpc/admin_update_patient_secure")
    Call<JsonObject> adminUpdatePatientSecure(
            @Body JsonObject body
    );
}