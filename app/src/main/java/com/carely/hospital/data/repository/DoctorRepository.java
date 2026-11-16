package com.carely.hospital.data.repository;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Profile;

import java.util.List;

import retrofit2.Call;

public class DoctorRepository {

    /** Get active doctors from profiles */
    public Call<List<Profile>> getActiveDoctors() {
        return SupabaseClient.api().getDoctors("eq.doctor", "eq.true", "*");
    }

    /** Get schedules for a doctor */
    public Call<List<DoctorSchedule>> getDoctorSchedules(String doctorId) {
        return SupabaseClient.api().getSchedulesByDoctor("eq." + doctorId, "*,doctor:profiles!doctor_id(*)", "day_of_week.asc");
    }

    /** Create a new schedule entry */
    public Call<List<DoctorSchedule>> createSchedule(DoctorSchedule schedule) {
        return SupabaseClient.api().createSchedule(schedule);
    }
}
