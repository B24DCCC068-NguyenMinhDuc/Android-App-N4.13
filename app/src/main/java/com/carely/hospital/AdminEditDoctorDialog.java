
package com.carely.hospital;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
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
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.math.BigDecimal;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminEditDoctorDialog {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF1E3430;
    private static final int MUTED = 0xFF64748B;
    private static final int BORDER = 0xFFE0EBE7;
    private static final int LIGHT = 0xFFF8FBFA;

    private AdminEditDoctorDialog() {
    }

    public static void show(
            Activity activity,
            Profile doctor,
            Runnable onSuccess
    ) {

        if (activity.isFinishing()
                || activity.isDestroyed()) {
            return;
        }

        if (doctor == null ||
                !"doctor".equalsIgnoreCase(doctor.getRole()) ||
                TextUtils.isEmpty(doctor.getId())) {

            toast(activity, "Không tìm thấy bác sĩ");
            return;
        }

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(
                rounded(activity, Color.WHITE, 20, 0)
        );
        root.setClipToOutline(true);

        // Khong tu dong mo ban phim khi hien dialog
        root.setFocusableInTouchMode(true);

        // ==================================
        // 1. HEADER
        // ==================================

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(
                dp(activity, 18),
                dp(activity, 16),
                dp(activity, 18),
                dp(activity, 16)
        );

        root.addView(header);

        TextView icon = text(
                activity, "✎", 23, Color.WHITE, true
        );

        icon.setGravity(Gravity.CENTER);
        icon.setBackground(
                rounded(activity, TEAL, 12, 0)
        );

        header.addView(
                icon,
                new LinearLayout.LayoutParams(
                        dp(activity, 46),
                        dp(activity, 46)
                )
        );

        LinearLayout titles = new LinearLayout(activity);
        titles.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );

        titleParams.leftMargin = dp(activity, 12);
        header.addView(titles, titleParams);

        titles.addView(text(
                activity,
                "Chỉnh sửa bác sĩ",
                18,
                DARK,
                true
        ));

        titles.addView(text(
                activity,
                "Cập nhật thông tin bác sĩ",
                11,
                MUTED,
                false
        ));

        TextView close = text(
                activity, "✕", 19, MUTED, false
        );

        close.setGravity(Gravity.CENTER);

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(activity, 36),
                        dp(activity, 36)
                )
        );

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        divider(activity, root);

        // ==================================
        // 2. VUNG CUON
        // ==================================

        ScrollView scroll = new ScrollView(activity);

        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setSmoothScrollingEnabled(true);
        scroll.setClipToPadding(false);

        // QUAN TRONG:
        // ScrollView su dung weight = 1.
        // Khi ban phim mo, vung nay co the co lai.
        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                )
        );

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(
                dp(activity, 20),
                dp(activity, 12),
                dp(activity, 20),
                dp(activity, 26)
        );

        scroll.addView(form);

        section(activity, form, "THÔNG TIN BÁC SĨ");

        EditText etName = field(
                activity,
                scroll,
                form,
                "Họ và tên *",
                "Nhập họ và tên",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                safe(doctor.getFullName())
        );

        EditText etPhone = field(
                activity,
                scroll,
                form,
                "Số điện thoại",
                "Nhập số điện thoại",
                InputType.TYPE_CLASS_PHONE,
                safe(doctor.getPhone())
        );

        section(
                activity,
                form,
                "CHUYÊN MÔN & PHÍ KHÁM"
        );

        EditText etSpecialty = field(
                activity,
                scroll,
                form,
                "Chuyên khoa *",
                "Ví dụ: Ngoại thần kinh",
                InputType.TYPE_CLASS_TEXT,
                safe(doctor.getSpecialty())
        );

        EditText etDepartment = field(
                activity,
                scroll,
                form,
                "Khoa / Phòng ban *",
                "Ví dụ: Thần kinh",
                InputType.TYPE_CLASS_TEXT,
                safe(doctor.getDepartment())
        );

        EditText etFee = field(
                activity,
                scroll,
                form,
                "Phí khám (VNĐ) *",
                "Ví dụ: 300000",
                InputType.TYPE_CLASS_NUMBER,
                feeText(doctor.getConsultationFee())
        );

        // ==================================
        // 3. FOOTER
        // ==================================

        divider(activity, root);

        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setPadding(
                dp(activity, 18),
                dp(activity, 12),
                dp(activity, 18),
                dp(activity, 14)
        );

        root.addView(footer);

        TextView cancel = text(
                activity, "Hủy", 14, DARK, true
        );

        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(
                rounded(activity, LIGHT, 12, BORDER)
        );

        footer.addView(
                cancel,
                new LinearLayout.LayoutParams(
                        0,
                        dp(activity, 48),
                        1f
                )
        );

        TextView save = text(
                activity,
                "✓  Lưu thay đổi",
                14,
                Color.WHITE,
                true
        );

        save.setGravity(Gravity.CENTER);
        save.setBackground(
                rounded(activity, TEAL, 12, 0)
        );

        LinearLayout.LayoutParams saveParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(activity, 48),
                        1.7f
                );

        saveParams.leftMargin = dp(activity, 10);
        footer.addView(save, saveParams);

        cancel.setOnClickListener(
                v -> dialog.dismiss()
        );

        // ==================================
        // 4. HIEN THI - SUA LOI BAN PHIM
        // ==================================

        dialog.setContentView(root);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();

        if (window != null) {
            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            // Yeu cau Android THU NHO
            // cua so khi ban phim xuat hien.
            window.setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_ADJUST_RESIZE
                            |
                            WindowManager.LayoutParams
                                    .SOFT_INPUT_STATE_ALWAYS_HIDDEN
            );

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams attributes =
                    window.getAttributes();
            attributes.dimAmount = 0.5f;
            window.setAttributes(attributes);
        }

        dialog.show();

        root.requestFocus();

        if (window != null) {
            int screenWidth = activity.getResources()
                    .getDisplayMetrics().widthPixels;

            // QUAN TRONG:
            // Khong dung 0.82 * screenHeight nua.
            // MATCH_PARENT de he thong tu resize
            // theo ban phim khi go.
            window.setLayout(
                    Math.round(screenWidth * 0.93f),
                    ViewGroup.LayoutParams.MATCH_PARENT
            );

            window.setGravity(Gravity.CENTER);
        }

        // ==================================
        // 5. KIEM TRA VA LUU THAY DOI
        // ==================================

        save.setOnClickListener(v -> {

            String fullName = value(etName);
            String phone = value(etPhone);
            String specialty = value(etSpecialty);
            String department = value(etDepartment);
            String feeInput = value(etFee);

            if (fullName.isEmpty() ||
                    fullName.length() > 150) {

                etName.setError("Họ tên không hợp lệ");
                etName.requestFocus();
                return;
            }

            if (phone.length() > 20) {
                etPhone.setError(
                        "Số điện thoại không hợp lệ"
                );
                etPhone.requestFocus();
                return;
            }

            if (specialty.isEmpty() ||
                    specialty.length() > 150) {

                etSpecialty.setError(
                        "Chuyên khoa không hợp lệ"
                );
                etSpecialty.requestFocus();
                return;
            }

            if (department.isEmpty() ||
                    department.length() > 150) {

                etDepartment.setError(
                        "Khoa/phòng ban không hợp lệ"
                );
                etDepartment.requestFocus();
                return;
            }

            long fee;

            try {
                BigDecimal amount =
                        new BigDecimal(feeInput);

                if (amount.signum() < 0 ||
                        amount.compareTo(
                                new BigDecimal("1000000000")
                        ) > 0) {
                    throw new NumberFormatException();
                }

                fee = amount.longValueExact();

            } catch (Exception e) {
                etFee.setError(
                        "Phí khám phải là số VNĐ hợp lệ"
                );
                etFee.requestFocus();
                return;
            }

            String token = SupabaseClient
                    .getInstance()
                    .getAccessToken();

            if (TextUtils.isEmpty(token)) {
                toast(
                        activity,
                        "Vui lòng đăng nhập lại"
                );
                return;
            }

            JsonObject body = new JsonObject();

            body.addProperty(
                    "doctor_id", doctor.getId()
            );
            body.addProperty(
                    "full_name", fullName
            );
            body.addProperty(
                    "phone", phone
            );
            body.addProperty(
                    "specialty", specialty
            );
            body.addProperty(
                    "department", department
            );
            body.addProperty(
                    "consultation_fee", fee
            );

            loading(dialog, save, cancel, close, true);

            SupabaseClient.getInstance()
                    .getApi()
                    .updateDoctor(body)
                    .enqueue(new Callback<JsonObject>() {

                        @Override
                        public void onResponse(
                                Call<JsonObject> call,
                                Response<JsonObject> response
                        ) {

                            if (activity.isFinishing() ||
                                    activity.isDestroyed() ||
                                    !dialog.isShowing()) {
                                return;
                            }

                            loading(
                                    dialog, save, cancel,
                                    close, false
                            );

                            if (response.isSuccessful()) {
                                dialog.dismiss();

                                toast(
                                        activity,
                                        "Cập nhật bác sĩ thành công!"
                                );

                                if (onSuccess != null) {
                                    onSuccess.run();
                                }
                            } else {
                                toast(
                                        activity,
                                        errorMessage(response)
                                );
                            }
                        }

                        @Override
                        public void onFailure(
                                Call<JsonObject> call,
                                Throwable error
                        ) {

                            if (activity.isFinishing() ||
                                    activity.isDestroyed() ||
                                    !dialog.isShowing()) {
                                return;
                            }

                            loading(
                                    dialog, save, cancel,
                                    close, false
                            );

                            toast(
                                    activity,
                                    "Lỗi kết nối. Kiểm tra hồ sơ " +
                                            "trước khi thử lại."
                            );
                        }
                    });
        });
    }

    // ==================================
    // 6. TAO O NHAP CO TU CUON
    // ==================================

    private static EditText field(
            Activity activity,
            ScrollView scroll,
            LinearLayout parent,
            String label,
            String hint,
            int inputType,
            String initialValue
    ) {

        TextView labelView = text(
                activity, label, 12, DARK, true
        );

        LinearLayout.LayoutParams labelParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        labelParams.topMargin = dp(activity, 14);
        labelParams.bottomMargin = dp(activity, 7);
        parent.addView(labelView, labelParams);

        EditText input = new EditText(activity);
        input.setTextSize(14);
        input.setTextColor(DARK);
        input.setHintTextColor(MUTED);
        input.setInputType(inputType);
        input.setSingleLine(true);
        input.setText(initialValue);
        input.setHint(hint);
        input.setSaveEnabled(false);

        input.setPadding(
                dp(activity, 14),
                0,
                dp(activity, 14),
                0
        );

        input.setBackground(
                rounded(activity, LIGHT, 10, BORDER)
        );

        parent.addView(
                input,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 52)
                )
        );

        // TU DONG CUON DEN O DANG GO
        input.setOnFocusChangeListener(
                (view, focused) -> {

                    input.setBackground(
                            rounded(
                                    activity,
                                    LIGHT,
                                    10,
                                    focused ? TEAL : BORDER
                            )
                    );

                    if (focused) {
                        scroll.postDelayed(() -> {
                            if (!activity.isFinishing()
                                    && !activity.isDestroyed()) {

                                int target =
                                        labelView.getTop()
                                                - dp(activity, 12);

                                scroll.smoothScrollTo(
                                        0,
                                        Math.max(0, target)
                                );
                            }
                        }, 300);
                    }
                }
        );

        return input;
    }

    // ==================================
    // 7. CAC HAM HO TRO
    // ==================================

    private static void section(
            Activity activity,
            LinearLayout parent,
            String title
    ) {
        TextView label = text(
                activity, title, 12, TEAL, true
        );

        label.setPadding(
                0, dp(activity, 16),
                0, dp(activity, 4)
        );

        parent.addView(label);
    }

    private static TextView text(
            Activity activity,
            String value,
            int size,
            int color,
            boolean bold
    ) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private static GradientDrawable rounded(
            Activity activity,
            int color,
            int radius,
            int stroke
    ) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(activity, radius));

        if (stroke != 0) {
            shape.setStroke(dp(activity, 1), stroke);
        }

        return shape;
    }

    private static void divider(
            Activity activity,
            LinearLayout parent
    ) {
        View line = new View(activity);
        line.setBackgroundColor(BORDER);

        parent.addView(
                line,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 1)
                )
        );
    }

    private static String errorMessage(
            Response<JsonObject> response
    ) {
        if (response.code() == 401) {
            return "Phiên đăng nhập hết hạn";
        }

        if (response.code() == 403) {
            return "Bạn không có quyền cập nhật bác sĩ";
        }

        if (response.code() == 404) {
            return "Bác sĩ không còn tồn tại";
        }

        String fallback = "Lỗi cập nhật (HTTP " +
                response.code() + ")";

        try {
            if (response.errorBody() != null) {
                JSONObject json = new JSONObject(
                        response.errorBody().string()
                );

                return json.optString(
                        "message", fallback
                );
            }
        } catch (Exception ignored) {
        }

        return fallback;
    }

    private static void loading(
            Dialog dialog,
            TextView save,
            TextView cancel,
            TextView close,
            boolean value
    ) {
        save.setEnabled(!value);
        cancel.setEnabled(!value);
        close.setEnabled(!value);
        save.setAlpha(value ? 0.6f : 1f);
        save.setText(
                value ? "Đang lưu..." : "✓  Lưu thay đổi"
        );
        dialog.setCancelable(!value);
        dialog.setCanceledOnTouchOutside(!value);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String value(EditText input) {
        return input.getText().toString().trim();
    }

    private static String feeText(Object amount) {
        if (amount == null) return "0";

        try {
            return new BigDecimal(
                    String.valueOf(amount)
            ).stripTrailingZeros().toPlainString();
        } catch (Exception e) {
            return "0";
        }
    }

    private static int dp(
            Activity activity,
            int value
    ) {
        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private static void toast(
            Activity activity,
            String message
    ) {
        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
