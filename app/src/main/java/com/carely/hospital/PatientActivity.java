package com.carely.hospital;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.MedicalRecord;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AppointmentRepository;
import com.carely.hospital.data.repository.AuthRepository;
import com.carely.hospital.data.repository.DoctorRepository;
import com.carely.hospital.data.repository.PatientRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PatientActivity extends BaseActivity {

    private View layoutHome;
    private View layoutBooking;
    private View layoutSchedule;
    private View layoutRecords;
    private View layoutProfile;

    // Doctor & Specialty selection views
    private LinearLayout containerSpecialtyChips;
    private LinearLayout containerDoctorCards;

    // Booking DatePicker & Schedule views
    private TextView tvSelectedDateFormatted;
    private TextView tvSelectedDateStatus;
    private LinearLayout containerDateChips;
    private TextView tvBookingSummary;
    private EditText etSymptoms;

    // Schedule & Records dynamic containers
    private LinearLayout containerAppointments;
    private LinearLayout containerMedicalRecords;
    private TextView tvMedicalHistoryCount;

    // State
    private Calendar selectedCalendar = Calendar.getInstance();
    private final Set<Integer> doctorAvailableDays = new HashSet<>();
    private final List<Profile> doctorList = new ArrayList<>();
    private final List<String> specialtyList = new ArrayList<>();
    private String selectedSpecialty = "Tất cả";

    private String selectedDoctorName = "BS. Maya Chen";
    private String selectedDoctorId = "d0000000-0000-0000-0000-000000000001";
    private Profile selectedDoctorProfile = null;

    private AuthRepository authRepository;
    private PatientRepository patientRepository;
    private DoctorRepository doctorRepository;
    private AppointmentRepository appointmentRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient);

        authRepository = new AuthRepository();
        patientRepository = new PatientRepository();
        doctorRepository = new DoctorRepository();
        appointmentRepository = new AppointmentRepository();

        // Bind content layout containers
        layoutHome = findViewById(R.id.layoutHome);
        layoutBooking = findViewById(R.id.layoutBooking);
        layoutSchedule = findViewById(R.id.layoutSchedule);
        layoutRecords = findViewById(R.id.layoutRecords);
        layoutProfile = findViewById(R.id.layoutProfile);

        // Bind header controls
        View notificationButton = findViewById(R.id.notificationButton);
        if (notificationButton != null) {
            notificationButton.setOnClickListener(
                    view -> showToast("Không có thông báo mới")
            );
        }

        View headerInitials = findViewById(R.id.headerInitials);
        if (headerInitials != null) {
            headerInitials.setOnClickListener(view -> selectBottomTab("profile"));
        }

        // Setup bottom nav bar
        setupBottomNavigation();

        // Populate user session info immediately
        populateUserData();

        // Fetch latest profile & patient data from Supabase DB
        fetchLatestPatientData();

        // Setup screen listeners
        setupHomeScreen();
        setupBookingScreen();
        setupScheduleScreen();
        setupRecordsScreen();
        setupProfileScreen();

        // Query doctors & specialties from Supabase DB
        fetchDoctorsFromSupabase();
    }

    private void populateUserData() {
        String fullName = sessionManager.getFullName();
        String email = sessionManager.getEmail();
        String phone = sessionManager.getPhone();
        String bloodType = sessionManager.getBloodType();
        String address = sessionManager.getAddress();
        String patientId = sessionManager.getPatientId();
        String userId = sessionManager.getUserId();

        String initials = sessionManager.getInitials();
        if (initials == null || initials.trim().isEmpty()) {
            initials = calculateInitials(fullName, email);
        }

        String displayName = (fullName != null && !fullName.trim().isEmpty())
                ? fullName
                : (!email.isEmpty() ? email.split("@")[0] : "Bệnh nhân");

        // Header Initials
        TextView tvHeaderInitials = findViewById(R.id.headerInitials);
        if (tvHeaderInitials != null) {
            tvHeaderInitials.setText(initials);
        }

        // Home Greeting Name
        TextView tvGreetingName = findViewById(R.id.tvGreetingName);
        if (tvGreetingName != null) {
            String greetingName = extractGreetingName(displayName);
            tvGreetingName.setText("Chào buổi sáng, " + greetingName);
        }

        // Profile screen data
        TextView tvProfileFullName = findViewById(R.id.tvProfileFullName);
        TextView tvProfileAvatarInitials = findViewById(R.id.tvProfileAvatarInitials);
        TextView tvProfileEmail = findViewById(R.id.tvProfileEmail);
        TextView tvProfilePatientId = findViewById(R.id.tvProfilePatientId);
        TextView tvProfilePhone = findViewById(R.id.tvProfilePhone);
        TextView tvProfileBloodType = findViewById(R.id.tvProfileBloodType);
        TextView tvProfileInsuranceNumber = findViewById(R.id.tvProfileInsuranceNumber);

        if (tvProfileFullName != null) {
            tvProfileFullName.setText(displayName);
        }
        if (tvProfileAvatarInitials != null) {
            tvProfileAvatarInitials.setText(initials);
        }
        if (tvProfileEmail != null) {
            tvProfileEmail.setText(!email.isEmpty() ? email : "Chưa cập nhật");
        }
        if (tvProfilePatientId != null) {
            String formattedId = (patientId != null && !patientId.isEmpty())
                    ? "BN-" + patientId.substring(0, Math.min(8, patientId.length())).toUpperCase()
                    : (userId != null && !userId.isEmpty()
                            ? "BN-" + userId.substring(0, Math.min(8, userId.length())).toUpperCase()
                            : "Mã BN: --");
            tvProfilePatientId.setText("Mã bệnh nhân: " + formattedId);
        }
        if (tvProfilePhone != null) {
            tvProfilePhone.setText((phone != null && !phone.trim().isEmpty()) ? phone : "Chưa cập nhật");
        }
        if (tvProfileBloodType != null) {
            tvProfileBloodType.setText((bloodType != null && !bloodType.trim().isEmpty()) ? bloodType : "Chưa cập nhật");
        }
        if (tvProfileInsuranceNumber != null) {
            tvProfileInsuranceNumber.setText((address != null && !address.trim().isEmpty()) ? address : "Chưa cập nhật");
        }
    }

    private String calculateInitials(String fullName, String email) {
        if (fullName != null && !fullName.trim().isEmpty()) {
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length >= 2) {
                return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
            }
            return fullName.substring(0, Math.min(2, fullName.length())).toUpperCase();
        }
        if (email != null && !email.trim().isEmpty()) {
            String namePart = email.split("@")[0];
            return namePart.substring(0, Math.min(2, namePart.length())).toUpperCase();
        }
        return "BN";
    }

    private String extractGreetingName(String name) {
        if (name == null || name.trim().isEmpty()) return "bạn";
        String[] parts = name.trim().split("\\s+");
        if (parts.length > 1) {
            return parts[parts.length - 1];
        }
        return parts[0];
    }

    private void fetchLatestPatientData() {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) return;

        // Fetch Profile from DB
        authRepository.getMyProfile(userId).enqueue(new Callback<List<Profile>>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Profile profile = response.body().get(0);
                    sessionManager.saveProfile(profile);
                    populateUserData();
                }
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
                Log.e("PatientActivity", "Failed to fetch profile: " + t.getMessage());
            }
        });

        // Fetch Patient record from DB
        patientRepository.getPatientByProfileId(userId).enqueue(new Callback<List<Patient>>() {
            @Override
            public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Patient patient = response.body().get(0);
                    sessionManager.savePatient(patient);
                    populateUserData();
                }
            }

            @Override
            public void onFailure(Call<List<Patient>> call, Throwable t) {
                Log.e("PatientActivity", "Failed to fetch patient record: " + t.getMessage());
            }
        });
    }

    // ========================================================================
    // MỤC 1: QUERIES DOCTORS, SPECIALTIES & PROFILES FROM SUPABASE
    // ========================================================================

    private void fetchDoctorsFromSupabase() {
        doctorRepository.getActiveDoctors().enqueue(new Callback<List<Profile>>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    doctorList.clear();
                    doctorList.addAll(response.body());

                    // Build dynamic specialties
                    specialtyList.clear();
                    specialtyList.add("Tất cả");
                    for (Profile doc : doctorList) {
                        String spec = doc.getDisplaySpecialty();
                        if (spec != null && !spec.isEmpty() && !specialtyList.contains(spec)) {
                            specialtyList.add(spec);
                        }
                    }

                    // Select first doctor by default
                    if (!doctorList.isEmpty()) {
                        Profile selected = doctorList.get(0);
                        selectedDoctorId = selected.getId();
                        selectedDoctorName = "BS. " + selected.getFullName();
                    }

                    renderSpecialtyChips();
                    renderDoctorCards();
                    fetchDoctorSchedules(selectedDoctorId);
                }
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
                Log.e("PatientActivity", "Failed to fetch active doctors: " + t.getMessage());
            }
        });
    }

    private void renderSpecialtyChips() {
        if (containerSpecialtyChips == null) return;
        containerSpecialtyChips.removeAllViews();

        float density = getResources().getDisplayMetrics().density;
        int marginPx = (int) (8 * density);
        int paddingHoriz = (int) (18 * density);
        int paddingVert = (int) (10 * density);

        for (int i = 0; i < specialtyList.size(); i++) {
            String spec = specialtyList.get(i);
            boolean isSelected = spec.equals(selectedSpecialty);

            TextView chip = new TextView(this);
            chip.setText(spec);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setPadding(paddingHoriz, paddingVert, paddingHoriz, paddingVert);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            if (i > 0) params.setMarginStart(marginPx);
            chip.setLayoutParams(params);

            if (isSelected) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected);
                chip.setTextColor(Color.WHITE);
                chip.setTypeface(null, Typeface.BOLD);
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_unselected);
                chip.setTextColor(getResources().getColor(R.color.text_muted));
            }

            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                selectedSpecialty = spec;
                renderSpecialtyChips();
                renderDoctorCards();
            });

            containerSpecialtyChips.addView(chip);
        }
    }

    private void renderDoctorCards() {
        if (containerDoctorCards == null) return;
        containerDoctorCards.removeAllViews();

        List<Profile> filteredDoctors = new ArrayList<>();
        if ("Tất cả".equals(selectedSpecialty)) {
            filteredDoctors.addAll(doctorList);
        } else {
            for (Profile d : doctorList) {
                if (selectedSpecialty.equalsIgnoreCase(d.getDisplaySpecialty())) {
                    filteredDoctors.add(d);
                }
            }
        }

        if (filteredDoctors.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText("Không tìm thấy bác sĩ phù hợp");
            emptyText.setTextColor(getResources().getColor(R.color.text_muted));
            emptyText.setPadding(16, 32, 16, 32);
            containerDoctorCards.addView(emptyText);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int marginTop = (int) (10 * density);
        int padding = (int) (14 * density);

        for (Profile doc : filteredDoctors) {
            boolean isSelected = doc.getId().equals(selectedDoctorId);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(padding, padding, padding, padding);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.topMargin = marginTop;
            card.setLayoutParams(params);

            if (isSelected) {
                card.setBackgroundResource(R.drawable.bg_doctor_selected);
            } else {
                card.setBackgroundResource(R.drawable.bg_doctor_unselected);
            }

            // Avatar
            TextView tvAvatar = new TextView(this);
            int avatarSize = (int) (44 * density);
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(avatarSize, avatarSize);
            tvAvatar.setLayoutParams(avatarParams);
            tvAvatar.setBackgroundResource(R.drawable.bg_avatar);
            tvAvatar.setGravity(Gravity.CENTER);
            tvAvatar.setText(doc.getInitials());
            tvAvatar.setTextColor(getResources().getColor(R.color.teal_dark));
            tvAvatar.setTypeface(null, Typeface.BOLD);

            // Info Container
            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            infoParams.setMarginStart((int) (12 * density));
            info.setLayoutParams(infoParams);

            TextView tvName = new TextView(this);
            tvName.setText("BS. " + doc.getFullName());
            tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvSpec = new TextView(this);
            String deptInfo = doc.getDepartment() != null ? doc.getDepartment() : "Chuyên khoa";
            tvSpec.setText(doc.getDisplaySpecialty() + " · " + deptInfo);
            tvSpec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvSpec.setTextColor(getResources().getColor(R.color.text_muted));

            info.addView(tvName);
            info.addView(tvSpec);

            // Check Icon
            ImageView ivCheck = new ImageView(this);
            int iconSize = (int) (22 * density);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
            ivCheck.setLayoutParams(iconParams);
            ivCheck.setImageResource(isSelected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);

            card.addView(tvAvatar);
            card.addView(info);
            card.addView(ivCheck);

            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(v -> {
                selectedDoctorId = doc.getId();
                selectedDoctorName = "BS. " + doc.getFullName();
                renderDoctorCards();
                fetchDoctorSchedules(selectedDoctorId);
            });

            containerDoctorCards.addView(card);
        }
    }

    private void setupHomeScreen() {
        View bookAppointmentButton = findViewById(R.id.bookAppointmentButton);
        if (bookAppointmentButton != null) {
            bookAppointmentButton.setOnClickListener(view -> openBookingScreen());
        }
    }

    private void setupBookingScreen() {
        View btnBackFromBooking = findViewById(R.id.btnBackFromBooking);
        if (btnBackFromBooking != null) {
            btnBackFromBooking.setOnClickListener(view -> showTab("home"));
        }

        containerSpecialtyChips = findViewById(R.id.containerSpecialtyChips);
        containerDoctorCards = findViewById(R.id.containerDoctorCards);

        tvBookingSummary = findViewById(R.id.tvBookingSummary);
        etSymptoms = findViewById(R.id.etSymptoms);

        tvSelectedDateFormatted = findViewById(R.id.tvSelectedDateFormatted);
        tvSelectedDateStatus = findViewById(R.id.tvSelectedDateStatus);
        containerDateChips = findViewById(R.id.containerDateChips);

        View btnOpenDatePicker = findViewById(R.id.btnOpenDatePicker);
        View cardSelectedDate = findViewById(R.id.cardSelectedDate);

        if (btnOpenDatePicker != null) {
            btnOpenDatePicker.setOnClickListener(v -> openDatePickerDialog());
        }
        if (cardSelectedDate != null) {
            cardSelectedDate.setOnClickListener(v -> openDatePickerDialog());
        }

        View btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
        if (btnConfirmBooking != null) {
            btnConfirmBooking.setOnClickListener(view -> performAppointmentBooking());
        }
    }

    // ========================================================================
    // MỤC 2: APPOINTMENT BOOKING BUSINESS LOGIC & SUPABASE CREATION
    // ========================================================================

    private void performAppointmentBooking() {
        String patientId = sessionManager.getPatientId();
        String userId = sessionManager.getUserId();

        if (patientId == null || patientId.isEmpty()) {
            if (userId != null && !userId.isEmpty()) {
                patientRepository.getPatientByProfileId(userId).enqueue(new Callback<List<Patient>>() {
                    @Override
                    public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            Patient p = response.body().get(0);
                            sessionManager.savePatient(p);
                            createAppointmentRecordInSupabase(p.getId());
                        } else {
                            createPatientRecordAndBook(userId);
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Patient>> call, Throwable t) {
                        createPatientRecordAndBook(userId);
                    }
                });
            } else {
                showToast("Vui lòng đăng nhập lại để thực hiện đặt lịch!");
            }
            return;
        }

        createAppointmentRecordInSupabase(patientId);
    }

    private void createPatientRecordAndBook(String userId) {
        Patient newPatient = new Patient();
        newPatient.setProfileId(userId);
        newPatient.setFullName(sessionManager.getFullName());
        newPatient.setPhone(sessionManager.getPhone());

        patientRepository.createPatient(newPatient).enqueue(new Callback<List<Patient>>() {
            @Override
            public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Patient created = response.body().get(0);
                    sessionManager.savePatient(created);
                    createAppointmentRecordInSupabase(created.getId());
                } else {
                    showToast("Không thể tạo hồ sơ bệnh nhân trên hệ thống");
                }
            }

            @Override
            public void onFailure(Call<List<Patient>> call, Throwable t) {
                showToast("Lỗi kết nối khi khởi tạo bệnh nhân: " + t.getMessage());
            }
        });
    }

    private void createAppointmentRecordInSupabase(String patientId) {
        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'10:30:00.000'Z'", Locale.US);
        String appointmentDateStr = isoFormat.format(selectedCalendar.getTime());

        String symptomsText = (etSymptoms != null) ? etSymptoms.getText().toString().trim() : "";
        if (symptomsText.isEmpty()) {
            symptomsText = "Khám bệnh định kỳ";
        }

        Appointment appt = new Appointment();
        appt.setPatientId(patientId);
        appt.setDoctorId(selectedDoctorId);
        appt.setAppointmentDate(appointmentDateStr);
        appt.setQueueNumber(1);
        appt.setStatus("confirmed");
        appt.setReason(symptomsText);

        showToast("Đang gửi yêu cầu đặt lịch...");

        appointmentRepository.createAppointment(appt).enqueue(new Callback<List<Appointment>>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful()) {
                    showToast("Đặt lịch khám thành công với " + selectedDoctorName + "!");
                    if (etSymptoms != null) etSymptoms.setText("");
                    loadPatientAppointments();
                    selectBottomTab("schedule");
                } else {
                    String err = response.message();
                    try {
                        if (response.errorBody() != null) err = response.errorBody().string();
                    } catch (Exception ignored) {}
                    showToast("Đặt lịch thất bại (" + response.code() + "): " + err);
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                showToast("Lỗi mạng khi đặt lịch: " + t.getMessage());
            }
        });
    }

    private void fetchDoctorSchedules(String doctorId) {
        doctorRepository.getDoctorSchedules(doctorId).enqueue(new Callback<List<DoctorSchedule>>() {
            @Override
            public void onResponse(Call<List<DoctorSchedule>> call, Response<List<DoctorSchedule>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    doctorAvailableDays.clear();
                    for (DoctorSchedule s : response.body()) {
                        if (s.getAvailable() == null || s.getAvailable()) {
                            doctorAvailableDays.add(s.getDayOfWeek());
                        }
                    }
                    ensureValidSelectedDate();
                    updateDateSelectionUI();
                } else {
                    // Default shift days if database schedule not populated yet
                    doctorAvailableDays.clear();
                    doctorAvailableDays.add(1); // Monday
                    doctorAvailableDays.add(3); // Wednesday
                    doctorAvailableDays.add(5); // Friday
                    ensureValidSelectedDate();
                    updateDateSelectionUI();
                }
            }

            @Override
            public void onFailure(Call<List<DoctorSchedule>> call, Throwable t) {
                Log.e("PatientActivity", "Failed to fetch doctor schedule: " + t.getMessage());
            }
        });
    }

    private void ensureValidSelectedDate() {
        Calendar today = Calendar.getInstance();
        clearTime(today);

        Calendar cal = (Calendar) selectedCalendar.clone();
        clearTime(cal);

        if (cal.before(today) || !isDoctorAvailableOnDay(getDbDayOfWeek(cal))) {
            Calendar search = (Calendar) today.clone();
            for (int i = 0; i < 30; i++) {
                int dow = getDbDayOfWeek(search);
                if (isDoctorAvailableOnDay(dow)) {
                    selectedCalendar = (Calendar) search.clone();
                    return;
                }
                search.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
    }

    private boolean isDoctorAvailableOnDay(int dbDayOfWeek) {
        if (doctorAvailableDays.isEmpty()) return true;
        return doctorAvailableDays.contains(dbDayOfWeek);
    }

    private void clearTime(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    private void openDatePickerDialog() {
        Calendar today = Calendar.getInstance();
        clearTime(today);

        int year = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                PatientActivity.this,
                (view, yearSelected, monthSelected, dayOfMonthSelected) -> {
                    Calendar pickedCal = Calendar.getInstance();
                    pickedCal.set(yearSelected, monthSelected, dayOfMonthSelected);
                    clearTime(pickedCal);

                    if (pickedCal.before(today)) {
                        showToast("Không thể chọn ngày trong quá khứ!");
                        return;
                    }

                    int dbDow = getDbDayOfWeek(pickedCal);
                    String dayFull = getVietnameseDayOfWeekFull(pickedCal);

                    if (!isDoctorAvailableOnDay(dbDow)) {
                        Toast.makeText(PatientActivity.this,
                                selectedDoctorName + " không có lịch trực vào " + dayFull + ". Vui lòng chọn ngày khác!",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    selectedCalendar = pickedCal;
                    updateDateSelectionUI();
                },
                year, month, day
        );

        datePickerDialog.getDatePicker().setMinDate(today.getTimeInMillis() - 1000);
        datePickerDialog.show();
    }

    private void updateDateSelectionUI() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        String formattedDateOnly = dateFormat.format(selectedCalendar.getTime());
        String dayFull = getVietnameseDayOfWeekFull(selectedCalendar);

        int dbDow = getDbDayOfWeek(selectedCalendar);
        boolean isAvailable = isDoctorAvailableOnDay(dbDow);

        if (tvSelectedDateFormatted != null) {
            tvSelectedDateFormatted.setText(dayFull + ", " + formattedDateOnly);
        }

        if (tvSelectedDateStatus != null) {
            if (isAvailable) {
                tvSelectedDateStatus.setText("✓ " + selectedDoctorName + " có lịch trực vào ngày này");
                tvSelectedDateStatus.setTextColor(getResources().getColor(R.color.teal));
            } else {
                tvSelectedDateStatus.setText("✕ " + selectedDoctorName + " KHÔNG có lịch trực vào ngày này");
                tvSelectedDateStatus.setTextColor(getResources().getColor(R.color.vneid_red));
            }
        }

        if (tvBookingSummary != null) {
            tvBookingSummary.setText(formattedDateOnly + " · 10:30 · " + selectedDoctorName);
        }

        renderDateChips();
    }

    private void renderDateChips() {
        if (containerDateChips == null) return;
        containerDateChips.removeAllViews();

        Calendar today = Calendar.getInstance();
        clearTime(today);

        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (56 * density);
        int heightPx = (int) (64 * density);
        int marginPx = (int) (8 * density);

        for (int i = 0; i < 14; i++) {
            Calendar dayCal = (Calendar) today.clone();
            dayCal.add(Calendar.DAY_OF_MONTH, i);

            int dbDow = getDbDayOfWeek(dayCal);
            boolean isAvailable = isDoctorAvailableOnDay(dbDow);
            boolean isSelected = isSameDay(dayCal, selectedCalendar);

            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(widthPx, heightPx);
            if (i > 0) {
                params.setMarginStart(marginPx);
            }
            chip.setLayoutParams(params);

            TextView tvDow = new TextView(this);
            tvDow.setText(getVietnameseDayOfWeekShort(dayCal));
            tvDow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvDow.setGravity(Gravity.CENTER);

            TextView tvDayNum = new TextView(this);
            tvDayNum.setText(String.valueOf(dayCal.get(Calendar.DAY_OF_MONTH)));
            tvDayNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            tvDayNum.setTypeface(null, Typeface.BOLD);
            tvDayNum.setGravity(Gravity.CENTER);

            chip.addView(tvDow);
            chip.addView(tvDayNum);

            if (isSelected) {
                chip.setBackgroundResource(R.drawable.bg_date_selected);
                tvDow.setTextColor(getResources().getColor(R.color.mint_deep));
                tvDayNum.setTextColor(getResources().getColor(R.color.white));
            } else if (isAvailable) {
                chip.setBackgroundResource(R.drawable.bg_date_unselected);
                tvDow.setTextColor(getResources().getColor(R.color.text_muted));
                tvDayNum.setTextColor(getResources().getColor(R.color.text_primary));
                chip.setClickable(true);
                chip.setFocusable(true);

                final Calendar targetCal = (Calendar) dayCal.clone();
                chip.setOnClickListener(v -> {
                    selectedCalendar = targetCal;
                    updateDateSelectionUI();
                });
            } else {
                chip.setBackgroundResource(R.drawable.bg_date_disabled);
                tvDow.setTextColor(Color.parseColor("#9CA3AF"));
                tvDayNum.setTextColor(Color.parseColor("#9CA3AF"));
                chip.setClickable(true);

                final String dName = selectedDoctorName;
                final String dFull = getVietnameseDayOfWeekFull(dayCal);
                chip.setOnClickListener(v -> Toast.makeText(PatientActivity.this,
                        dName + " không có lịch trực vào " + dFull + "!",
                        Toast.LENGTH_SHORT).show());
            }

            containerDateChips.addView(chip);
        }
    }

    private boolean isSameDay(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
               c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    private int getDbDayOfWeek(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        return (dow == Calendar.SUNDAY) ? 0 : (dow - 1);
    }

    private String getVietnameseDayOfWeekShort(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        switch (dow) {
            case Calendar.MONDAY: return "T2";
            case Calendar.TUESDAY: return "T3";
            case Calendar.WEDNESDAY: return "T4";
            case Calendar.THURSDAY: return "T5";
            case Calendar.FRIDAY: return "T6";
            case Calendar.SATURDAY: return "T7";
            case Calendar.SUNDAY: return "CN";
            default: return "";
        }
    }

    private String getVietnameseDayOfWeekFull(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        switch (dow) {
            case Calendar.MONDAY: return "Thứ Hai";
            case Calendar.TUESDAY: return "Thứ Ba";
            case Calendar.WEDNESDAY: return "Thứ Tư";
            case Calendar.THURSDAY: return "Thứ Năm";
            case Calendar.FRIDAY: return "Thứ Sáu";
            case Calendar.SATURDAY: return "Thứ Bảy";
            case Calendar.SUNDAY: return "Chủ Nhật";
            default: return "";
        }
    }

    // ========================================================================
    // MỤC 3: HIỂN THỊ LỊCH SỬ KHÁM & ĐƠN THUỐC CỦA BỆNH NHÂN ĐĂNG NHẬP
    // ========================================================================

    private void setupScheduleScreen() {
        containerAppointments = findViewById(R.id.containerAppointments);
        loadPatientAppointments();
    }

    private void loadPatientAppointments() {
        String patientId = sessionManager.getPatientId();
        if (patientId == null || patientId.isEmpty()) {
            String userId = sessionManager.getUserId();
            if (userId != null && !userId.isEmpty()) {
                patientRepository.getPatientByProfileId(userId).enqueue(new Callback<List<Patient>>() {
                    @Override
                    public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            Patient p = response.body().get(0);
                            sessionManager.savePatient(p);
                            fetchAppointmentsFromSupabase(p.getId());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Patient>> call, Throwable t) {}
                });
            }
            return;
        }

        fetchAppointmentsFromSupabase(patientId);
    }

    private void fetchAppointmentsFromSupabase(String patientId) {
        appointmentRepository.getAppointmentsForPatient(patientId).enqueue(new Callback<List<Appointment>>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    renderAppointmentsList(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                Log.e("PatientActivity", "Failed to fetch appointments: " + t.getMessage());
            }
        });
    }

    private void renderAppointmentsList(List<Appointment> appointments) {
        if (containerAppointments == null) return;
        containerAppointments.removeAllViews();

        if (appointments.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText("Bạn chưa có lịch hẹn khám nào");
            emptyText.setTextColor(getResources().getColor(R.color.text_muted));
            emptyText.setPadding(16, 32, 16, 32);
            containerAppointments.addView(emptyText);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int marginTop = (int) (14 * density);
        int padding = (int) (16 * density);

        for (Appointment appt : appointments) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_mint_card);
            card.setPadding(padding, padding, padding, padding);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.topMargin = marginTop;
            card.setLayoutParams(cardParams);

            // Row 1: Doctor info & Date Badge
            LinearLayout row1 = new LinearLayout(this);
            row1.setOrientation(LinearLayout.HORIZONTAL);
            row1.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvDateBadge = new TextView(this);
            int badgeWidth = (int) (54 * density);
            int badgeHeight = (int) (60 * density);
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(badgeWidth, badgeHeight);
            tvDateBadge.setLayoutParams(badgeParams);
            tvDateBadge.setBackgroundResource(R.drawable.bg_mint_card);
            tvDateBadge.setGravity(Gravity.CENTER);
            tvDateBadge.setText(appt.getDisplayTime());
            tvDateBadge.setTextColor(getResources().getColor(R.color.teal_dark));
            tvDateBadge.setTypeface(null, Typeface.BOLD);

            LinearLayout doctorInfo = new LinearLayout(this);
            doctorInfo.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams docParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            docParams.setMarginStart((int) (14 * density));
            doctorInfo.setLayoutParams(docParams);

            TextView tvDocName = new TextView(this);
            tvDocName.setText(appt.getDoctorName());
            tvDocName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            tvDocName.setTypeface(null, Typeface.BOLD);
            tvDocName.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvDocSpec = new TextView(this);
            String spec = appt.getDoctor() != null ? appt.getDoctor().getDisplaySpecialty() : "Chuyên khoa";
            tvDocSpec.setText(spec + " · Lịch hẹn #" + appt.getQueueNumber());
            tvDocSpec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvDocSpec.setTextColor(getResources().getColor(R.color.text_muted));

            doctorInfo.addView(tvDocName);
            doctorInfo.addView(tvDocSpec);

            row1.addView(tvDateBadge);
            row1.addView(doctorInfo);

            // Row 2: Date full
            TextView tvFullDate = new TextView(this);
            tvFullDate.setText("Ngày hẹn: " + (appt.getAppointmentDate() != null ? appt.getAppointmentDate().split("T")[0] : "--"));
            tvFullDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tvFullDate.setTypeface(null, Typeface.BOLD);
            tvFullDate.setTextColor(getResources().getColor(R.color.text_primary));
            tvFullDate.setPadding(0, (int) (10 * density), 0, 0);

            // Status Row
            TextView tvStatus = new TextView(this);
            String statusText = "cancelled".equalsIgnoreCase(appt.getStatus()) ? "✕ Đã hủy" : "✓ " + appt.getStatus();
            tvStatus.setText(statusText);
            tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvStatus.setTypeface(null, Typeface.BOLD);
            tvStatus.setTextColor("cancelled".equalsIgnoreCase(appt.getStatus()) ?
                    getResources().getColor(R.color.vneid_red) : getResources().getColor(R.color.teal));
            tvStatus.setPadding(0, (int) (6 * density), 0, 0);

            card.addView(row1);
            card.addView(tvFullDate);
            card.addView(tvStatus);

            containerAppointments.addView(card);
        }
    }

    private void setupRecordsScreen() {
        containerMedicalRecords = findViewById(R.id.containerMedicalRecords);
        tvMedicalHistoryCount = findViewById(R.id.tvMedicalHistoryCount);
        loadPatientMedicalRecords();
    }

    private void loadPatientMedicalRecords() {
        String patientId = sessionManager.getPatientId();
        if (patientId == null || patientId.isEmpty()) return;

        SupabaseClient.api().getMedicalRecordsByPatient("eq." + patientId, "*,doctor:profiles!doctor_id(*)", "created_at.desc")
                .enqueue(new Callback<List<MedicalRecord>>() {
                    @Override
                    public void onResponse(Call<List<MedicalRecord>> call, Response<List<MedicalRecord>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            renderMedicalRecordsList(response.body());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<MedicalRecord>> call, Throwable t) {
                        Log.e("PatientActivity", "Failed to fetch medical records: " + t.getMessage());
                    }
                });
    }

    private void renderMedicalRecordsList(List<MedicalRecord> records) {
        if (containerMedicalRecords == null) return;
        containerMedicalRecords.removeAllViews();

        if (tvMedicalHistoryCount != null) {
            tvMedicalHistoryCount.setText(records.size() + " lần khám");
        }

        if (records.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText("Chưa có dữ liệu lịch sử khám bệnh");
            emptyText.setTextColor(getResources().getColor(R.color.text_muted));
            emptyText.setPadding(16, 32, 16, 32);
            containerMedicalRecords.addView(emptyText);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int marginTop = (int) (12 * density);
        int padding = (int) (16 * density);

        for (MedicalRecord rec : records) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_mint_card);
            card.setPadding(padding, padding, padding, padding);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.topMargin = marginTop;
            card.setLayoutParams(cardParams);

            TextView tvHeader = new TextView(this);
            tvHeader.setText("CHẨN ĐOÁN");
            tvHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvHeader.setTypeface(null, Typeface.BOLD);
            tvHeader.setTextColor(getResources().getColor(R.color.text_muted));

            TextView tvDiag = new TextView(this);
            tvDiag.setText(rec.getDiagnosis());
            tvDiag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            tvDiag.setTypeface(null, Typeface.BOLD);
            tvDiag.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvNotes = new TextView(this);
            String noteStr = (rec.getNotes() != null && !rec.getNotes().isEmpty()) ? rec.getNotes() : "Đã hoàn tất điều trị";
            tvNotes.setText("Lời dặn: " + noteStr);
            tvNotes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvNotes.setTextColor(getResources().getColor(R.color.text_muted));
            tvNotes.setPadding(0, 8, 0, 0);

            card.addView(tvHeader);
            card.addView(tvDiag);
            card.addView(tvNotes);

            containerMedicalRecords.addView(card);
        }
    }

    private void setupProfileScreen() {
        View btnLogout = findViewById(R.id.btnProfileLogout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> logout());
        }

        View btnSecurity = findViewById(R.id.btnSettingSecurity);
        if (btnSecurity != null) {
            btnSecurity.setOnClickListener(v -> showToast("Bảo mật tài khoản sẽ phát triển ở phiên bản tiếp theo"));
        }

        View btnNotif = findViewById(R.id.btnSettingNotifications);
        if (btnNotif != null) {
            btnNotif.setOnClickListener(v -> showToast("Cài đặt thông báo"));
        }

        View btnHelp = findViewById(R.id.btnSettingHelp);
        if (btnHelp != null) {
            btnHelp.setOnClickListener(v -> showToast("Trợ giúp & hỗ trợ: Hotline 1900 1234"));
        }
    }

    private void openBookingScreen() {
        showTab("booking");
    }

    @Override
    protected void onBottomTabSelected(String tab) {
        showTab(tab);
    }

    private void showTab(String tabKey) {
        if (layoutHome != null) layoutHome.setVisibility(View.GONE);
        if (layoutBooking != null) layoutBooking.setVisibility(View.GONE);
        if (layoutSchedule != null) layoutSchedule.setVisibility(View.GONE);
        if (layoutRecords != null) layoutRecords.setVisibility(View.GONE);
        if (layoutProfile != null) layoutProfile.setVisibility(View.GONE);

        switch (tabKey) {
            case "booking":
                if (layoutBooking != null) layoutBooking.setVisibility(View.VISIBLE);
                break;
            case "schedule":
                if (layoutSchedule != null) layoutSchedule.setVisibility(View.VISIBLE);
                loadPatientAppointments();
                break;
            case "people":
            case "records":
                if (layoutRecords != null) layoutRecords.setVisibility(View.VISIBLE);
                loadPatientMedicalRecords();
                break;
            case "profile":
                if (layoutProfile != null) layoutProfile.setVisibility(View.VISIBLE);
                break;
            case "home":
            default:
                if (layoutHome != null) layoutHome.setVisibility(View.VISIBLE);
                break;
        }
    }
}