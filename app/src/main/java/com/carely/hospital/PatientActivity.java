package com.carely.hospital;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

public class PatientActivity extends BaseActivity {

    private View layoutHome;
    private View layoutBooking;
    private View layoutSchedule;
    private View layoutRecords;
    private View layoutProfile;

    // Booking Doctor selection views
    private View cardDoctor1;
    private View cardDoctor2;
    private ImageView ivCheckDoctor1;
    private ImageView ivCheckDoctor2;
    private TextView tvBookingSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient);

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

        // Populate user session info
        populateUserData();

        // Setup screen listeners
        setupHomeScreen();
        setupBookingScreen();
        setupScheduleScreen();
        setupRecordsScreen();
        setupProfileScreen();
    }

    private void populateUserData() {
        String fullName = sessionManager.getFullName();
        String email = sessionManager.getEmail();
        String initials = sessionManager.getInitials();

        if (fullName == null || fullName.trim().isEmpty()) {
            fullName = "Sarah Miller";
        }
        if (initials == null || initials.trim().isEmpty()) {
            initials = "SM";
        }

        // Header Initials
        TextView tvHeaderInitials = findViewById(R.id.headerInitials);
        if (tvHeaderInitials != null) {
            tvHeaderInitials.setText(initials);
        }

        // Home Greeting Name
        TextView tvGreetingName = findViewById(R.id.tvGreetingName);
        if (tvGreetingName != null) {
            tvGreetingName.setText("Chào buổi sáng, " + fullName.split(" ")[0]);
        }

        // Profile screen data
        TextView tvProfileFullName = findViewById(R.id.tvProfileFullName);
        TextView tvProfileAvatarInitials = findViewById(R.id.tvProfileAvatarInitials);
        TextView tvProfileEmail = findViewById(R.id.tvProfileEmail);

        if (tvProfileFullName != null) tvProfileFullName.setText(fullName);
        if (tvProfileAvatarInitials != null) tvProfileAvatarInitials.setText(initials);
        if (tvProfileEmail != null && email != null && !email.isEmpty()) {
            tvProfileEmail.setText(email);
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

        cardDoctor1 = findViewById(R.id.cardDoctor1);
        cardDoctor2 = findViewById(R.id.cardDoctor2);
        ivCheckDoctor1 = findViewById(R.id.ivCheckDoctor1);
        ivCheckDoctor2 = findViewById(R.id.ivCheckDoctor2);
        tvBookingSummary = findViewById(R.id.tvBookingSummary);

        if (cardDoctor1 != null) {
            cardDoctor1.setOnClickListener(v -> selectDoctor(1));
        }

        if (cardDoctor2 != null) {
            cardDoctor2.setOnClickListener(v -> selectDoctor(2));
        }

        View btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
        if (btnConfirmBooking != null) {
            btnConfirmBooking.setOnClickListener(view -> {
                showToast("Đặt lịch khám thành công!");
                selectBottomTab("schedule");
            });
        }
    }

    private void selectDoctor(int index) {
        if (index == 1) {
            if (cardDoctor1 != null) cardDoctor1.setBackgroundResource(R.drawable.bg_doctor_selected);
            if (cardDoctor2 != null) cardDoctor2.setBackgroundResource(R.drawable.bg_doctor_unselected);
            if (ivCheckDoctor1 != null) ivCheckDoctor1.setImageResource(R.drawable.ic_check_circle);
            if (ivCheckDoctor2 != null) ivCheckDoctor2.setImageResource(R.drawable.ic_circle_outline);
            if (tvBookingSummary != null) tvBookingSummary.setText("28/06 · 10:30 · BS. Maya Chen");
        } else {
            if (cardDoctor1 != null) cardDoctor1.setBackgroundResource(R.drawable.bg_doctor_unselected);
            if (cardDoctor2 != null) cardDoctor2.setBackgroundResource(R.drawable.bg_doctor_selected);
            if (ivCheckDoctor1 != null) ivCheckDoctor1.setImageResource(R.drawable.ic_circle_outline);
            if (ivCheckDoctor2 != null) ivCheckDoctor2.setImageResource(R.drawable.ic_check_circle);
            if (tvBookingSummary != null) tvBookingSummary.setText("28/06 · 10:30 · BS. Minh Anh");
        }
    }

    private void setupScheduleScreen() {
        View btnCancel1 = findViewById(R.id.btnCancelAppointment1);
        if (btnCancel1 != null) {
            btnCancel1.setOnClickListener(v -> showToast("Đã hủy lịch hẹn với BS. Maya Chen"));
        }

        View btnCancel2 = findViewById(R.id.btnCancelAppointment2);
        if (btnCancel2 != null) {
            btnCancel2.setOnClickListener(v -> showToast("Đã hủy lịch hẹn với BS. Alex Rivera"));
        }
    }

    private void setupRecordsScreen() {
        View btnPrescription1 = findViewById(R.id.btnViewPrescription1);
        if (btnPrescription1 != null) {
            btnPrescription1.setOnClickListener(v -> showToast("Đang mở đơn thuốc: Kiểm tra tim mạch định kỳ"));
        }

        View btnPrescription2 = findViewById(R.id.btnViewPrescription2);
        if (btnPrescription2 != null) {
            btnPrescription2.setOnClickListener(v -> showToast("Đang mở đơn thuốc: Viêm họng cấp"));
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
                break;
            case "people":
            case "records":
                if (layoutRecords != null) layoutRecords.setVisibility(View.VISIBLE);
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
