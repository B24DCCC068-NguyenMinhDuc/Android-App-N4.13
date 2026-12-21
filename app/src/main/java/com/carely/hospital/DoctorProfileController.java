package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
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

    private static final String DEFAULT_ROOM = "Chưa xếp phòng";

    // Cài đặt thông báo của bác sĩ (lưu trên máy)
    private static final String PREF_NOTIFY = "carely_doctor_notify";
    private static final String KEY_NOTIFY_APPOINTMENTS = "notify_appointments";
    private static final String KEY_NOTIFY_SHIFTS = "notify_shifts";

    public static boolean isNotifyAppointmentsEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREF_NOTIFY, Context.MODE_PRIVATE)
                .getBoolean(KEY_NOTIFY_APPOINTMENTS, true);
    }

    public static boolean isNotifyShiftsEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREF_NOTIFY, Context.MODE_PRIVATE)
                .getBoolean(KEY_NOTIFY_SHIFTS, true);
    }

    private final Activity activity;
    private final SessionManager sessionManager;
    private final DoctorApiHelper apiHelper;

    /** Phòng khám lấy từ lịch trực (doctor_schedules.room_number) sau khi tải từ Supabase. */
    private String room = DEFAULT_ROOM;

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
            menuNotificationSettings.setOnClickListener(v -> showNotificationSettingsDialog());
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
        if (headerInitials != null) {
            headerInitials.setText(initials);
            fitAvatarText(headerInitials);
        }

        TextView tvDoctorGreeting = activity.findViewById(R.id.tvDoctorGreeting);
        if (tvDoctorGreeting != null) tvDoctorGreeting.setText("Xin chào, " + fullName);

        TextView tvProfileAvatar = activity.findViewById(R.id.tvProfileAvatar);
        if (tvProfileAvatar != null) tvProfileAvatar.setText(initials);

        TextView tvProfileDoctorName = activity.findViewById(R.id.tvProfileDoctorName);
        if (tvProfileDoctorName != null) tvProfileDoctorName.setText(fullName);

        TextView tvProfileDeptCode = activity.findViewById(R.id.tvProfileDeptCode);
        if (tvProfileDeptCode != null) tvProfileDeptCode.setText(department + " · Mã BS: " + doctorCode);

        TextView tvDoctorDegree = activity.findViewById(R.id.tvDoctorDegree);
        if (tvDoctorDegree != null) tvDoctorDegree.setText(getSpecialty());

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

    /** Bật/tắt từng loại thông báo hiện ở nút chuông. */
    private void showNotificationSettingsDialog() {
        SharedPreferences notifyPrefs = activity.getSharedPreferences(PREF_NOTIFY, Context.MODE_PRIVATE);
        String[] items = {"Lịch hẹn chờ khám hôm nay", "Trạng thái đăng ký ca trực"};
        boolean[] checked = {
                isNotifyAppointmentsEnabled(activity),
                isNotifyShiftsEnabled(activity)
        };

        new AlertDialog.Builder(activity)
                .setTitle("Cài đặt thông báo")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    notifyPrefs.edit()
                            .putBoolean(KEY_NOTIFY_APPOINTMENTS, checked[0])
                            .putBoolean(KEY_NOTIFY_SHIFTS, checked[1])
                            .apply();
                    Toast.makeText(activity, "Đã lưu cài đặt thông báo", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    public void showProfessionalProfileDialog() {
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(56, 36, 56, 24);

        addReadOnlyRow(container, "Tên bác sĩ", getDisplayName());
        addReadOnlyRow(container, "Khoa", getDepartment());
        addReadOnlyRow(container, "Chuyên khoa", getSpecialty());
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
        // Email là tài khoản đăng nhập (Supabase Auth), không đổi ở đây
        edtEmail.setEnabled(false);
        EditText edtPhone = addInputField(container, "Số điện thoại", getDisplayPhone());
        edtPhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);

        new AlertDialog.Builder(activity)
                .setTitle("Chỉnh sửa thông tin cơ bản")
                .setView(container)
                .setNegativeButton("Hủy", null)
                .setNeutralButton("Xóa SĐT", (dialog, which) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("phone", "");
                    updateProfileOnSupabase(body, "Đã xóa số điện thoại");
                })
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String newName = edtName.getText().toString().trim();
                    String newPhone = edtPhone.getText().toString().trim();

                    if (newName.isEmpty()) {
                        Toast.makeText(activity, "Họ và tên không được để trống", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!newPhone.isEmpty() && !newPhone.matches("[0-9+ ]{8,15}")) {
                        Toast.makeText(activity, "Số điện thoại không hợp lệ", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("full_name", newName);
                    body.put("phone", newPhone);
                    updateProfileOnSupabase(body, "Đã cập nhật thông tin cá nhân");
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

    /**
     * Gửi PATCH lên bảng profiles. Chỉ cập nhật giao diện và báo thành công
     * sau khi Supabase trả về bản ghi đã sửa.
     */
    private void updateProfileOnSupabase(Map<String, Object> body, String successMessage) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(activity, "Vui lòng đăng nhập lại", Toast.LENGTH_SHORT).show();
            return;
        }

        apiHelper.service().updateProfile(
                DoctorApiHelper.SUPABASE_ANON_KEY,
                apiHelper.authHeader(),
                "eq." + userId,
                body
        ).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                if (!response.isSuccessful()) {
                    Toast.makeText(activity, "Lỗi cập nhật hồ sơ (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                    return;
                }
                List<Profile> rows = response.body();
                if (rows == null || rows.isEmpty()) {
                    // 200 nhưng không có dòng nào được sửa: thường do RLS chặn UPDATE trên profiles
                    Toast.makeText(activity, "Không cập nhật được hồ sơ (kiểm tra quyền RLS của bảng profiles)", Toast.LENGTH_LONG).show();
                    return;
                }
                sessionManager.saveProfile(rows.get(0));
                bindIdentityUI();
                Toast.makeText(activity, successMessage, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
                Toast.makeText(activity, "Lỗi kết nối máy chủ: " + t.getMessage(), Toast.LENGTH_SHORT).show();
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

    public String getDisplayName() {
        String name = sessionManager.getFullName();
        return (name != null && !name.trim().isEmpty()) ? name : "Bác sĩ";
    }

    public String getDisplayEmail() {
        String sessionEmail = sessionManager.getEmail();
        return sessionEmail != null ? sessionEmail : "";
    }

    public String getDisplayPhone() {
        String phone = sessionManager.getPhone();
        return phone != null ? phone : "";
    }

    public String getDepartment() {
        String dept = sessionManager.getDepartment();
        return (dept != null && !dept.trim().isEmpty()) ? dept : "Chưa cập nhật khoa";
    }

    public String getSpecialty() {
        String sp = sessionManager.getSpecialty();
        return (sp != null && !sp.trim().isEmpty()) ? sp : "Chưa cập nhật";
    }

    public String getRoom() {
        return room;
    }

    /** Gọi khi tải lịch trực xong, truyền phòng lấy từ doctor_schedules. */
    public void setRoom(String newRoom) {
        room = (newRoom != null && !newRoom.trim().isEmpty()) ? newRoom.trim() : DEFAULT_ROOM;
    }

    public String getDoctorCode() {
        String userId = sessionManager.getUserId();
        String shortCode = (userId != null && userId.length() >= 4)
                ? userId.substring(userId.length() - 4).toUpperCase(Locale.ROOT)
                : "001";
        return "DOC-" + shortCode;
    }

    /**
     * Ô avatar nhỏ có kích thước cố định: giữ chữ viết tắt trên 1 dòng và dùng cỡ chữ
     * theo dp để không bị xuống dòng/che mất chữ khi máy đặt cỡ chữ hệ thống lớn.
     */
    public static void fitAvatarText(TextView tv) {
        if (tv == null) return;
        tv.setSingleLine(true);
        tv.setIncludeFontPadding(false);
        tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f);
    }

    public static String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "BS";
        // Bỏ học hàm/học vị đứng đầu ("BS. Maya Chen" -> "MC", không phải "BC")
        String cleaned = name.trim().replaceAll(
                "^(?i)((bs|bsck\\d*|ths|ts|pgs|gs|dr|ds|yt)\\.?\\s+)+", "");
        if (cleaned.isEmpty()) cleaned = name.trim();
        String[] parts = cleaned.split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }
}