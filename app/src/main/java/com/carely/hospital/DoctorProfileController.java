package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.model.Profile;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class DoctorProfileController {

    private static final String PREF_DOCTOR_BASIC = "carely_doctor_basic_info";

    private final Activity activity;
    private final SessionManager sessionManager;
    private final DoctorApiHelper apiHelper;

    public DoctorProfileController(Activity activity, SessionManager sessionManager, DoctorApiHelper apiHelper) {
        this.activity = activity;
        this.sessionManager = sessionManager;
        this.apiHelper = apiHelper;
    }

    public void init(Runnable onOpenProfileTab) {
        View reviewProfileButton = activity.findViewById(R.id.reviewProfileButton);
        if (reviewProfileButton != null) {
            reviewProfileButton.setOnClickListener(v -> showProfessionalProfileDialog());
        }

        View menuViewProfessionalProfile = activity.findViewById(R.id.menuViewProfessionalProfile);
        if (menuViewProfessionalProfile != null) {
            menuViewProfessionalProfile.setOnClickListener(v -> showProfessionalProfileDialog());
        }

        View editProfileButton = activity.findViewById(R.id.editProfileButton);
        if (editProfileButton != null) {
            editProfileButton.setOnClickListener(v -> showEditBasicInfoDialog());
        }

        View menuEditDoctorInfo = activity.findViewById(R.id.menuEditDoctorInfo);
        if (menuEditDoctorInfo != null) {
            menuEditDoctorInfo.setOnClickListener(v -> showEditBasicInfoDialog());
        }

        View menuNotificationSettings = activity.findViewById(R.id.menuNotificationSettings);
        if (menuNotificationSettings != null) {
            menuNotificationSettings.setOnClickListener(
                    v -> Toast.makeText(activity, "Đã bật thông báo lịch hẹn và ca trực", Toast.LENGTH_SHORT).show()
            );
        }

        Button btnDoctorLogout = activity.findViewById(R.id.btnDoctorLogout);
        if (btnDoctorLogout != null) {
            btnDoctorLogout.setOnClickListener(v -> performLogout());
        }

        TextView headerInitials = activity.findViewById(R.id.headerInitials);
        if (headerInitials != null && onOpenProfileTab != null) {
            headerInitials.setOnClickListener(v -> onOpenProfileTab.run());
        }

        bindIdentityUI();
        syncFromSupabase();
    }

    public void syncFromSupabase() {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) return;

        apiHelper.service().getProfile(
                DoctorApiHelper.SUPABASE_ANON_KEY,
                apiHelper.authHeader(),
                "eq." + userId,
                "*"
        ).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    sessionManager.saveProfile(response.body().get(0));
                    bindIdentityUI();
                }
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
            }
        });
    }

    public void bindIdentityUI() {
        String fullName = getDisplayName();
        String initials = getInitials(fullName);
        String email = getDisplayEmail();
        String phone = getDisplayPhone();
        String department = getDepartment();
        String doctorCode = getDoctorCode();
        String room = getRoom();

        TextView headerInitials = activity.findViewById(R.id.headerInitials);
        if (headerInitials != null) headerInitials.setText(initials);

        TextView tvDoctorGreeting = activity.findViewById(R.id.tvDoctorGreeting);
        if (tvDoctorGreeting != null) tvDoctorGreeting.setText("Xin chào, " + fullName);

        TextView tvProfileAvatar = activity.findViewById(R.id.tvProfileAvatar);
        if (tvProfileAvatar != null) tvProfileAvatar.setText(initials);

        TextView tvProfileDoctorName = activity.findViewById(R.id.tvProfileDoctorName);
        if (tvProfileDoctorName != null) tvProfileDoctorName.setText(fullName);

        TextView tvProfileDeptCode = activity.findViewById(R.id.tvProfileDeptCode);
        if (tvProfileDeptCode != null) tvProfileDeptCode.setText(department + " · Mã BS: " + doctorCode);

        TextView tvDoctorRoom = activity.findViewById(R.id.tvDoctorRoom);
        if (tvDoctorRoom != null) tvDoctorRoom.setText(room);

        TextView tvDoctorPhone = activity.findViewById(R.id.tvDoctorPhone);
        if (tvDoctorPhone != null) {
            tvDoctorPhone.setText(!phone.isEmpty() ? phone : "Chưa cập nhật");
        }

        TextView tvDoctorEmail = activity.findViewById(R.id.tvDoctorEmail);
        if (tvDoctorEmail != null) {
            tvDoctorEmail.setText(!email.isEmpty() ? email : "Chưa cập nhật");
        }
    }

    public void showProfessionalProfileDialog() {
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(56, 36, 56, 24);

        addReadOnlyRow(container, "Tên bác sĩ", getDisplayName());
        addReadOnlyRow(container, "Khoa", getDepartment());
        addReadOnlyRow(container, "Mã bác sĩ", getDoctorCode());
        addReadOnlyRow(container, "Phòng khám", getRoom());

        new AlertDialog.Builder(activity)
                .setTitle("Hồ sơ chuyên môn")
                .setView(container)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void addReadOnlyRow(LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 18, 0, 18);

        TextView tvLabel = new TextView(activity);
        tvLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvLabel.setText(label);
        tvLabel.setTextColor(activity.getColor(R.color.text_muted));
        tvLabel.setTextSize(14f);

        TextView tvValue = new TextView(activity);
        tvValue.setText(value);
        tvValue.setTextColor(activity.getColor(R.color.text_primary));
        tvValue.setTextSize(14f);
        tvValue.setTypeface(null, Typeface.BOLD);

        row.addView(tvLabel);
        row.addView(tvValue);
        parent.addView(row);

        View divider = new View(activity);
        divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2));
        divider.setBackgroundColor(activity.getColor(R.color.line));
        parent.addView(divider);
    }

    public void showEditBasicInfoDialog() {
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(56, 32, 56, 16);

        EditText edtName = addInputField(container, "Họ và tên", getDisplayName());
        EditText edtEmail = addInputField(container, "Email", getDisplayEmail());
        EditText edtPhone = addInputField(container, "Số điện thoại", getDisplayPhone());

        new AlertDialog.Builder(activity)
                .setTitle("Chỉnh sửa thông tin cơ bản")
                .setView(container)
                .setNegativeButton("Hủy", null)
                .setNeutralButton("Xóa SĐT", (dialog, which) -> {
                    prefs().edit().remove(key("phone")).apply();
                    bindIdentityUI();
                    Toast.makeText(activity, "Đã xóa số điện thoại", Toast.LENGTH_SHORT).show();
                })
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String newName = edtName.getText().toString().trim();
                    String newEmail = edtEmail.getText().toString().trim();
                    String newPhone = edtPhone.getText().toString().trim();

                    if (newName.isEmpty()) {
                        Toast.makeText(activity, "Họ và tên không được để trống", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    prefs().edit()
                            .putString(key("email"), newEmail)
                            .putString(key("phone"), newPhone)
                            .apply();

                    Profile updated = new Profile();
                    updated.setFullName(newName);
                    updated.setRole(sessionManager.getRole());
                    sessionManager.saveProfile(updated);

                    updateBasicInfoOnSupabase(newName);
                    bindIdentityUI();
                    Toast.makeText(activity, "Đã cập nhật thông tin cá nhân", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private EditText addInputField(LinearLayout parent, String label, String initialValue) {
        TextView tv = new TextView(activity);
        tv.setText(label);
        tv.setTextColor(activity.getColor(R.color.text_primary));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, 18, 0, 4);
        parent.addView(tv);

        EditText edt = new EditText(activity);
        edt.setText(initialValue);
        edt.setHint("Nhập " + label.toLowerCase(Locale.ROOT));
        parent.addView(edt);
        return edt;
    }

    private void updateBasicInfoOnSupabase(String newFullName) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) return;

        Map<String, Object> profileBody = new HashMap<>();
        profileBody.put("full_name", newFullName);
        apiHelper.service().updateProfile(
                DoctorApiHelper.SUPABASE_ANON_KEY,
                apiHelper.authHeader(),
                "eq." + userId,
                profileBody
        ).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
            }
        });
    }

    private void performLogout() {
        new AlertDialog.Builder(activity)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi tài khoản bác sĩ?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đăng xuất", (dialog, which) -> {
                    sessionManager.clearSession();
                    Intent loginIntent;
                    try {
                        Class<?> loginClass = Class.forName("com.carely.hospital.LoginActivity");
                        loginIntent = new Intent(activity, loginClass);
                    } catch (ClassNotFoundException ignored) {
                        loginIntent = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
                    }
                    if (loginIntent != null) {
                        loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        activity.startActivity(loginIntent);
                    }
                    activity.finish();
                })
                .show();
    }

    private SharedPreferences prefs() {
        return activity.getSharedPreferences(PREF_DOCTOR_BASIC, Activity.MODE_PRIVATE);
    }

    private String key(String field) {
        String userId = sessionManager.getUserId();
        return (userId != null && !userId.isEmpty() ? userId : "default") + "_" + field;
    }

    public String getDisplayName() {
        String name = sessionManager.getFullName();
        return (name != null && !name.trim().isEmpty()) ? name : "Bác sĩ";
    }

    public String getDisplayEmail() {
        String saved = prefs().getString(key("email"), "");
        if (!saved.isEmpty()) return saved;
        String sessionEmail = sessionManager.getEmail();
        return sessionEmail != null ? sessionEmail : "";
    }

    public String getDisplayPhone() {
        return prefs().getString(key("phone"), "");
    }

    public String getDepartment() {
        return "Khoa Nội tổng quát";
    }

    public String getRoom() {
        return "Phòng 302";
    }

    public String getDoctorCode() {
        String userId = sessionManager.getUserId();
        String shortCode = (userId != null && userId.length() >= 4)
                ? userId.substring(userId.length() - 4).toUpperCase(Locale.ROOT)
                : "001";
        return "DOC-" + shortCode;
    }

    public static String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "BS";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }
}
