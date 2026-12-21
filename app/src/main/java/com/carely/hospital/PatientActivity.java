package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.MedicalRecord;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AppointmentRepository;
import com.carely.hospital.data.repository.DoctorRepository;
import com.carely.hospital.data.repository.PatientRepository;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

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

    private List<Appointment> patientAppointments = new ArrayList<>();
    private List<Profile> availableDoctors = new ArrayList<>();
    private List<MedicalRecord> patientRecords = new ArrayList<>();
    private Patient currentPatientProfile = null;

    private String selectedDoctorId = null;
    private String selectedDateStr = null;
    private final String selectedTimeSlot = "10:30";
    private Calendar selectedCalendar = Calendar.getInstance();

    private final Map<String, List<DoctorSchedule>> doctorSchedulesMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient);

        patientSessionManager = new SessionManager(this);
        patientSessionManager.restoreSession();

        appointmentRepository = new AppointmentRepository();
        doctorRepository = new DoctorRepository();
        patientRepository = new PatientRepository();

        initViews();
        setupBottomNavigation();
        setupHeaderActions();
        setupHomeActions();
        setupBookingForm();

        selectTab("home");
        loadPatientDataFromSupabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        patientSessionManager.restoreSession();
        updateHeaderUserInitials();
        loadPatientDataFromSupabase();
    }

    private void initViews() {
        layoutHome = findViewById(R.id.layoutHome);
        layoutBooking = findViewById(R.id.layoutBooking);
        layoutSchedule = findViewById(R.id.layoutSchedule);
        layoutRecords = findViewById(R.id.layoutRecords);
        layoutProfile = findViewById(R.id.layoutProfile);

        updateHeaderUserInitials();
    }

    private void updateHeaderUserInitials() {
        TextView tvHeaderInitials = findViewById(R.id.headerInitials);
        if (tvHeaderInitials != null) {
            String fullName = patientSessionManager.getFullName();
            String initials = getInitials(fullName);
            tvHeaderInitials.setText(initials);
        }

        TextView tvGreetingName = findViewById(R.id.tvGreetingName);
        if (tvGreetingName != null) {
            String fullName = patientSessionManager.getFullName();
            if (fullName != null && !fullName.trim().isEmpty()) {
                tvGreetingName.setText("Chào buổi sáng, " + getFirstName(fullName));
            } else {
                tvGreetingName.setText("Chào buổi sáng");
            }
        }
    }

    private String getFirstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        String[] parts = fullName.trim().split("\\s+");
        return parts[parts.length - 1];
    }

    private String getInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "BN";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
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
        String patientId = patientSessionManager.getUserId();
        if (patientId == null || patientId.isEmpty()) {
            bindScheduleList();
            bindMedicalRecordsList();
            bindProfileData();
            return;
        }

        appointmentRepository.getAppointmentsForPatient(patientId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    patientAppointments = response.body();
                } else {
                    patientAppointments = new ArrayList<>();
                }
                bindScheduleList();
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                patientAppointments = new ArrayList<>();
                bindScheduleList();
            }
        });

        doctorRepository.getActiveDoctors().enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    availableDoctors = response.body();
                    loadDoctorSchedulesForBooking();
                }
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
            }
        });

        patientRepository.getPatientByProfileId(patientId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    currentPatientProfile = response.body().get(0);
                } else {
                    currentPatientProfile = null;
                }
                bindProfileData();
            }

            @Override
            public void onFailure(Call<List<Patient>> call, Throwable t) {
                currentPatientProfile = null;
                bindProfileData();
            }
        });
    }

    private void loadDoctorSchedulesForBooking() {
        if (availableDoctors.isEmpty()) return;
        doctorSchedulesMap.clear();

        for (Profile doc : availableDoctors) {
            final String docId = doc.getId();
            doctorRepository.getDoctorSchedules(docId).enqueue(new Callback<>() {
                @Override
                public void onResponse(Call<List<DoctorSchedule>> call, Response<List<DoctorSchedule>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        doctorSchedulesMap.put(docId, response.body());
                    } else {
                        doctorSchedulesMap.put(docId, new ArrayList<>());
                    }
                    if (docId.equals(selectedDoctorId)) {
                        updateBookingScheduleNotice();
                    }
                }

                @Override
                public void onFailure(Call<List<DoctorSchedule>> call, Throwable t) {
                    doctorSchedulesMap.put(docId, new ArrayList<>());
                }
            });
        }
        bindDoctorSelectionList();
    }

    private void bindScheduleList() {
        LinearLayout container = findViewById(R.id.containerAppointments);
        TextView tvTabUpcoming = findViewById(R.id.btnTabUpcoming);
        TextView tvTabCompleted = findViewById(R.id.btnTabCompleted);

        if (container == null) return;
        container.removeAllViews();

        List<Appointment> upcoming = new ArrayList<>();
        List<Appointment> completed = new ArrayList<>();

        for (Appointment appt : patientAppointments) {
            if ("completed".equalsIgnoreCase(appt.getStatus()) || "cancelled".equalsIgnoreCase(appt.getStatus())) {
                completed.add(appt);
            } else {
                upcoming.add(appt);
            }
        }

        if (tvTabUpcoming != null) tvTabUpcoming.setText("Sắp tới (" + upcoming.size() + ")");
        if (tvTabCompleted != null) tvTabCompleted.setText("Đã khám (" + completed.size() + ")");

        if (upcoming.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("Bạn chưa có lịch khám sắp tới nào.");
            emptyView.setTextColor(getColor(R.color.text_muted));
            emptyView.setPadding(0, 48, 0, 48);
            emptyView.setGravity(Gravity.CENTER);
            container.addView(emptyView);
            return;
        }

        for (Appointment appt : upcoming) {
            container.addView(createPatientAppointmentCard(appt));
        }
    }

    private View createPatientAppointmentCard(Appointment appt) {
        LinearLayout card = new LinearLayout(this);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(36, 36, 36, 36);

        LinearLayout.LayoutParams marginLp = (LinearLayout.LayoutParams) card.getLayoutParams();
        marginLp.topMargin = 28;
        card.setLayoutParams(marginLp);

        String docName = appt.getDoctor() != null ? appt.getDoctor().getFullName() : "Bác sĩ Carely";
        String timeDisplay = appt.getDisplayTime();
        String dateDisplay = parseDateDisplay(appt.getAppointmentDate());

        TextView tvDoc = new TextView(this);
        tvDoc.setText(docName);
        tvDoc.setTextSize(16f);
        tvDoc.setTypeface(null, Typeface.BOLD);
        tvDoc.setTextColor(getColor(R.color.text_primary));

        TextView tvTime = new TextView(this);
        tvTime.setText("Lịch hẹn: " + dateDisplay + " · " + timeDisplay);
        tvTime.setTextSize(14f);
        tvTime.setTextColor(getColor(R.color.teal_dark));
        tvTime.setPadding(0, 8, 0, 0);

        TextView tvStatus = new TextView(this);
        boolean isConfirmed = "confirmed".equalsIgnoreCase(appt.getStatus());
        tvStatus.setText(isConfirmed ? "✓ Đã xác nhận" : "⏳ Chờ xác nhận");
        tvStatus.setTextColor(getColor(isConfirmed ? R.color.teal : R.color.amber));
        tvStatus.setTextSize(13f);
        tvStatus.setTypeface(null, Typeface.BOLD);
        tvStatus.setPadding(0, 12, 0, 0);

        TextView btnCancel = new TextView(this);
        btnCancel.setText("Hủy lịch hẹn");
        btnCancel.setTextColor(getColor(R.color.coral));
        btnCancel.setTextSize(13f);
        btnCancel.setPadding(0, 16, 0, 0);
        btnCancel.setOnClickListener(v -> cancelAppointment(appt.getId()));

        card.addView(tvDoc);
        card.addView(tvTime);
        card.addView(tvStatus);
        card.addView(btnCancel);

        return card;
    }

    private void cancelAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isEmpty()) return;

        Appointment body = new Appointment();
        body.setStatus("cancelled");

        SupabaseClient.api().updateAppointmentStatus("eq." + appointmentId, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    showToast("Đã hủy lịch hẹn thành công");
                    loadPatientDataFromSupabase();
                } else {
                    showToast("Không thể hủy lịch hẹn: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                showToast("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    private void bindMedicalRecordsList() {
        LinearLayout container = findViewById(R.id.containerMedicalRecords);
        TextView tvCount = findViewById(R.id.tvMedicalHistoryCount);

        if (container == null) return;
        container.removeAllViews();

        if (tvCount != null) {
            tvCount.setText(patientRecords.size() + " lần khám");
        }

        if (patientRecords.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("Bạn chưa có lịch sử khám bệnh nào.");
            emptyView.setTextColor(getColor(R.color.text_muted));
            emptyView.setPadding(0, 48, 0, 48);
            emptyView.setGravity(Gravity.CENTER);
            container.addView(emptyView);
            return;
        }

        for (MedicalRecord rec : patientRecords) {
            container.addView(createMedicalRecordCard(rec));
        }
    }

    private View createMedicalRecordCard(MedicalRecord rec) {
        LinearLayout card = new LinearLayout(this);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(36, 36, 36, 36);

        LinearLayout.LayoutParams marginLp = (LinearLayout.LayoutParams) card.getLayoutParams();
        marginLp.topMargin = 28;
        card.setLayoutParams(marginLp);

        String docName = "BS. Maya Chen";
        String diag = rec.getDiagnosis() != null ? rec.getDiagnosis() : "Chẩn đoán tổng quát";
        String notes = rec.getNotes() != null ? rec.getNotes() : "";
        String dateDisplay = parseDateDisplay(rec.getCreatedAt());

        TextView tvDiagLabel = new TextView(this);
        tvDiagLabel.setText("CHẨN ĐOÁN");
        tvDiagLabel.setTextSize(11f);
        tvDiagLabel.setTextColor(getColor(R.color.text_muted));

        TextView tvDiag = new TextView(this);
        tvDiag.setText(diag);
        tvDiag.setTextSize(16f);
        tvDiag.setTypeface(null, Typeface.BOLD);
        tvDiag.setTextColor(getColor(R.color.text_primary));

        TextView tvDoc = new TextView(this);
        tvDoc.setText("Bác sĩ: " + docName + " · " + dateDisplay);
        tvDoc.setTextSize(13f);
        tvDoc.setTextColor(getColor(R.color.teal_dark));
        tvDoc.setPadding(0, 8, 0, 0);

        card.addView(tvDiagLabel);
        card.addView(tvDiag);
        card.addView(tvDoc);

        if (!notes.isEmpty()) {
            TextView tvNotes = new TextView(this);
            tvNotes.setText("Lời dặn: " + notes);
            tvNotes.setTextSize(13f);
            tvNotes.setTextColor(getColor(R.color.text_muted));
            tvNotes.setPadding(0, 8, 0, 0);
            card.addView(tvNotes);
        }

        return card;
    }

    private void bindProfileData() {
        String fullName = patientSessionManager.getFullName();
        String initials = getInitials(fullName);
        String patientCode = patientSessionManager.getUserId();
        if (patientCode != null && patientCode.length() > 8) {
            patientCode = "BN-" + patientCode.substring(0, 8).toUpperCase(Locale.ROOT);
        } else if (patientCode == null) {
            patientCode = "BN-202604";
        }

        TextView tvAvatar = findViewById(R.id.tvProfileAvatarInitials);
        if (tvAvatar != null) tvAvatar.setText(initials);

        TextView tvName = findViewById(R.id.tvProfileFullName);
        if (tvName != null) tvName.setText(fullName != null ? fullName : "Bệnh nhân");

        TextView tvCode = findViewById(R.id.tvProfilePatientId);
        if (tvCode != null) tvCode.setText("Mã bệnh nhân: " + patientCode);

        TextView tvPhone = findViewById(R.id.tvProfilePhone);
        if (tvPhone != null) {
            String phone = (currentPatientProfile != null && currentPatientProfile.getPhone() != null)
                    ? currentPatientProfile.getPhone() : "Chưa cập nhật";
            tvPhone.setText(phone);
        }

        TextView tvEmail = findViewById(R.id.tvProfileEmail);
        if (tvEmail != null) {
            String email = patientSessionManager.getEmail();
            tvEmail.setText(email != null ? email : "Chưa cập nhật");
        }

        TextView tvBlood = findViewById(R.id.tvProfileBloodType);
        if (tvBlood != null) {
            String blood = (currentPatientProfile != null && currentPatientProfile.getBloodType() != null)
                    ? currentPatientProfile.getBloodType() : "Chưa cập nhật";
            tvBlood.setText(blood);
        }

        TextView tvInsurance = findViewById(R.id.tvProfileInsuranceNumber);
        if (tvInsurance != null) {
            tvInsurance.setText("BH-884920192");
        }

        TextView btnLogout = findViewById(R.id.btnProfileLogout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> logoutPatient());
        }
    }

    private void logoutPatient() {
        patientSessionManager.clearSession();
        showToast("Đã đăng xuất khỏi tài khoản");
        Intent loginIntent = new Intent(PatientActivity.this, LoginActivity.class);
        loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
        finish();
    }

    private void setupBookingForm() {
        selectedCalendar = Calendar.getInstance();
        selectedCalendar.add(Calendar.DAY_OF_MONTH, 1);
        updateSelectedDateText();

        View btnDatePicker = findViewById(R.id.btnOpenDatePicker);
        if (btnDatePicker != null) {
            btnDatePicker.setOnClickListener(v -> showDatePickerDialog());
        }

        View cardSelectedDate = findViewById(R.id.cardSelectedDate);
        if (cardSelectedDate != null) {
            cardSelectedDate.setOnClickListener(v -> showDatePickerDialog());
        }

        TextView btnConfirm = findViewById(R.id.btnConfirmBooking);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> submitBookingToSupabase());
        }

        bindDoctorSelectionList();
    }

    private void showDatePickerDialog() {
        int year = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            selectedCalendar.set(Calendar.YEAR, y);
            selectedCalendar.set(Calendar.MONTH, m);
            selectedCalendar.set(Calendar.DAY_OF_MONTH, d);
            updateSelectedDateText();
        }, year, month, day);

        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void updateSelectedDateText() {
        SimpleDateFormat sdfFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        selectedDateStr = sdfFormat.format(selectedCalendar.getTime());

        SimpleDateFormat sdfDisplay = new SimpleDateFormat("EEEE, 'Ngày' dd/MM/yyyy", new Locale("vi", "VN"));
        String display = sdfDisplay.format(selectedCalendar.getTime());

        TextView tvFormatted = findViewById(R.id.tvSelectedDateFormatted);
        if (tvFormatted != null) tvFormatted.setText(display);

        updateBookingScheduleNotice();
        updateBookingSummaryText();
    }

    private void updateBookingScheduleNotice() {
        TextView tvStatus = findViewById(R.id.tvSelectedDateStatus);
        if (tvStatus == null) return;

        if (selectedDoctorId == null) {
            tvStatus.setText("Vui lòng chọn bác sĩ để kiểm tra lịch trực");
            tvStatus.setTextColor(getColor(R.color.text_muted));
            return;
        }

        int dayOfWeek = selectedCalendar.get(Calendar.DAY_OF_WEEK);
        int dbDayOfWeek = (dayOfWeek == Calendar.SUNDAY) ? 0 : (dayOfWeek - Calendar.MONDAY + 1);

        List<DoctorSchedule> schedules = doctorSchedulesMap.get(selectedDoctorId);
        boolean hasSchedule = false;

        if (schedules != null) {
            for (DoctorSchedule s : schedules) {
                if (s.getDayOfWeek() == dbDayOfWeek) {
                    hasSchedule = true;
                    break;
                }
            }
        }

        if (hasSchedule) {
            tvStatus.setText("✓ Bác sĩ có lịch trực vào ngày này");
            tvStatus.setTextColor(getColor(R.color.teal));
        } else {
            tvStatus.setText("⚠️ Bác sĩ chưa đăng ký lịch trực ngày này");
            tvStatus.setTextColor(getColor(R.color.amber));
        }
    }

    private void bindDoctorSelectionList() {
        LinearLayout container = findViewById(R.id.containerDoctorCards);
        if (container == null) return;
        container.removeAllViews();

        if (availableDoctors.isEmpty()) {
            Profile defaultDoc = new Profile();
            defaultDoc.setId("doc-default");
            defaultDoc.setFullName("BS. Maya Chen");
            defaultDoc.setRole("doctor");
            availableDoctors.add(defaultDoc);
        }

        if (selectedDoctorId == null) {
            selectedDoctorId = availableDoctors.get(0).getId();
        }

        for (Profile doc : availableDoctors) {
            container.addView(createDoctorCardView(doc));
        }

        updateBookingSummaryText();
    }

    private View createDoctorCardView(Profile doc) {
        boolean isSelected = doc.getId().equals(selectedDoctorId);

        LinearLayout card = new LinearLayout(this);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(32, 28, 32, 28);
        card.setBackgroundResource(isSelected ? R.drawable.bg_doctor_selected : R.drawable.bg_doctor_unselected);

        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) card.getLayoutParams();
        lp.topMargin = 16;
        card.setLayoutParams(lp);

        TextView tvAvatar = new TextView(this);
        tvAvatar.setLayoutParams(new LinearLayout.LayoutParams(88, 88));
        tvAvatar.setBackgroundResource(R.drawable.bg_avatar);
        tvAvatar.setGravity(Gravity.CENTER);
        tvAvatar.setText(getInitials(doc.getFullName()));
        tvAvatar.setTextColor(getColor(R.color.teal_dark));
        tvAvatar.setTypeface(null, Typeface.BOLD);

        LinearLayout info = new LinearLayout(this);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(24, 0, 0, 0);

        TextView tvName = new TextView(this);
        tvName.setText(doc.getFullName());
        tvName.setTextSize(15f);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(getColor(R.color.text_primary));

        TextView tvDept = new TextView(this);
        tvDept.setText("Khoa Nội tổng quát · Phòng 302");
        tvDept.setTextSize(12f);
        tvDept.setTextColor(getColor(R.color.text_muted));

        info.addView(tvName);
        info.addView(tvDept);

        ImageView ivCheck = new ImageView(this);
        ivCheck.setLayoutParams(new LinearLayout.LayoutParams(48, 48));
        ivCheck.setImageResource(isSelected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);

        card.addView(tvAvatar);
        card.addView(info);
        card.addView(ivCheck);

        card.setOnClickListener(v -> {
            selectedDoctorId = doc.getId();
            bindDoctorSelectionList();
            updateBookingScheduleNotice();
        });

        return card;
    }

    private void updateBookingSummaryText() {
        TextView tvSummary = findViewById(R.id.tvBookingSummary);
        if (tvSummary == null) return;

        String docName = "Bác sĩ";
        for (Profile p : availableDoctors) {
            if (p.getId().equals(selectedDoctorId)) {
                docName = p.getFullName();
                break;
            }
        }

        String dateFormatted = selectedDateStr != null ? selectedDateStr : "";
        tvSummary.setText(dateFormatted + " · " + selectedTimeSlot + " · " + docName);
    }

    private void submitBookingToSupabase() {
        String patientId = patientSessionManager.getUserId();
        if (patientId == null || patientId.isEmpty()) {
            showToast("Vui lòng đăng nhập để đặt lịch");
            return;
        }

        if (selectedDoctorId == null) {
            showToast("Vui lòng chọn bác sĩ khám");
            return;
        }

        EditText etSymptoms = findViewById(R.id.etSymptoms);
        String symptoms = etSymptoms != null ? etSymptoms.getText().toString().trim() : "";

        String fullIsoDateTime = selectedDateStr + "T" + selectedTimeSlot + ":00Z";

        Appointment newAppt = new Appointment();
        newAppt.setPatientId(patientId);
        newAppt.setDoctorId(selectedDoctorId);
        newAppt.setAppointmentDate(fullIsoDateTime);
        newAppt.setStatus("pending");
        newAppt.setReason(symptoms.isEmpty() ? "Đặt lịch khám tổng quát" : symptoms);

        appointmentRepository.createAppointment(newAppt).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful()) {
                    showToast("🎉 Đặt lịch khám thành công!");
                    if (etSymptoms != null) etSymptoms.setText("");
                    selectTab("schedule");
                    loadPatientDataFromSupabase();
                } else {
                    showToast("Không thể đặt lịch: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                showToast("Lỗi đặt lịch: " + t.getMessage());
            }
        });
    }

    private String parseDateDisplay(String isoDateStr) {
        if (isoDateStr == null || isoDateStr.isEmpty()) return "Hôm nay";
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date parsed = isoFormat.parse(isoDateStr);
            if (parsed != null) {
                SimpleDateFormat outFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                return outFormat.format(parsed);
            }
        } catch (ParseException ignored) {
        }
        if (isoDateStr.contains("T")) return isoDateStr.split("T")[0];
        return isoDateStr;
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
        boolean isHome = tab.equals("home");
        boolean isBooking = tab.equals("booking");
        boolean isSchedule = tab.equals("schedule");
        boolean isRecords = tab.equals("records");
        boolean isProfile = tab.equals("profile");

        int activeColor = getColor(R.color.teal);
        int inactiveColor = getColor(R.color.text_muted);

        if (layoutHome != null) layoutHome.setVisibility(isHome ? View.VISIBLE : View.GONE);
        if (layoutBooking != null) layoutBooking.setVisibility(isBooking ? View.VISIBLE : View.GONE);
        if (layoutSchedule != null) layoutSchedule.setVisibility(isSchedule ? View.VISIBLE : View.GONE);
        if (layoutRecords != null) layoutRecords.setVisibility(isRecords ? View.VISIBLE : View.GONE);
        if (layoutProfile != null) layoutProfile.setVisibility(isProfile ? View.VISIBLE : View.GONE);

        if (navHomeIcon != null && navHomeLabel != null) {
            navHomeIcon.setColorFilter(isHome ? activeColor : inactiveColor);
            navHomeLabel.setTextColor(isHome ? activeColor : inactiveColor);
            navHomeLabel.setTypeface(null, isHome ? Typeface.BOLD : Typeface.NORMAL);
        }

        if (navScheduleIcon != null && navScheduleLabel != null) {
            navScheduleIcon.setColorFilter(isSchedule || isBooking ? activeColor : inactiveColor);
            navScheduleLabel.setTextColor(isSchedule || isBooking ? activeColor : inactiveColor);
            navScheduleLabel.setTypeface(null, isSchedule || isBooking ? Typeface.BOLD : Typeface.NORMAL);
        }

        if (navPeopleIcon != null && navPeopleLabel != null) {
            navPeopleIcon.setColorFilter(isRecords ? activeColor : inactiveColor);
            navPeopleLabel.setTextColor(isRecords ? activeColor : inactiveColor);
            navPeopleLabel.setTypeface(null, isRecords ? Typeface.BOLD : Typeface.NORMAL);
        }

        if (navProfileIcon != null && navProfileLabel != null) {
            navProfileIcon.setColorFilter(isProfile ? activeColor : inactiveColor);
            navProfileLabel.setTextColor(isProfile ? activeColor : inactiveColor);
            navProfileLabel.setTypeface(null, isProfile ? Typeface.BOLD : Typeface.NORMAL);
        }
    }
}
