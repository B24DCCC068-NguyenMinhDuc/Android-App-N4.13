package com.carely.hospital.data.repository;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Patient;

import java.util.List;

import retrofit2.Call;

public class PatientRepository {

    /** Find patient record by profile_id */
    public Call<List<Patient>> getPatientByProfileId(String profileId) {
        return SupabaseClient.api().getPatientByProfileId("eq." + profileId, "*");
    }

    /** Get all patients for admin */
    public Call<List<Patient>> getAllPatients() {
        return SupabaseClient.api().getAllPatients("*", "created_at.desc");
    }

    /** Create patient record */
    public Call<List<Patient>> createPatient(Patient patient) {
        return SupabaseClient.api().createPatient(patient);
    }
}
