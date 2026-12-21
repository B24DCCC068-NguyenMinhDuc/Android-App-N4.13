package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.repository.AppointmentRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class DoctorActivity extends Activity {

    private static final long ONE_HOUR_MILLIS = 60L * 60L * 1000L;

    private ImageView navHomeIcon, navScheduleIcon, navExamIcon, navPeopleIcon, navProfileIcon;
    private TextView navHomeLabel, navScheduleLabel, navExamLabel, navPeopleLabel, navProfileLabel;
    private View tabHomeContent, tabScheduleContent, tabWaitingContent, tabPatientsContent, tabProfileContent;

    private SessionManager sessionManager;
    private AppointmentRepository appointmentRepository;
    private DoctorProfileController profileController;
    private DoctorScheduleController scheduleController;
    private DoctorPatientsController patientsController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor);

        sessionManager = new SessionManager(this);
        sessionManager.restoreSession();
        appointmentRepository = new AppointmentRepository();

        DoctorApiHelper apiHelper = new DoctorApiHelper(sessionManager);
        profileController = new DoctorProfileController(this, sessionManager, apiHelper);
        scheduleController = new DoctorScheduleController(this, sessionManager, apiHelper, profileController.getRoom());
        patientsController = new DoctorPatientsController(this, apiHelper, this::openExamScreen);
        scheduleController.setOnRoomResolvedListener(room -> {
            profileController.setRoom(room);
            profileController.bindIdentityUI();
            updateDashboardOverview();
        });

        tabHomeContent = findViewById(R.id.tabHomeContent);
        tabScheduleContent = findViewById(R.id.tabScheduleContent);
        tabWaitingContent = findViewById(R.id.tabWaitingContent);
        tabPatientsContent = findViewById(R.id.tabPatientsContent);
        tabProfileContent = findViewById(R.id.tabProfileContent);

        updateRealDashboardDate();

        View registerScheduleButton = findViewById(R.id.registerScheduleButton);
        if (registerScheduleButton != null) {
            registerScheduleButton.setOnClickListener(view -> selectBottomTab("schedule"));
        }

        View btnStartNextExam = findViewById(R.id.btnStartNextExam);
        if (btnStartNextExam != null) {
            btnStartNextExam.setOnClickListener(view -> {
                List<Appointment> waiting = getTodayWaitingAppointments();
                if (!waiting.isEmpty()) {
                    openExamScreen(waiting.get(0));
                } else {
                    Toast.makeText(this, "Hiện không có lịch hẹn chờ khám", Toast.LENGTH_SHORT).show();
                }
            });
        }

        View notificationButton = findViewById(R.id.notificationButton);
        if (notificationButton != null) {
            notificationButton.setOnClickListener(view -> showNotificationsDialog());
        }

        setupBottomNavigation();
        profileController.init(() -> selectBottomTab("profile"));
        patientsController.init();
        scheduleController.init();
        updateDashboardOverview();
        loadDataFromSupabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateRealDashboardDate();
        profileController.bindIdentityUI();
        profileController.syncFromSupabase();
        loadDataFromSupabase();
    }

    private void updateRealDashboardDate() {
        TextView tvDate = findViewById(R.id.tvDoctorDashboardDate);
        if (tvDate == null) return;

        Calendar now = Calendar.getInstance();
        String dayName = DoctorScheduleController.getVietnameseDayOfWeek(now.get(Calendar.DAY_OF_WEEK)).toUpperCase(Locale.ROOT);
        int dayOfMonth = now.get(Calendar.DAY_OF_MONTH);
        int month = now.get(Calendar.MONTH) + 1;
        tvDate.setText(dayName + ", " + dayOfMonth + " THÁNG " + month);
    }

    private void loadDataFromSupabase() {
        String doctorId = sessionManager.getUserId();
        if (doctorId == null || doctorId.isEmpty()) {
            patientsController.updateFromAppointments(new ArrayList<>());
            updateDashboardOverview();
            scheduleController.loadFromSupabase();
            return;
        }

        appointmentRepository.getAppointmentsForDoctor(doctorId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (!response.isSuccessful()) {
                    Toast.makeText(DoctorActivity.this,
                            "Lỗi tải lịch hẹn (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
                List<Appointment> data = (response.isSuccessful() && response.body() != null)
                        ? response.body()
                        : new ArrayList<>();
                patientsController.updateFromAppointments(data);
                updateDashboardOverview();
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                Toast.makeText(DoctorActivity.this,
                        "Lỗi kết nối máy chủ: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                patientsController.updateFromAppointments(new ArrayList<>());
                updateDashboardOverview();
            }
        });

        scheduleController.loadFromSupabase();
    }

    /** Thông báo: lịch hẹn chờ khám hôm nay và trạng thái các ca trực đã đăng ký. */
    private void showNotificationsDialog() {
        boolean showAppointments = DoctorProfileController.isNotifyAppointmentsEnabled(this);
        boolean showShifts = DoctorProfileController.isNotifyShiftsEnabled(this);

        StringBuilder sb = new StringBuilder();
        if (!showAppointments && !showShifts) {
            sb.append("Bạn đã tắt tất cả thông báo.\nBật lại trong Cá nhân › Cài đặt thông báo.");
        }

        if (showAppointments) {
            List<Appointment> today = getTodayWaitingAppointments();
            sb.append("LỊCH HẸN CHỜ KHÁM HÔM NAY\n");
            if (today.isEmpty()) {
                sb.append("• Không có lịch hẹn nào\n");
            } else {
                for (Appointment a : today) {
                    String reason = a.getReason().isEmpty() ? "Khám bệnh" : a.getReason();
                    sb.append("• ").append(a.getDisplayTime()).append(" · ")
                            .append(a.getPatientName()).append(" — ").append(reason).append("\n");
                }
            }
        }

        if (showShifts) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("CA TRỰC ĐÃ ĐĂNG KÝ\n");
            List<DoctorSchedule> schedules = scheduleController.getSchedules();
            if (schedules.isEmpty()) {
                sb.append("• Chưa đăng ký ca trực nào\n");
            } else {
                for (DoctorSchedule s : schedules) {
                    // day_of_week trong DB: 0 = Chủ nhật ... 6 = Thứ bảy; Calendar: SUNDAY = 1
                    String day = DoctorScheduleController.getVietnameseDayOfWeek(s.getDayOfWeek() + 1);
                    boolean approved = Boolean.TRUE.equals(s.getAvailable());
                    sb.append("• ").append(day).append(" ").append(s.getTimeRange());
                    if (!s.getRoomNumber().isEmpty()) sb.append(" · ").append(s.getRoomNumber());
                    sb.append(approved ? " — Đã được duyệt" : " — Đang chờ Admin duyệt").append("\n");
                }
            }
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle("Thông báo")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Đóng", null)
                .setNeutralButton("Làm mới", (d, w) -> {
                    loadDataFromSupabase();
                    Toast.makeText(this, "Đang tải lại dữ liệu...", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /** Lịch hẹn chưa khám có ngày hẹn là hôm nay (theo giờ máy). Dùng cho trang chủ. */
    private List<Appointment> getTodayWaitingAppointments() {
        List<Appointment> result = new ArrayList<>();
        Calendar today = Calendar.getInstance();
        for (Appointment appt : patientsController.getWaitingAppointments()) {
            String raw = appt.getAppointmentDate();
            if (raw == null || raw.trim().isEmpty()) continue;
            long millis = parseIsoTimestamp(raw.trim());
            if (millis <= 0L) continue;
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(millis);
            if (c.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && c.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
                result.add(appt);
            }
        }
        return result;
    }

    private void updateDashboardOverview() {
        TextView tvSummary = findViewById(R.id.tvDoctorAppointmentSummary);
        TextView tvTodayCount = findViewById(R.id.tvTodayAppointmentCount);
        TextView tvNextAvatar = findViewById(R.id.tvNextPatientAvatar);
        TextView tvNextTitle = findViewById(R.id.tvNextPatientTitle);
        TextView tvNextTimeRoom = findViewById(R.id.tvNextPatientTimeRoom);
        TextView tvAfternoonNote = findViewById(R.id.tvAfternoonAppointmentsNote);
        LinearLayout containerToday = findViewById(R.id.containerTodayAppointments);
        View cardNext = findViewById(R.id.cardNextAppointment);

        List<Appointment> waiting = getTodayWaitingAppointments();

        if (cardNext instanceof ViewGroup && ((ViewGroup) cardNext).getChildCount() > 0) {
            View firstChild = ((ViewGroup) cardNext).getChildAt(0);
            if (firstChild instanceof TextView) {
                ((TextView) firstChild).setText(
                        waiting.isEmpty() ? "LỊCH HẸN TIẾP THEO" : "LỊCH HẸN TIẾP THEO · ĐANG CHỜ"
                );
            }
        }

        if (tvSummary != null) {
            tvSummary.setText("Bạn có " + waiting.size() + " lịch hẹn chờ khám hôm nay");
        }
        if (tvTodayCount != null) {
            tvTodayCount.setText(waiting.size() + " lịch hẹn");
        }

        if (!waiting.isEmpty()) {
            Appointment next = waiting.get(0);
            String name = next.getPatientName();
            String reason = next.getReason().isEmpty() ? "Khám bệnh" : next.getReason();

            if (tvNextAvatar != null) tvNextAvatar.setText(DoctorProfileController.getInitials(name));
            if (tvNextTitle != null) tvNextTitle.setText(name + " - " + reason);
            if (tvNextTimeRoom != null) tvNextTimeRoom.setText(next.getDisplayTime() + " · " + profileController.getRoom());
        } else {
            if (tvNextAvatar != null) tvNextAvatar.setText("--");
            if (tvNextTitle != null) tvNextTitle.setText("Chưa có lịch hẹn tiếp theo");
            if (tvNextTimeRoom != null) tvNextTimeRoom.setText("Không có bệnh nhân đang chờ");
        }

        if (containerToday != null) {
            containerToday.removeAllViews();

            if (waiting.isEmpty()) {
                TextView emptyView = new TextView(this);
                emptyView.setText("Không còn lịch hẹn chờ khám hôm nay");
                emptyView.setTextColor(getColor(R.color.text_muted));
                emptyView.setPadding(0, 36, 0, 36);
                emptyView.setGravity(Gravity.CENTER);
                containerToday.addView(emptyView);
            } else {
                for (int i = 0; i < waiting.size(); i++) {
                    Appointment appt = waiting.get(i);
                    containerToday.addView(createDashboardAppointmentRow(appt));

                    if (i < waiting.size() - 1) {
                        View divider = new View(this);
                        divider.setLayoutParams(new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, 2));
                        divider.setBackgroundColor(getColor(R.color.line));
                        containerToday.addView(divider);
                    }
                }
            }
        }

        if (tvAfternoonNote != null) {
            tvAfternoonNote.setVisibility(View.GONE);
        }
    }

    private View createDashboardAppointmentRow(Appointment appt) {
        LinearLayout row = new LinearLayout(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 32, 0, 32);

        TextView tvTime = new TextView(this);
        tvTime.setLayoutParams(new LinearLayout.LayoutParams(150, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvTime.setText(appt.getDisplayTime());
        tvTime.setTextColor(getColor(R.color.teal_dark));
        tvTime.setTextSize(14f);
        tvTime.setTypeface(null, Typeface.BOLD);

        LinearLayout infoBox = new LinearLayout(this);
        infoBox.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        infoBox.setOrientation(LinearLayout.VERTICAL);

        TextView tvName = new TextView(this);
        tvName.setText(appt.getPatientName());
        tvName.setTextColor(getColor(R.color.text_primary));
        tvName.setTextSize(15f);
        tvName.setTypeface(null, Typeface.BOLD);

        TextView tvSub = new TextView(this);
        String reason = appt.getReason().isEmpty() ? "Khám tổng quát" : appt.getReason();
        tvSub.setText(reason + " · Chờ khám");
        tvSub.setTextColor(getColor(R.color.text_muted));
        tvSub.setTextSize(13f);

        infoBox.addView(tvName);
        infoBox.addView(tvSub);

        TextView tvArrow = new TextView(this);
        tvArrow.setText("›");
        tvArrow.setTextColor(getColor(R.color.text_muted));
        tvArrow.setTextSize(20f);

        row.addView(tvTime);
        row.addView(infoBox);
        row.addView(tvArrow);

        row.setOnClickListener(v -> openExamScreen(appt));
        return row;
    }

    private void openExamScreen(Appointment appt) {
        if ("completed".equalsIgnoreCase(appt.getStatus())) {
            Toast.makeText(this, "Bệnh nhân này đã hoàn thành khám bệnh", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isWithinOneHourWindow(appt.getAppointmentDate())) {
            Toast.makeText(this, "Không trong thời gian khám bệnh của bệnh nhân này", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = appt.getPatientName();
        Intent intent = new Intent(DoctorActivity.this, MedicalExamActivity.class);
        intent.putExtra("appointment_id", appt.getId());
        intent.putExtra("patient_id", appt.getPatientId());
        intent.putExtra("time", appt.getDisplayTime());
        intent.putExtra("initials", DoctorProfileController.getInitials(name));
        intent.putExtra("name", name);
        intent.putExtra("reason", appt.getReason());

        if (appt.getPatient() != null) {
            intent.putExtra("phone", appt.getPatient().getPhone());
            intent.putExtra("gender", appt.getPatient().getGender());
            intent.putExtra("allergies", appt.getPatient().getAllergies());
            intent.putExtra("date_of_birth", appt.getPatient().getDateOfBirth());
        }
        startActivity(intent);
    }

    private boolean isWithinOneHourWindow(String appointmentDateStr) {
        if (appointmentDateStr == null || appointmentDateStr.trim().isEmpty()) {
            return true;
        }

        long apptMillis = parseIsoTimestamp(appointmentDateStr.trim());
        if (apptMillis <= 0L) {
            return true;
        }

        long diff = Math.abs(System.currentTimeMillis() - apptMillis);
        return diff <= ONE_HOUR_MILLIS;
    }

    private long parseIsoTimestamp(String raw) {
        String normalized = raw;
        if (normalized.contains(".")) {
            int dotIdx = normalized.indexOf('.');
            int tzIdx = normalized.indexOf('+', dotIdx);
            if (tzIdx < 0) tzIdx = normalized.indexOf('-', dotIdx);
            if (tzIdx < 0) tzIdx = normalized.indexOf('Z', dotIdx);
            normalized = (tzIdx > 0)
                    ? normalized.substring(0, dotIdx) + normalized.substring(tzIdx)
                    : normalized.substring(0, dotIdx);
        }

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd HH:mm:ssXXX",
                "yyyy-MM-dd HH:mm:ss"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.endsWith("'Z'")) {
                    sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date parsed = sdf.parse(normalized);
                if (parsed != null) {
                    return parsed.getTime();
                }
            } catch (Exception ignored) {
            }
        }
        return -1L;
    }

    private void setupBottomNavigation() {
        navHomeIcon = findViewById(R.id.navHomeIcon);
        navScheduleIcon = findViewById(R.id.navScheduleIcon);
        navExamIcon = findViewById(R.id.navExamIcon);
        navPeopleIcon = findViewById(R.id.navPeopleIcon);
        navProfileIcon = findViewById(R.id.navProfileIcon);

        navHomeLabel = findViewById(R.id.navHomeLabel);
        navScheduleLabel = findViewById(R.id.navScheduleLabel);
        navExamLabel = findViewById(R.id.navExamLabel);
        navPeopleLabel = findViewById(R.id.navPeopleLabel);
        navProfileLabel = findViewById(R.id.navProfileLabel);

        View navHome = findViewById(R.id.navHome);
        View navSchedule = findViewById(R.id.navSchedule);
        View navExam = findViewById(R.id.navExam);
        View navPeople = findViewById(R.id.navPeople);
        View navProfile = findViewById(R.id.navProfile);

        if (navHome != null) navHome.setOnClickListener(v -> selectBottomTab("home"));
        if (navSchedule != null) navSchedule.setOnClickListener(v -> selectBottomTab("schedule"));
        if (navExam != null) navExam.setOnClickListener(v -> selectBottomTab("exam"));
        if (navPeople != null) navPeople.setOnClickListener(v -> selectBottomTab("people"));
        if (navProfile != null) navProfile.setOnClickListener(v -> selectBottomTab("profile"));
    }

    private void selectBottomTab(String tab) {
        boolean isHome = tab.equals("home");
        boolean isSchedule = tab.equals("schedule");
        boolean isExam = tab.equals("exam");
        boolean isPeople = tab.equals("people");
        boolean isProfile = tab.equals("profile");

        int activeColor = getColor(R.color.teal);
        int inactiveColor = getColor(R.color.text_muted);

        if (tabHomeContent != null) tabHomeContent.setVisibility(isHome ? View.VISIBLE : View.GONE);
        if (tabScheduleContent != null) tabScheduleContent.setVisibility(isSchedule ? View.VISIBLE : View.GONE);
        if (tabWaitingContent != null) tabWaitingContent.setVisibility(isExam ? View.VISIBLE : View.GONE);
        if (tabPatientsContent != null) tabPatientsContent.setVisibility(isPeople ? View.VISIBLE : View.GONE);
        if (tabProfileContent != null) tabProfileContent.setVisibility(isProfile ? View.VISIBLE : View.GONE);

        if (navHomeIcon != null && navHomeLabel != null) {
            navHomeIcon.setColorFilter(isHome ? activeColor : inactiveColor);
            navHomeLabel.setTextColor(isHome ? activeColor : inactiveColor);
        }
        if (navScheduleIcon != null && navScheduleLabel != null) {
            navScheduleIcon.setColorFilter(isSchedule ? activeColor : inactiveColor);
            navScheduleLabel.setTextColor(isSchedule ? activeColor : inactiveColor);
        }
        if (navExamIcon != null && navExamLabel != null) {
            navExamIcon.setBackgroundResource(isExam ? R.drawable.bg_button : R.drawable.bg_button_secondary);
            navExamIcon.setColorFilter(isExam ? getColor(R.color.white) : activeColor);
            navExamLabel.setTextColor(isExam ? activeColor : inactiveColor);
        }
        if (navPeopleIcon != null && navPeopleLabel != null) {
            navPeopleIcon.setColorFilter(isPeople ? activeColor : inactiveColor);
            navPeopleLabel.setTextColor(isPeople ? activeColor : inactiveColor);
        }
        if (navProfileIcon != null && navProfileLabel != null) {
            navProfileIcon.setColorFilter(isProfile ? activeColor : inactiveColor);
            navProfileLabel.setTextColor(isProfile ? activeColor : inactiveColor);
        }
    }
}