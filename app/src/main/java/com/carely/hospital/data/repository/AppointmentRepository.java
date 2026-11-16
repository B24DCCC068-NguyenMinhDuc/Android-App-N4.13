package com.carely.hospital.data.repository;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;

import java.util.List;

import retrofit2.Call;

public class AppointmentRepository {

    /** Get appointments for a patient (with embedded doctor profile) */
    public Call<List<Appointment>> getAppointmentsForPatient(String patientId) {
        return SupabaseClient.api().getAppointmentsByPatient(
                "eq." + patientId,
                "*,doctor:profiles!doctor_id(*)",
                "appointment_date.asc"
        );
    }

    /** Get appointments for a doctor (with embedded patient details) */
    public Call<List<Appointment>> getAppointmentsForDoctor(String doctorId) {
        return SupabaseClient.api().getAppointmentsByDoctor(
                "eq." + doctorId,
                "*,patient:patients(*)",
                "appointment_date.asc"
        );
    }

    /** Get all appointments for admin */
    public Call<List<Appointment>> getAllAppointments() {
        return SupabaseClient.api().getAllAppointments(
                "*,doctor:profiles!doctor_id(*),patient:patients(*)",
                "appointment_date.desc"
        );
    }

    /** Book a new appointment */
    public Call<List<Appointment>> createAppointment(Appointment appointment) {
        return SupabaseClient.api().createAppointment(appointment);
    }
}
