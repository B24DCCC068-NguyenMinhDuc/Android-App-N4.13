package com.carely.hospital;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.MedicalRecord;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AppointmentRepository;
import com.carely.hospital.data.repository.DoctorRepository;
import com.carely.hospital.data.repository.PatientRepository;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class PatientActivity extends BaseActivity {

    private ImageView navHomeIcon, navScheduleIcon, navPeopleIcon, navProfileIcon;
    private TextView navHomeLabel, navScheduleLabel, navPeopleLabel, navProfileLabel;

    private View layoutHome, layoutBooking, layoutSchedule, layoutRecords, layoutProfile;

    private SessionManager patientSessionManager;
    private AppointmentRepository appointmentRepository;
    private DoctorRepository doctorRepository;
    private PatientRepository patientRepository;

    private PatientBookingController bookingController;
    private PatientScheduleController scheduleController;
    private PatientRecordsController recordsController;
    private PatientProfileController profileController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient);

        patientSessionManager = new SessionManager(this);
        patientSessionManager.restoreSession();

        appointmentRepository = new AppointmentRepository();
        doctorRepository = new DoctorRepository();
        patientRepository = new PatientRepository();

        profileController = new PatientProfileController(this, patientSessionManager);
        scheduleController = new PatientScheduleController(this, this::loadPatientDataFromSupabase);
        recordsController = new PatientRecordsController(this);
        bookingController = new PatientBookingController(
                this,
                patientSessionManager,
                doctorRepository,
                appointmentRepository,
                () -> {
                    selectTab("schedule");
                    loadPatientDataFromSupabase();
                }
        );

        initViews();
        setupBottomNavigation();
        setupHeaderActions();
        setupHomeActions();
        bookingController.init();

        selectTab("home");
        loadPatientDataFromSupabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        patientSessionManager.restoreSession();
        profileController.updateHeaderIdentity();
        loadPatientDataFromSupabase();
    }

    private void initViews() {
        layoutHome = findViewById(R.id.layoutHome);
        layoutBooking = findViewById(R.id.layoutBooking);
        layoutSchedule = findViewById(R.id.layoutSchedule);
        layoutRecords = findViewById(R.id.layoutRecords);
        layoutProfile = findViewById(R.id.layoutProfile);

        profileController.updateHeaderIdentity();
    }

    private void setupHeaderActions() {
        View notificationBtn = findViewById(R.id.notificationButton);
        if (notificationBtn != null) {
            notificationBtn.setOnClickListener(v -> showToast("Không có thông báo mới"));
        }

        View headerInitials = findViewById(R.id.headerInitials);
        if (headerInitials != null) {
            headerInitials.setOnClickListener(v -> selectTab("profile"));
        }
    }

    private void setupHomeActions() {
        View bookBtn = findViewById(R.id.bookAppointmentButton);
        if (bookBtn != null) {
            bookBtn.setOnClickListener(v -> selectTab("booking"));
        }

        View btnBackBooking = findViewById(R.id.btnBackFromBooking);
        if (btnBackBooking != null) {
            btnBackBooking.setOnClickListener(v -> selectTab("home"));
        }
    }

    private void loadPatientDataFromSupabase() {
        String profileId = patientSessionManager.getUserId();
        if (profileId == null || profileId.isEmpty()) {
            scheduleController.updateAppointments(new ArrayList<>());
            recordsController.updateRecords(new ArrayList<>());
            profileController.updatePatientProfile(null);
            return;
        }

        doctorRepository.getActiveDoctors().enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    bookingController.updateDoctors(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
                // Ignore network glitch
            }
        });

        patientRepository.getPatientByProfileId(profileId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                Patient patient = (response.isSuccessful() && response.body() != null && !response.body().isEmpty())
                        ? response.body().get(0)
                        : null;
                profileController.updatePatientProfile(patient);
                String resolvedPatientId = (patient != null && patient.getId() != null) ? patient.getId() : profileId;
                bookingController.setPatientId(resolvedPatientId);

                fetchAppointmentsAndRecords(resolvedPatientId, profileId);
            }

            @Override
            public void onFailure(Call<List<Patient>> call, Throwable t) {
                profileController.updatePatientProfile(null);
                bookingController.setPatientId(profileId);
                fetchAppointmentsAndRecords(profileId, profileId);
            }
        });
    }

    private void fetchAppointmentsAndRecords(String targetPatientId, String fallbackProfileId) {
        appointmentRepository.getAppointmentsForPatient(targetPatientId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                List<Appointment> data = (response.isSuccessful() && response.body() != null)
                        ? response.body()
                        : new ArrayList<>();
                if (data.isEmpty() && !targetPatientId.equals(fallbackProfileId)) {
                    appointmentRepository.getAppointmentsForPatient(fallbackProfileId).enqueue(new Callback<>() {
                        @Override
                        public void onResponse(Call<List<Appointment>> call2, Response<List<Appointment>> resp2) {
                            scheduleController.updateAppointments((resp2.isSuccessful() && resp2.body() != null) ? resp2.body() : new ArrayList<>());
                        }

                        @Override
                        public void onFailure(Call<List<Appointment>> call2, Throwable t) {
                            scheduleController.updateAppointments(new ArrayList<>());
                        }
                    });
                } else {
                    scheduleController.updateAppointments(data);
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                scheduleController.updateAppointments(new ArrayList<>());
            }
        });

        SupabaseClient.api().getPatientMedicalHistoryRaw("eq." + targetPatientId, "*,doctor:profiles!doctor_id(*),prescriptions(*,prescription_items(*))", "created_at.desc")
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                        List<JsonObject> records = (response.isSuccessful() && response.body() != null)
                                ? response.body()
                                : new ArrayList<>();
                        if (records.isEmpty() && !targetPatientId.equals(fallbackProfileId)) {
                            SupabaseClient.api().getPatientMedicalHistoryRaw("eq." + fallbackProfileId, "*,doctor:profiles!doctor_id(*),prescriptions(*,prescription_items(*))", "created_at.desc")
                                    .enqueue(new Callback<>() {
                                        @Override
                                        public void onResponse(Call<List<JsonObject>> call2, Response<List<JsonObject>> resp2) {
                                            recordsController.updateRecordsRaw((resp2.isSuccessful() && resp2.body() != null) ? resp2.body() : new ArrayList<>());
                                        }

                                        @Override
                                        public void onFailure(Call<List<JsonObject>> call2, Throwable t) {
                                            recordsController.updateRecordsRaw(new ArrayList<>());
                                        }
                                    });
                        } else {
                            recordsController.updateRecordsRaw(records);
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                        recordsController.updateRecordsRaw(new ArrayList<>());
                    }
                });
    }

    @Override
    protected void setupBottomNavigation() {
        navHomeIcon = findViewById(R.id.navHomeIcon);
        navScheduleIcon = findViewById(R.id.navScheduleIcon);
        navPeopleIcon = findViewById(R.id.navPeopleIcon);
        navProfileIcon = findViewById(R.id.navProfileIcon);

        navHomeLabel = findViewById(R.id.navHomeLabel);
        navScheduleLabel = findViewById(R.id.navScheduleLabel);
        navPeopleLabel = findViewById(R.id.navPeopleLabel);
        navProfileLabel = findViewById(R.id.navProfileLabel);

        View navHome = findViewById(R.id.navHome);
        View navSchedule = findViewById(R.id.navSchedule);
        View navPeople = findViewById(R.id.navPeople);
        View navProfile = findViewById(R.id.navProfile);

        if (navHome != null) navHome.setOnClickListener(v -> selectTab("home"));
        if (navSchedule != null) navSchedule.setOnClickListener(v -> selectTab("schedule"));
        if (navPeople != null) navPeople.setOnClickListener(v -> selectTab("records"));
        if (navProfile != null) navProfile.setOnClickListener(v -> selectTab("profile"));
    }

    private void selectTab(String tab) {
        boolean isHome = Objects.equals(tab, "home");
        boolean isBooking = Objects.equals(tab, "booking");
        boolean isSchedule = Objects.equals(tab, "schedule");
        boolean isRecords = Objects.equals(tab, "records");
        boolean isProfile = Objects.equals(tab, "profile");

        int activeColor = getColor(R.color.teal);
        int inactiveColor = getColor(R.color.text_muted);

        if (layoutHome != null) layoutHome.setVisibility(isHome ? View.VISIBLE : View.GONE);
        if (layoutBooking != null) layoutBooking.setVisibility(isBooking ? View.VISIBLE : View.GONE);
        if (layoutSchedule != null) layoutSchedule.setVisibility(isSchedule ? View.VISIBLE : View.GONE);
        if (layoutRecords != null) layoutRecords.setVisibility(isRecords ? View.VISIBLE : View.GONE);
        if (layoutProfile != null) layoutProfile.setVisibility(isProfile ? View.VISIBLE : View.GONE);

        updateNavItem(navHomeIcon, navHomeLabel, isHome, activeColor, inactiveColor);
        updateNavItem(navScheduleIcon, navScheduleLabel, isSchedule || isBooking, activeColor, inactiveColor);
        updateNavItem(navPeopleIcon, navPeopleLabel, isRecords, activeColor, inactiveColor);
        updateNavItem(navProfileIcon, navProfileLabel, isProfile, activeColor, inactiveColor);
    }

    private void updateNavItem(ImageView icon, TextView label, boolean active, int activeColor, int inactiveColor) {
        if (icon != null && label != null) {
            icon.setColorFilter(active ? activeColor : inactiveColor);
            label.setTextColor(active ? activeColor : inactiveColor);
            label.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }
}
