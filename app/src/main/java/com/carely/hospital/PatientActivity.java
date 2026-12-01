package com.carely.hospital;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AuthRepository;
import com.carely.hospital.data.repository.PatientRepository;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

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

    private AuthRepository authRepository;
    private PatientRepository patientRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient);

        authRepository = new AuthRepository();
        patientRepository = new PatientRepository();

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
