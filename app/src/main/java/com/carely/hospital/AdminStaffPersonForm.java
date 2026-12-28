
package com.carely.hospital;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Profile;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminStaffPersonForm {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF718681;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int LIGHT = 0xFFF8FBFA;
    private static final int WHITE = Color.WHITE;

    private final Activity activity;
    private final Profile profile;
    private final Runnable onSuccess;
    private final boolean doctor;
    private final boolean editing;

    private Dialog dialog;
    private TextView saveButton;
    private TextView cancelButton;
    private TextView closeButton;

    private EditText name;
    private EditText email;
    private EditText password;
    private EditText phone;
    private EditText address;

    private EditText specialty;
    private EditText department;
    private EditText fee;

    private TextView birth;
    private TextView blood;
    private EditText allergies;

    private AdminRequiredFields.GenderField gender;

    private String birthValue = "";
    private String bloodValue = "";

    private boolean ready = false;
    private boolean saving = false;

    private AdminStaffPersonForm(
            Activity activity,
            Profile profile,
            boolean doctor,
            boolean editing,
            Runnable onSuccess
    ) {
        this.activity = activity;
        this.profile = profile;
        this.doctor = doctor;
        this.editing = editing;
        this.onSuccess = onSuccess;
    }

    // ======================================
    // 1. CAC HAM MO FORM
    // ======================================

    public static void createDoctor(
            Activity activity,
            Runnable onSuccess
    ) {
        open(activity, null, true, false, onSuccess);
    }

    public static void editDoctor(
            Activity activity,
            Profile doctor,
            Runnable onSuccess
    ) {
        open(activity, doctor, true, true, onSuccess);
    }

    public static void createPatient(
            Activity activity,
            Runnable onSuccess
    ) {
        open(activity, null, false, false, onSuccess);
    }

    public static void editPatient(
            Activity activity,
            Profile patient,
            Runnable onSuccess
    ) {
        open(activity, patient, false, true, onSuccess);
    }

    private static void open(
            Activity activity,
            Profile profile,
            boolean doctor,
            boolean editing,
            Runnable onSuccess
    ) {
        if (activity == null
                || activity.isFinishing()
                || activity.isDestroyed()) {
            return;
        }

        if (editing && (profile == null
                || TextUtils.isEmpty(profile.getId()))) {
            Toast.makeText(
                    activity,
                    "Không tìm thấy hồ sơ cần sửa",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        new AdminStaffPersonForm(
                activity, profile, doctor, editing, onSuccess
        ).build();
    }

    // ======================================
    // 2. GIAO DIEN
    // ======================================

    private void build() {

        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout panel = column();
        panel.setFocusableInTouchMode(true);
        panel.setBackground(background(WHITE, WHITE, 20));
        panel.setClipToOutline(true);

        LinearLayout header = row();
        header.setPadding(dp(17), dp(17), dp(15), dp(15));
        panel.addView(header);

        TextView avatar = text(
                doctor ? "BS" : "BN",
                15, TEAL, true
        );
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(
                background(0xFFE4F6F0, 0xFFE4F6F0, 12)
        );
        header.addView(
                avatar,
                new LinearLayout.LayoutParams(dp(44), dp(44))
        );

        LinearLayout titles = column();
        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(0, -2, 1f);
        titleParams.leftMargin = dp(11);
        header.addView(titles, titleParams);

        titles.addView(text(
                editing
                        ? (doctor
                           ? "Chỉnh sửa bác sĩ"
                           : "Sửa hồ sơ bệnh nhân")
                        : (doctor
                           ? "Thêm bác sĩ mới"
                           : "Thêm bệnh nhân"),
                18, DARK, true
        ));

        titles.addView(text(
                editing
                        ? "Cập nhật thông tin hồ sơ"
                        : "Nhập thông tin tài khoản mới",
                11, MUTED, false
        ));

        closeButton = text("×", 24, MUTED, false);
        closeButton.setGravity(Gravity.CENTER);
        header.addView(
                closeButton,
                new LinearLayout.LayoutParams(dp(34), dp(34))
        );
        closeButton.setOnClickListener(v -> dialog.dismiss());

        divider(panel);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        panel.addView(
                scroll,
                new LinearLayout.LayoutParams(-1, 0, 1f)
        );

        LinearLayout form = column();
        form.setPadding(
                dp(19), dp(12), dp(19), dp(25)
        );
        scroll.addView(form);

        section(form, "THÔNG TIN CÁ NHÂN");

        name = field(
                form, "Họ và tên *",
                "Nhập họ và tên",
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                150
        );

        if (!editing) {
            email = field(
                    form, "Email đăng nhập *",
                    "example@email.com",
                    InputType.TYPE_CLASS_TEXT
                            | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                    254
            );

            password = field(
                    form, "Mật khẩu tạm *",
                    "Tối thiểu 8 ký tự, gồm chữ và số",
                    InputType.TYPE_CLASS_TEXT
                            | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    128
            );
        }

        phone = field(
                form, "Số điện thoại *",
                "Bắt đầu bằng 0, đủ 10 chữ số",
                InputType.TYPE_CLASS_NUMBER, 10
        );

        gender = AdminRequiredFields.addGender(
                activity, form, ""
        );

        address = field(
                form, "Địa chỉ *",
                "Nhập địa chỉ liên hệ",
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                300
        );

        if (doctor) {
            buildDoctorFields(form);
        } else {
            buildPatientFields(form);
        }

        // Footer
        divider(panel);

        LinearLayout footer = row();
        footer.setPadding(
                dp(17), dp(12), dp(17), dp(15)
        );
        panel.addView(footer);

        cancelButton = button(
                "Hủy", LIGHT, DARK, BORDER
        );
        footer.addView(
                cancelButton,
                new LinearLayout.LayoutParams(0, dp(47), 1f)
        );

        saveButton = button(
                editing ? "Lưu thay đổi" : "Tạo tài khoản",
                TEAL, WHITE, TEAL
        );

        LinearLayout.LayoutParams saveParams =
                new LinearLayout.LayoutParams(
                        0, dp(47), 1.6f
                );
        saveParams.leftMargin = dp(10);
        footer.addView(saveButton, saveParams);

        cancelButton.setOnClickListener(v -> dialog.dismiss());
        saveButton.setOnClickListener(v -> save());

        dialog.setContentView(panel);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();

        panel.requestFocus();

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            window.setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_ALWAYS_HIDDEN
            );

            int width = activity.getResources()
                    .getDisplayMetrics().widthPixels;
            int height = activity.getResources()
                    .getDisplayMetrics().heightPixels;

            window.setLayout(
                    Math.min(width - dp(26), dp(440)),
                    Math.min((int) (height * 0.86f), dp(780))
            );
            window.setGravity(Gravity.CENTER);
        }

        if (editing) {
            name.setText(safe(profile.getFullName()));
            phone.setText(safe(profile.getPhone()));

            if (doctor) {
                specialty.setText(safe(profile.getSpecialty()));
                department.setText(safe(profile.getDepartment()));

                Object price = profile.getConsultationFee();
                if (price != null) {
                    fee.setText(
                            String.valueOf(price)
                                    .replaceFirst("\\.0$", "")
                    );
                }
                loadDoctorDetails();
            } else {
                loadPatientDetails();
            }
        } else {
            ready = true;
        }

        updateSaveButton();
    }

    // ======================================
    // 3. TRUONG RIENG CUA BAC SI
    // ======================================

    private void buildDoctorFields(LinearLayout form) {

        section(form, "CHUYÊN MÔN & PHÍ KHÁM");

        specialty = field(
                form, "Chuyên khoa *",
                "Ví dụ: Tim mạch",
                InputType.TYPE_CLASS_TEXT, 150
        );

        department = field(
                form, "Khoa / Phòng ban *",
                "Chọn khoa",
                InputType.TYPE_CLASS_TEXT, 150
        );

        AdminDepartmentPicker.attach(
                activity, department
        );

        department.setHint("Chọn khoa / Phòng ban  ▾");
        department.setShowSoftInputOnFocus(false);

        fee = field(
                form, "Phí khám (VNĐ) *",
                "Ví dụ: 200000",
                InputType.TYPE_CLASS_NUMBER, 16
        );
    }

    // ======================================
    // 4. TRUONG RIENG CUA BENH NHAN
    // ======================================

    private void buildPatientFields(LinearLayout form) {

        section(form, "THÔNG TIN SỨC KHỎE");

        addLabel(form, "Ngày sinh *");

        birth = choiceField("Chọn ngày sinh  ▾");
        form.addView(
                birth,
                new LinearLayout.LayoutParams(-1, dp(52))
        );

        birth.setOnClickListener(v -> {
            Calendar date = Calendar.getInstance();
            date.add(Calendar.YEAR, -20);

            if (birthValue.matches("\\d{4}-\\d{2}-\\d{2}")) {
                try {
                    String[] parts = birthValue.split("-");
                    date.set(
                            Integer.parseInt(parts[0]),
                            Integer.parseInt(parts[1]) - 1,
                            Integer.parseInt(parts[2])
                    );
                } catch (Exception ignored) {
                }
            }

            DatePickerDialog picker = new DatePickerDialog(
                    activity,
                    (view, year, month, day) -> {
                        birthValue = String.format(
                                Locale.ROOT, "%04d-%02d-%02d",
                                year, month + 1, day
                        );
                        birth.setText(
                                displayDate(birthValue) + "  ▾"
                        );
                        birth.setTextColor(DARK);
                    },
                    date.get(Calendar.YEAR),
                    date.get(Calendar.MONTH),
                    date.get(Calendar.DAY_OF_MONTH)
            );

            Calendar minimum = Calendar.getInstance();
            minimum.clear();
            minimum.set(1900, Calendar.JANUARY, 1);

            picker.getDatePicker().setMinDate(
                    minimum.getTimeInMillis()
            );
            picker.getDatePicker().setMaxDate(
                    System.currentTimeMillis()
            );
            picker.show();
        });

        addLabel(form, "Nhóm máu");

        blood = choiceField("Chọn nhóm máu  ▾");
        form.addView(
                blood,
                new LinearLayout.LayoutParams(-1, dp(52))
        );

        String[] bloodOptions = {
                "A+", "A-", "B+", "B-",
                "AB+", "AB-", "O+", "O-",
                "Chưa rõ"
        };

        blood.setOnClickListener(v -> {
            int selected = 8;

            for (int i = 0; i < 8; i++) {
                if (bloodOptions[i].equals(bloodValue)) {
                    selected = i;
                    break;
                }
            }

            AdminPatientChoiceDialog.show(
                    activity, blood,
                    "Chọn nhóm máu",
                    bloodOptions, selected,
                    index -> {
                        bloodValue = index == 8
                                ? ""
                                : bloodOptions[index];

                        blood.setText(
                                (bloodValue.isEmpty()
                                        ? "Chưa rõ"
                                        : bloodValue) + "  ▾"
                        );
                        blood.setTextColor(DARK);
                    }
            );
        });

        allergies = field(
                form, "Dị ứng",
                "Ví dụ: Dị ứng penicillin",
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                500
        );

        allergies.setSingleLine(false);
        allergies.setGravity(Gravity.TOP);

        LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams)
                        allergies.getLayoutParams();
        params.height = dp(85);
        allergies.setLayoutParams(params);
    }

    // ======================================
    // 5. TAI DU LIEU BAC SI
    // ======================================

    private void loadDoctorDetails() {

        SupabaseClient.getInstance().getApi()
                .getAdminDashboardProfile(
                        "eq." + profile.getId(),
                        "gender,address"
                )
                .enqueue(new Callback<List<JsonObject>>() {

                    @Override
                    public void onResponse(
                            Call<List<JsonObject>> call,
                            Response<List<JsonObject>> response
                    ) {
                        if (!active()) return;

                        if (response.isSuccessful()
                                && response.body() != null
                                && !response.body().isEmpty()) {

                            JsonObject item = response.body().get(0);

                            gender.setValue(get(item, "gender"));
                            address.setText(get(item, "address"));
                            ready = true;

                        } else {
                            toast("Không tải được giới tính, địa chỉ "
                                    + "bác sĩ. Kiểm tra cột profiles.");
                        }

                        updateSaveButton();
                    }

                    @Override
                    public void onFailure(
                            Call<List<JsonObject>> call,
                            Throwable error
                    ) {
                        if (active()) {
                            toast("Lỗi kết nối khi tải hồ sơ bác sĩ");
                            updateSaveButton();
                        }
                    }
                });
    }

    // ======================================
    // 6. TAI DU LIEU BENH NHAN
    // ======================================

    private void loadPatientDetails() {

        JsonObject request = new JsonObject();
        request.addProperty(
                "p_profile_id", profile.getId()
        );

        SupabaseClient.getInstance().getApi()
                .adminReadPatientForEdit(request)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {
                        if (!active()) return;

                        if (response.isSuccessful()
                                && response.body() != null) {

                            JsonObject item = response.body();

                            name.setText(get(item, "full_name"));
                            phone.setText(get(item, "phone"));
                            gender.setValue(get(item, "gender"));
                            address.setText(get(item, "address"));

                            birthValue = get(item, "date_of_birth");
                            if (birthValue.matches(
                                    "\\d{4}-\\d{2}-\\d{2}"
                            )) {
                                birth.setText(
                                        displayDate(birthValue) + "  ▾"
                                );
                                birth.setTextColor(DARK);
                            }

                            bloodValue = get(item, "blood_type");
                            blood.setText(
                                    (bloodValue.isEmpty()
                                            ? "Chưa rõ"
                                            : bloodValue) + "  ▾"
                            );
                            blood.setTextColor(DARK);

                            allergies.setText(
                                    get(item, "allergies")
                            );

                            ready = true;
                        } else {
                            toast("Không tải được hồ sơ bệnh nhân");
                        }

                        updateSaveButton();
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable error
                    ) {
                        if (active()) {
                            toast("Lỗi kết nối khi tải hồ sơ bệnh nhân");
                            updateSaveButton();
                        }
                    }
                });
    }

    // ======================================
    // 7. VALIDATE VA TAO REQUEST
    // ======================================

    private void save() {

        if (!ready || saving) return;

        String fullName = value(name)
                .replaceAll("\\s+", " ");
        String phoneValue = value(phone);
        String addressValue = value(address);
        String genderValue = gender.getValue();

        if (fullName.length() < 2
                || fullName.length() > 150
                || !fullName.matches(
                "[\\p{L}\\p{M}]"
                        + "[\\p{L}\\p{M} .'-]*"
        )) {
            error(name, "Họ tên không hợp lệ");
            return;
        }

        if (!AdminRequiredFields.validPhone(phoneValue)) {
            error(phone,
                    "Số điện thoại bắt đầu bằng 0, đủ 10 số");
            return;
        }

        if (!AdminRequiredFields.validGender(genderValue)) {
            toast("Vui lòng chọn giới tính");
            return;
        }

        if (!AdminRequiredFields.validAddress(addressValue)) {
            error(address,
                    "Địa chỉ bắt buộc, dài từ 5 đến 300 ký tự");
            return;
        }

        JsonObject payload = new JsonObject();

        payload.addProperty("full_name", fullName);
        payload.addProperty("phone", phoneValue);
        payload.addProperty("gender", genderValue);
        payload.addProperty("address", addressValue);

        if (!editing) {
            String emailValue = value(email)
                    .toLowerCase(Locale.ROOT);
            String passwordValue =
                    password.getText().toString();

            if (!Patterns.EMAIL_ADDRESS
                    .matcher(emailValue).matches()) {
                error(email, "Email không hợp lệ");
                return;
            }

            if (passwordValue.length() < 8
                    || passwordValue.length() > 128
                    || !passwordValue.matches("(?s).*[A-Za-z].*")
                    || !passwordValue.matches("(?s).*[0-9].*")) {
                error(password,
                        "Mật khẩu cần 8–128 ký tự, gồm chữ và số");
                return;
            }

            payload.addProperty("email", emailValue);
            payload.addProperty("password", passwordValue);
        }

        if (doctor) {

            String specialtyValue = value(specialty);
            String departmentValue = value(department);
            String feeValue = value(fee);

            if (specialtyValue.length() < 2
                    || specialtyValue.length() > 150) {
                error(specialty, "Vui lòng nhập chuyên khoa");
                return;
            }

            if (departmentValue.isEmpty()) {
                toast("Vui lòng chọn khoa / phòng ban");
                return;
            }

            long feeNumber;

            try {
                feeNumber = Long.parseLong(feeValue);
                if (feeNumber < 0
                        || feeNumber > 9007199254740991L) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                error(fee, "Phí khám phải là số nguyên không âm");
                return;
            }

            payload.addProperty("specialty", specialtyValue);
            payload.addProperty("department", departmentValue);
            payload.addProperty("consultation_fee", feeNumber);

            if (editing) {
                payload.addProperty(
                        "doctor_id", profile.getId()
                );
            }

        } else {

            if (birthValue.isEmpty()) {
                toast("Vui lòng chọn ngày sinh");
                return;
            }

            payload.addProperty("date_of_birth", birthValue);
            payload.addProperty("blood_type", bloodValue);
            payload.addProperty("allergies", value(allergies));

            if (editing) {
                payload.addProperty(
                        "profile_id", profile.getId()
                );
            }
        }

        if (TextUtils.isEmpty(
                SupabaseClient.getInstance().getAccessToken()
        )) {
            toast("Vui lòng đăng nhập lại");
            return;
        }

        setSaving(true);

        Call<JsonObject> request;

        if (doctor) {
            request = editing
                    ? SupabaseClient.getInstance()
                    .getApi().updateDoctor(payload)
                    : SupabaseClient.getInstance()
                    .getApi().createDoctor(payload);
        } else if (editing) {
            JsonObject body = new JsonObject();
            body.add("p_payload", payload);

            request = SupabaseClient.getInstance()
                    .getApi().adminUpdatePatientSecure(body);
        } else {
            request = SupabaseClient.getInstance()
                    .getApi().adminCreatePatient(payload);
        }

        request.enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(
                    Call<JsonObject> call,
                    Response<JsonObject> response
            ) {
                if (!active()) return;
                setSaving(false);

                JsonObject result = response.body();

                if (!response.isSuccessful()) {
                    toast(apiError(response));
                    return;
                }

                if (result != null
                        && result.has("error")
                        && !result.get("error").isJsonNull()) {
                    toast("Lỗi: " + get(result, "error"));
                    return;
                }

                if (result != null
                        && result.has("success")
                        && !result.get("success").isJsonNull()
                        && !result.get("success").getAsBoolean()) {
                    toast("Máy chủ không xác nhận thành công");
                    return;
                }

                dialog.dismiss();

                toast(editing
                        ? "Cập nhật hồ sơ thành công"
                        : "Tạo tài khoản thành công");

                if (onSuccess != null) {
                    onSuccess.run();
                }
            }

            @Override
            public void onFailure(
                    Call<JsonObject> call,
                    Throwable error
            ) {
                if (!active()) return;
                setSaving(false);

                toast("Không nhận được phản hồi. "
                        + "Kiểm tra Supabase trước khi gửi lại.");
            }
        });
    }

    // ======================================
    // 8. CAC HAM GIAO DIEN
    // ======================================

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private void section(
            LinearLayout parent,
            String title
    ) {
        TextView label = text(title, 12, TEAL, true);
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(17);
        params.bottomMargin = dp(8);
        parent.addView(label, params);
    }

    private void addLabel(
            LinearLayout parent,
            String label
    ) {
        TextView text = text(label, 12, DARK, true);
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(12);
        params.bottomMargin = dp(7);
        parent.addView(text, params);
    }

    private EditText field(
            LinearLayout parent,
            String label,
            String hint,
            int inputType,
            int maxLength
    ) {
        addLabel(parent, label);

        EditText input = new EditText(activity);
        input.setInputType(inputType);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setTextColor(DARK);
        input.setHintTextColor(MUTED);
        input.setHint(hint);
        input.setSaveEnabled(false);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));

        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(maxLength)
        });

        input.setBackground(background(LIGHT, BORDER, 11));
        parent.addView(
                input,
                new LinearLayout.LayoutParams(-1, dp(52))
        );

        return input;
    }

    private TextView choiceField(String hint) {
        TextView view = text(hint, 14, MUTED, false);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(dp(12), 0, dp(12), 0);
        view.setBackground(background(LIGHT, BORDER, 11));
        view.setClickable(true);
        return view;
    }

    private TextView button(
            String title,
            int fill,
            int color,
            int stroke
    ) {
        TextView view = text(title, 14, color, true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(background(fill, stroke, 11));
        return view;
    }

    private TextView text(
            String content,
            int size,
            int color,
            boolean bold
    ) {
        TextView view = new TextView(activity);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable background(
            int fill,
            int stroke,
            int radius
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private void divider(LinearLayout parent) {
        View line = new View(activity);
        line.setBackgroundColor(BORDER);
        parent.addView(
                line,
                new LinearLayout.LayoutParams(-1, dp(1))
        );
    }

    // ======================================
    // 9. CAC HAM HO TRO
    // ======================================

    private void updateSaveButton() {
        if (saveButton == null) return;
        saveButton.setEnabled(ready && !saving);
        saveButton.setAlpha(
                ready && !saving ? 1f : 0.55f
        );
        saveButton.setText(
                !ready ? "Đang tải hồ sơ..."
                        : saving ? "Đang lưu..."
                          : editing ? "Lưu thay đổi"
                            : "Tạo tài khoản"
        );
    }

    private void setSaving(boolean value) {
        saving = value;
        updateSaveButton();
        cancelButton.setEnabled(!saving);
        closeButton.setEnabled(!saving);
        dialog.setCancelable(!saving);
        dialog.setCanceledOnTouchOutside(!saving);
    }

    private void error(EditText input, String message) {
        input.setError(message);
        input.requestFocus();
    }

    private String value(EditText input) {
        return input.getText().toString().trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String get(JsonObject object, String key) {
        if (object == null) return "";
        JsonElement element = object.get(key);
        return element == null
                || element.isJsonNull()
                || !element.isJsonPrimitive()
                ? "" : element.getAsString().trim();
    }

    private String displayDate(String date) {
        if (date == null
                || !date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return "Chọn ngày sinh";
        }
        return date.substring(8, 10) + "/"
                + date.substring(5, 7) + "/"
                + date.substring(0, 4);
    }

    private String apiError(Response<JsonObject> response) {
        String fallback = "HTTP " + response.code();

        try {
            if (response.errorBody() != null) {
                JSONObject json = new JSONObject(
                        response.errorBody().string()
                );

                String message = json.optString(
                        "message",
                        json.optString("error", fallback)
                );

                return message.isEmpty()
                        ? fallback : message;
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private boolean active() {
        return dialog != null
                && dialog.isShowing()
                && !activity.isFinishing()
                && !activity.isDestroyed();
    }

    private void toast(String message) {
        Toast.makeText(
                activity, message, Toast.LENGTH_LONG
        ).show();
    }

    private int dp(int value) {
        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }
}
