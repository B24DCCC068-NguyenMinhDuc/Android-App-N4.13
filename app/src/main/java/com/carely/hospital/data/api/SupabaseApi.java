package com.carely.hospital.data.api;

import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Invoice;
import com.carely.hospital.data.model.LoginRequest;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.MedicalRecord;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Prescription;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.model.SignUpRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit endpoints mapping directly to Supabase Auth & PostgREST tables:
 * - profiles
 * - patients
 * - doctor_schedules
 * - appointments
 * - medical_records
 * - prescriptions
 * - prescription_items
 * - invoices
 */
public interface SupabaseApi {

    // ========== AUTH ==========

    @POST("auth/v1/token?grant_type=password")
    Call<LoginResponse> login(@Body LoginRequest body);

    @POST("auth/v1/signup")
    Call<LoginResponse> signUp(@Body SignUpRequest body);

    // ========== PROFILES ==========

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfiles(
            @Query("select") String select
    );

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfileById(
            @Query("id") String idFilter,
            @Query("select") String select
    );

    /** Query active doctors (role = doctor) */
    @GET("rest/v1/profiles")
    Call<List<Profile>> getDoctors(
            @Query("role") String roleFilter, // e.g. "eq.doctor"
            @Query("is_active") String activeFilter, // e.g. "eq.true"
            @Query("select") String select
    );

    @PATCH("rest/v1/profiles")
    Call<Void> updateProfile(
            @Query("id") String idFilter,
            @Body Profile body
    );

    // ========== PATIENTS ==========

    @GET("rest/v1/patients")
    Call<List<Patient>> getPatientByProfileId(
            @Query("profile_id") String profileIdFilter, // e.g. "eq.UUID"
            @Query("select") String select
    );

    @GET("rest/v1/patients")
    Call<List<Patient>> getAllPatients(
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/patients")
    Call<List<Patient>> createPatient(@Body Patient patient);

    // ========== DOCTOR SCHEDULES ==========

    @GET("rest/v1/doctor_schedules")
    Call<List<DoctorSchedule>> getSchedulesByDoctor(
            @Query("doctor_id") String doctorIdFilter, // e.g. "eq.UUID"
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/doctor_schedules")
    Call<List<DoctorSchedule>> createSchedule(@Body DoctorSchedule schedule);

    // ========== APPOINTMENTS ==========

    /** Appointments by patient_id */
    @GET("rest/v1/appointments")
    Call<List<Appointment>> getAppointmentsByPatient(
            @Query("patient_id") String patientIdFilter, // e.g. "eq.UUID"
            @Query("select") String select,
            @Query("order") String order
    );

    /** Appointments by doctor_id */
    @GET("rest/v1/appointments")
    Call<List<Appointment>> getAppointmentsByDoctor(
            @Query("doctor_id") String doctorIdFilter, // e.g. "eq.UUID"
            @Query("select") String select,
            @Query("order") String order
    );

    /** All appointments (for admin or global calendar) */
    @GET("rest/v1/appointments")
    Call<List<Appointment>> getAllAppointments(
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/appointments")
    Call<List<Appointment>> createAppointment(@Body Appointment body);

    @PATCH("rest/v1/appointments")
    Call<Void> updateAppointmentStatus(
            @Query("id") String idFilter,
            @Body Appointment body
    );

    // ========== MEDICAL RECORDS ==========

    @GET("rest/v1/medical_records")
    Call<List<MedicalRecord>> getMedicalRecordsByPatient(
            @Query("patient_id") String patientIdFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    // ========== INVOICES ==========

    @GET("rest/v1/invoices")
    Call<List<Invoice>> getAllInvoices(
            @Query("select") String select
    );
}
