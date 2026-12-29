package com.carely.hospital;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.LinearLayout;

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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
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

        TextView tvDateEyebrow = findViewById(R.id.tvHomeDateEyebrow);
        if (tvDateEyebrow != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("EEEE, dd 'THÁNG' MM", new Locale("vi", "VN"));
            tvDateEyebrow.setText(sdf.format(new Date()).toUpperCase(Locale.ROOT));
        }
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
                    updateHomeDoctorTeam(response.body());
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
                            List<Appointment> list = (resp2.isSuccessful() && resp2.body() != null) ? resp2.body() : new ArrayList<>();
                            scheduleController.updateAppointments(list);
                            updateHomeNextAppointment(list);
                        }

                        @Override
                        public void onFailure(Call<List<Appointment>> call2, Throwable t) {
                            scheduleController.updateAppointments(new ArrayList<>());
                            updateHomeNextAppointment(new ArrayList<>());
                        }
                    });
                } else {
                    scheduleController.updateAppointments(data);
                    updateHomeNextAppointment(data);
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                scheduleController.updateAppointments(new ArrayList<>());
                updateHomeNextAppointment(new ArrayList<>());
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

    private void updateHomeNextAppointment(List<Appointment> appointments) {
        View container = findViewById(R.id.containerHomeNextAppointment);
        if (container == null) return;

        Appointment nextAppt = null;
        if (appointments != null) {
            for (Appointment appt : appointments) {
                if (!"cancelled".equalsIgnoreCase(appt.getStatus()) && !"completed".equalsIgnoreCase(appt.getStatus())) {
                    nextAppt = appt;
                    break;
                }
            }
        }

        TextView tvHeaderBadge = findViewById(R.id.tvNextApptHeaderBadge);

        if (nextAppt == null) {
            if (tvHeaderBadge != null) tvHeaderBadge.setText("0 lịch hẹn");
            TextView tvDocName = findViewById(R.id.tvNextApptDocName);
            TextView tvSpecialty = findViewById(R.id.tvNextApptSpecialtyTime);
            TextView tvRoom = findViewById(R.id.tvNextApptRoom);
            TextView tvStatus = findViewById(R.id.tvNextApptStatus);
            TextView tvFullDate = findViewById(R.id.tvNextApptFullDate);

            if (tvDocName != null) tvDocName.setText("Chưa có lịch khám sắp tới");
            if (tvSpecialty != null) tvSpecialty.setText("Đặt lịch ngay bên dưới");
            if (tvRoom != null) tvRoom.setText("Carely Hospital");
            if (tvStatus != null) {
                tvStatus.setText("Chưa đặt");
                tvStatus.setTextColor(getColor(R.color.text_muted));
            }
            if (tvFullDate != null) tvFullDate.setText("Hôm nay");
            return;
        }

        if (tvHeaderBadge != null) tvHeaderBadge.setText("01 lịch hẹn");

        String docName = nextAppt.getDoctor() != null ? nextAppt.getDoctor().getFullName() : "BS. Carely";
        String spec = nextAppt.getDoctor() != null ? nextAppt.getDoctor().getDisplaySpecialty() : "Khám tổng quát";
        String room = (nextAppt.getDoctor() != null && nextAppt.getDoctor().getDepartment() != null) ? nextAppt.getDoctor().getDepartment() : "Phòng 302";

        TextView tvDay = findViewById(R.id.tvNextApptDay);
        TextView tvMonth = findViewById(R.id.tvNextApptMonth);
        TextView tvDocName = findViewById(R.id.tvNextApptDocName);
        TextView tvSpecialty = findViewById(R.id.tvNextApptSpecialtyTime);
        TextView tvRoom = findViewById(R.id.tvNextApptRoom);
        TextView tvStatus = findViewById(R.id.tvNextApptStatus);
        TextView tvFullDate = findViewById(R.id.tvNextApptFullDate);

        if (tvDocName != null) tvDocName.setText(docName);
        if (tvSpecialty != null) tvSpecialty.setText(spec + " · " + nextAppt.getDisplayTime());
        if (tvRoom != null) tvRoom.setText(room);

        boolean isConfirmed = "confirmed".equalsIgnoreCase(nextAppt.getStatus());
        if (tvStatus != null) {
            tvStatus.setText(isConfirmed ? "✓ Đã xác nhận" : "⏳ Chờ xác nhận");
            tvStatus.setTextColor(getColor(isConfirmed ? R.color.teal : R.color.amber));
        }

        String fullDateStr = PatientProfileController.parseDateDisplay(nextAppt.getAppointmentDate());
        if (tvFullDate != null) tvFullDate.setText(fullDateStr);

        if (fullDateStr != null && fullDateStr.contains("/")) {
            String[] parts = fullDateStr.split("/");
            if (parts.length >= 2) {
                if (tvDay != null) tvDay.setText(parts[0]);
                if (tvMonth != null) tvMonth.setText("TH" + Integer.parseInt(parts[1]));
            }
        }
    }

    private void updateHomeDoctorTeam(List<Profile> doctors) {
        LinearLayout container = findViewById(R.id.containerHomeDoctorCards);
        if (container == null) return;
        container.removeAllViews();

        if (doctors == null || doctors.isEmpty()) return;

        for (int i = 0; i < doctors.size(); i++) {
            Profile doc = doctors.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(32, 32, 32, 32);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(280, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.setMargins(20, 0, 0, 0);
            card.setLayoutParams(lp);

            View line = new View(this);
            line.setLayoutParams(new LinearLayout.LayoutParams(48, 6));
            line.setBackgroundColor(getColor(R.color.teal));

            TextView tvName = new TextView(this);
            tvName.setText(doc.getFullName());
            tvName.setTextSize(14f);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(getColor(R.color.text_primary));
            tvName.setPadding(0, 16, 0, 0);

            TextView tvSpec = new TextView(this);
            tvSpec.setText(doc.getDisplaySpecialty());
            tvSpec.setTextSize(12f);
            tvSpec.setTypeface(null, Typeface.BOLD);
            tvSpec.setTextColor(getColor(R.color.teal));
            tvSpec.setPadding(0, 8, 0, 0);

            card.addView(line);
            card.addView(tvName);
            card.addView(tvSpec);

            card.setOnClickListener(v -> selectTab("booking"));

            container.addView(card);
        }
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
