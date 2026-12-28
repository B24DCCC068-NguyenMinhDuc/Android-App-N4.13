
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
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface SupabaseApi {

        // ==================================
        // AUTH
        // ==================================

        @POST("auth/v1/token?grant_type=password")
        Call<LoginResponse> login(
                        @Body LoginRequest body);

        @POST("auth/v1/signup")
        Call<LoginResponse> signUp(
                        @Body SignUpRequest body);

        // ==================================
        // PROFILES
        // ==================================

        @GET("rest/v1/profiles")
        Call<List<Profile>> getProfiles(
                        @Query("select") String select);

        @GET("rest/v1/profiles")
        Call<List<Profile>> getProfileById(
                        @Query("id") String idFilter,
                        @Query("select") String select);

        @GET("rest/v1/profiles")
        Call<List<Profile>> getDoctors(
                        @Query("role") String roleFilter,
                        @Query("is_active") String activeFilter,
                        @Query("select") String select);

        @PATCH("rest/v1/profiles")
        Call<Void> updateProfile(
                        @Query("id") String idFilter,
                        @Body Profile body);

        // ==================================
        // PATIENTS
        // ==================================

        @GET("rest/v1/patients")
        Call<List<Patient>> getPatientByProfileId(
                        @Query("profile_id") String profileIdFilter,
                        @Query("select") String select);

        @GET("rest/v1/patients")
        Call<List<Patient>> getAllPatients(
                        @Query("select") String select,
                        @Query("order") String order);

        @POST("rest/v1/patients")
        Call<List<Patient>> createPatient(
                        @Body Patient patient);

        // ==================================
        // DOCTOR SCHEDULES
        // ==================================

        @GET("rest/v1/doctor_schedules")
        Call<List<DoctorSchedule>> getSchedulesByDoctor(
                        @Query("doctor_id") String doctorIdFilter,
                        @Query("select") String select,
                        @Query("order") String order);

        @POST("rest/v1/doctor_schedules")
        Call<List<DoctorSchedule>> createSchedule(
                        @Body DoctorSchedule schedule);

        // ==================================
        // APPOINTMENTS
        // ==================================

        @GET("rest/v1/appointments")
        Call<List<Appointment>> getAppointmentsByPatient(
                        @Query("patient_id") String patientIdFilter,
                        @Query("select") String select,
                        @Query("order") String order);

        @GET("rest/v1/appointments")
        Call<List<Appointment>> getAppointmentsByDoctor(
                        @Query("doctor_id") String doctorIdFilter,
                        @Query("select") String select,
                        @Query("order") String order);

        @GET("rest/v1/appointments")
        Call<List<Appointment>> getAllAppointments(
                        @Query("select") String select,
                        @Query("order") String order);

        @Headers({
                        "Content-Type: application/json",
                        "Prefer: return=representation"
        })
        @POST("rest/v1/appointments")
        Call<List<Appointment>> createAppointment(
                        @Body Appointment body);

        @PATCH("rest/v1/appointments")
        Call<Void> updateAppointmentStatus(
                        @Query("id") String idFilter,
                        @Body Appointment body);

        // ==================================
        // MEDICAL RECORDS
        // ==================================

        @GET("rest/v1/medical_records")
        Call<List<MedicalRecord>> getMedicalRecordsByPatient(
                        @Query("patient_id") String patientIdFilter,
                        @Query("select") String select,
                        @Query("order") String order);

        @GET("rest/v1/medical_records")
        Call<List<JsonObject>> getPatientMedicalHistoryRaw(
                        @Query("patient_id") String patientIdFilter,
                        @Query("select") String select,
                        @Query("order") String order);

        @Headers({
                        "Content-Type: application/json",
                        "Prefer: return=representation"
        })
        @POST("rest/v1/medical_records")
        Call<List<JsonObject>> createMedicalRecord(
                        @Body JsonObject body);

        // ==================================
        // PRESCRIPTIONS
        // ==================================

        @Headers({
                        "Content-Type: application/json",
                        "Prefer: return=representation"
        })
        @POST("rest/v1/prescriptions")
        Call<List<JsonObject>> createPrescription(
                        @Body JsonObject body);

        @Headers({
                        "Content-Type: application/json",
                        "Prefer: return=representation"
        })
        @POST("rest/v1/prescription_items")
        Call<List<JsonObject>> createPrescriptionItems(
                        @Body JsonArray items);

        @GET("rest/v1/prescription_items")
        Call<List<JsonObject>> getMedicineNames(
                        @Query("select") String select,
                        @Query("order") String order,
                        @Query("limit") Integer limit);

        // ==================================
        // INVOICES
        // ==================================

        @GET("rest/v1/invoices")
        Call<List<Invoice>> getAllInvoices(
                        @Query("select") String select);

        @GET("rest/v1/invoices")
        Call<List<JsonObject>> getInvoicesRaw(
                        @Query("select") String select,
                        @Query("order") String order);

        @PATCH("rest/v1/invoices")
        Call<Void> updateInvoicePaymentStatus(
                        @Query("id") String idFilter,
                        @Body JsonObject body);

        // ==================================
        // UC19 - DASHBOARD ADMIN
        // ==================================

        @POST("rest/v1/rpc/admin_overview_secure")
        Call<List<AdminOverviewStats>> getAdminOverviewStats(
                        @Query("select") String select);

        @GET("rest/v1/doctor_schedules")
        Call<List<DoctorSchedule>> getAdminSchedulesForDay(
                        @Query("day_of_week") String dayFilter,
                        @Query("select") String select,
                        @Query("order") String order);

        @GET("rest/v1/invoices")
        Call<List<JsonObject>> getAdminPaidInvoices(
                        @Query("paid_at") String paidAfter,
                        @Query("select") String select,
                        @Query("order") String order);

        @GET("rest/v1/profiles")
        Call<List<JsonObject>> getAdminDashboardProfile(
                        @Query("id") String idFilter,
                        @Query("select") String select);

        @GET("rest/v1/doctor_schedules")
        Call<List<JsonObject>> getAdminDashboardSchedules(
                        @Query("select") String select);

        @GET("rest/v1/profiles")
        Call<List<JsonObject>> getAdminDashboardDoctors(
                        @Query("role") String roleFilter,
                        @Query("is_active") String activeFilter,
                        @Query("select") String select);

        @GET("rest/v1/invoices")
        Call<List<JsonObject>> getAdminDashboardPaidInvoices(
                        @Query("paid_at") String paidAtFilter,
                        @Query("select") String select);

        // ==================================
        // UC21 - THEM BAC SI
        // ==================================

        @POST("functions/v1/create-doctor")
        Call<JsonObject> createDoctor(
                        @Body JsonObject body);

        // ==================================
        // UC22 - CAP NHAT BAC SI
        // ==================================

        @POST("functions/v1/update-doctor")
        Call<JsonObject> updateDoctor(
                        @Body JsonObject body);
}
