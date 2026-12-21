
package com.carely.hospital;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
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
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminCreateDoctorDialog {

    private static final int TEAL =
            Color.rgb(13, 148, 136);

    private static final int DARK =
            Color.rgb(30, 52, 48);

    private static final int MUTED =
            Color.rgb(107, 126, 122);

    private static final int INPUT_BG =
            Color.rgb(248, 251, 250);

    private static final int BORDER =
            Color.rgb(224, 235, 231);

    private static final int LIGHT_TEAL =
            Color.rgb(230, 247, 243);

    private AdminCreateDoctorDialog() {
    }

    // =========================================
    // 1. MO GIAO DIEN THEM BAC SI
    // =========================================

    public static void show(
            Activity activity,
            Runnable onSuccess
    ) {

        if (activity.isFinishing()
                || activity.isDestroyed()) {
            return;
        }

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        // CARD CHINH
        LinearLayout root =
                new LinearLayout(activity);

        root.setOrientation(
                LinearLayout.VERTICAL
        );

        root.setBackground(
                rounded(
                        activity,
                        Color.WHITE,
                        22,
                        Color.TRANSPARENT
                )
        );

        root.setClipToOutline(true);

        // =========================================
        // 2. HEADER
        // =========================================

        LinearLayout header =
                new LinearLayout(activity);

        header.setOrientation(
                LinearLayout.HORIZONTAL
        );

        header.setGravity(
                Gravity.CENTER_VERTICAL
        );

        header.setPadding(
                dp(activity, 20),
                dp(activity, 18),
                dp(activity, 16),
                dp(activity, 16)
        );

        root.addView(
                header,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        TextView icon = makeText(
                activity,
                "✚",
                24,
                Color.WHITE,
                true
        );

        icon.setGravity(Gravity.CENTER);

        icon.setBackground(
                rounded(
                        activity,
                        TEAL,
                        14,
                        Color.TRANSPARENT
                )
        );

        header.addView(
                icon,
                new LinearLayout.LayoutParams(
                        dp(activity, 48),
                        dp(activity, 48)
                )
        );

        LinearLayout heading =
                new LinearLayout(activity);

        heading.setOrientation(
                LinearLayout.VERTICAL
        );

        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );

        headingParams.setMargins(
                dp(activity, 12),
                0,
                dp(activity, 4),
                0
        );

        header.addView(
                heading,
                headingParams
        );

        TextView title = makeText(
                activity,
                "Thêm bác sĩ mới",
                19,
                DARK,
                true
        );

        heading.addView(title);

        TextView subtitle = makeText(
                activity,
                "Tạo tài khoản và hồ sơ bác sĩ",
                11,
                MUTED,
                false
        );

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subtitleParams.topMargin =
                dp(activity, 4);

        heading.addView(
                subtitle,
                subtitleParams
        );

        TextView close = makeText(
                activity,
                "✕",
                18,
                MUTED,
                false
        );

        close.setGravity(Gravity.CENTER);

        close.setBackground(
                rounded(
                        activity,
                        INPUT_BG,
                        20,
                        Color.TRANSPARENT
                )
        );

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(activity, 34),
                        dp(activity, 34)
                )
        );

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        addDivider(activity, root);

        // =========================================
        // 3. PHAN NOI DUNG CO THE CUON
        // =========================================

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(false);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                )
        );

        LinearLayout content =
                new LinearLayout(activity);

        content.setOrientation(
                LinearLayout.VERTICAL
        );

        content.setPadding(
                dp(activity, 20),
                dp(activity, 16),
                dp(activity, 20),
                dp(activity, 20)
        );

        scroll.addView(content);

        // =========================================
        // 4. THONG TIN CO BAN
        // =========================================

        addSection(
                activity,
                content,
                "01",
                "THÔNG TIN CƠ BẢN"
        );

        EditText name = addField(
                activity,
                content,
                "Họ và tên",
                "VD: Nguyễn Văn An",
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                false
        );

        EditText email = addField(
                activity,
                content,
                "Email đăng nhập",
                "VD: doctor@example.com",
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                false
        );

        EditText password = addField(
                activity,
                content,
                "Mật khẩu tạm",
                "Tối thiểu 8 ký tự",
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                true
        );

        EditText phone = addField(
                activity,
                content,
                "Số điện thoại (không bắt buộc)",
                "VD: 0912345678",
                InputType.TYPE_CLASS_PHONE,
                false
        );

        // =========================================
        // 5. CHUYEN MON VA PHI KHAM
        // =========================================

        addSection(
                activity,
                content,
                "02",
                "CHUYÊN MÔN & PHÍ KHÁM"
        );

        EditText specialty = addField(
                activity,
                content,
                "Chuyên khoa",
                "VD: Tim mạch",
                InputType.TYPE_CLASS_TEXT,
                false
        );

        EditText department = addField(
                activity,
                content,
                "Khoa / Phòng ban",
                "VD: Khoa Tim mạch",
                InputType.TYPE_CLASS_TEXT,
                false
        );

        EditText fee = addField(
                activity,
                content,
                "Phí khám (VNĐ)",
                "VD: 200000",
                InputType.TYPE_CLASS_NUMBER,
                false
        );

        TextView note = makeText(
                activity,
                "Thông tin bác sĩ sẽ được lưu trên Supabase. " +
                        "Tài khoản mới có vai trò Bác sĩ.",
                11,
                MUTED,
                false
        );

        note.setPadding(
                dp(activity, 12),
                dp(activity, 10),
                dp(activity, 12),
                dp(activity, 10)
        );

        note.setBackground(
                rounded(
                        activity,
                        LIGHT_TEAL,
                        10,
                        Color.TRANSPARENT
                )
        );

        LinearLayout.LayoutParams noteParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        noteParams.topMargin =
                dp(activity, 12);

        content.addView(note, noteParams);

        // =========================================
        // 6. FOOTER - NUT HUY VA TAO BAC SI
        // =========================================

        addDivider(activity, root);

        LinearLayout footer =
                new LinearLayout(activity);

        footer.setOrientation(
                LinearLayout.HORIZONTAL
        );

        footer.setPadding(
                dp(activity, 20),
                dp(activity, 14),
                dp(activity, 20),
                dp(activity, 16)
        );

        footer.setGravity(
                Gravity.CENTER_VERTICAL
        );

        root.addView(footer);

        TextView cancel = makeText(
                activity,
                "Hủy",
                14,
                DARK,
                true
        );

        cancel.setGravity(Gravity.CENTER);

        cancel.setBackground(
                rounded(
                        activity,
                        INPUT_BG,
                        12,
                        BORDER
                )
        );

        footer.addView(
                cancel,
                new LinearLayout.LayoutParams(
                        0,
                        dp(activity, 48),
                        1f
                )
        );

        TextView create = makeText(
                activity,
                "✚  Tạo bác sĩ",
                14,
                Color.WHITE,
                true
        );

        create.setGravity(Gravity.CENTER);

        create.setBackground(
                rounded(
                        activity,
                        TEAL,
                        12,
                        Color.TRANSPARENT
                )
        );

        LinearLayout.LayoutParams createParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(activity, 48),
                        1.65f
                );

        createParams.leftMargin =
                dp(activity, 10);

        footer.addView(
                create,
                createParams
        );

        cancel.setOnClickListener(
                v -> dialog.dismiss()
        );

        // =========================================
        // 7. HIEN THI DIALOG
        // =========================================

        dialog.setContentView(root);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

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

        if (window != null) {

            int screenWidth =
                    activity.getResources()
                            .getDisplayMetrics()
                            .widthPixels;

            int screenHeight =
                    activity.getResources()
                            .getDisplayMetrics()
                            .heightPixels;

            int width =
                    Math.round(screenWidth * 0.93f);

            int height =
                    Math.min(
                            dp(activity, 730),
                            Math.round(screenHeight * 0.83f)
                    );

            window.setLayout(width, height);
        }

        // =========================================
        // 8. XU LY NUT TAO BAC SI
        // =========================================

        create.setOnClickListener(v -> {

            String fullName = value(name);

            String doctorEmail =
                    value(email)
                            .toLowerCase(Locale.ROOT);

            String doctorPassword =
                    password.getText().toString();

            String doctorPhone = value(phone);
            String doctorSpecialty = value(specialty);
            String doctorDepartment = value(department);
            String feeText = value(fee);

            if (fullName.isEmpty()) {

                name.setError(
                        "Vui lòng nhập họ và tên"
                );

                name.requestFocus();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS
                    .matcher(doctorEmail)
                    .matches()) {

                email.setError(
                        "Email không hợp lệ"
                );

                email.requestFocus();
                return;
            }

            if (doctorPassword.length() < 8) {

                password.setError(
                        "Mật khẩu tối thiểu 8 ký tự"
                );

                password.requestFocus();
                return;
            }

            if (doctorSpecialty.isEmpty()) {

                specialty.setError(
                        "Vui lòng nhập chuyên khoa"
                );

                specialty.requestFocus();
                return;
            }

            if (doctorDepartment.isEmpty()) {

                department.setError(
                        "Vui lòng nhập khoa"
                );

                department.requestFocus();
                return;
            }

            long consultationFee;

            try {

                consultationFee =
                        Long.parseLong(feeText);

                if (consultationFee < 0 ||
                        consultationFee > 9007199254740991L) {

                    throw new NumberFormatException();
                }

            } catch (NumberFormatException e) {

                fee.setError(
                        "Phí khám không hợp lệ"
                );

                fee.requestFocus();
                return;
            }

            String token =
                    SupabaseClient.getInstance()
                            .getAccessToken();

            if (TextUtils.isEmpty(token)) {

                showToast(
                        activity,
                        "Phiên đăng nhập đã mất. " +
                                "Vui lòng đăng nhập lại."
                );

                return;
            }

            JsonObject body = new JsonObject();

            body.addProperty(
                    "full_name",
                    fullName
            );

            body.addProperty(
                    "email",
                    doctorEmail
            );

            body.addProperty(
                    "password",
                    doctorPassword
            );

            body.addProperty(
                    "phone",
                    doctorPhone
            );

            body.addProperty(
                    "specialty",
                    doctorSpecialty
            );

            body.addProperty(
                    "department",
                    doctorDepartment
            );

            body.addProperty(
                    "consultation_fee",
                    consultationFee
            );

            setLoading(
                    dialog,
                    create,
                    cancel,
                    close,
                    true
            );

            SupabaseClient.getInstance()
                    .getApi()
                    .createDoctor(body)
                    .enqueue(
                            new Callback<JsonObject>() {

                                @Override
                                public void onResponse(
                                        Call<JsonObject> call,
                                        Response<JsonObject> response
                                ) {

                                    if (activity.isFinishing()
                                            || activity.isDestroyed()
                                            || !dialog.isShowing()) {
                                        return;
                                    }

                                    setLoading(
                                            dialog,
                                            create,
                                            cancel,
                                            close,
                                            false
                                    );

                                    if (response.isSuccessful()) {

                                        password.setText("");

                                        dialog.dismiss();

                                        showToast(
                                                activity,
                                                "Thêm bác sĩ thành công!"
                                        );

                                        if (onSuccess != null) {
                                            onSuccess.run();
                                        }

                                    } else {

                                        showToast(
                                                activity,
                                                parseError(response)
                                        );
                                    }
                                }

                                @Override
                                public void onFailure(
                                        Call<JsonObject> call,
                                        Throwable error
                                ) {

                                    if (activity.isFinishing()
                                            || activity.isDestroyed()
                                            || !dialog.isShowing()) {
                                        return;
                                    }

                                    setLoading(
                                            dialog,
                                            create,
                                            cancel,
                                            close,
                                            false
                                    );

                                    showToast(
                                            activity,
                                            "Không nhận được phản hồi. " +
                                                    "Hãy kiểm tra danh sách bác sĩ " +
                                                    "trước khi gửi lại."
                                    );
                                }
                            });
        });
    }

    // =========================================
    // 9. TAO NHAN PHAN LOAI
    // =========================================

    private static void addSection(
            Activity activity,
            LinearLayout parent,
            String number,
            String title
    ) {

        LinearLayout row =
                new LinearLayout(activity);

        row.setOrientation(
                LinearLayout.HORIZONTAL
        );

        row.setGravity(
                Gravity.CENTER_VERTICAL
        );

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        rowParams.topMargin =
                dp(activity, 14);

        rowParams.bottomMargin =
                dp(activity, 8);

        parent.addView(row, rowParams);

        TextView numberView = makeText(
                activity,
                number,
                11,
                TEAL,
                true
        );

        numberView.setGravity(Gravity.CENTER);

        numberView.setBackground(
                rounded(
                        activity,
                        LIGHT_TEAL,
                        7,
                        Color.TRANSPARENT
                )
        );

        row.addView(
                numberView,
                new LinearLayout.LayoutParams(
                        dp(activity, 30),
                        dp(activity, 26)
                )
        );

        TextView sectionTitle = makeText(
                activity,
                title,
                12,
                TEAL,
                true
        );

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        titleParams.leftMargin =
                dp(activity, 9);

        row.addView(
                sectionTitle,
                titleParams
        );
    }

    // =========================================
    // 10. TAO TRUONG NHAP LIEU
    // =========================================

    private static EditText addField(
            Activity activity,
            LinearLayout parent,
            String labelText,
            String hint,
            int inputType,
            boolean passwordField
    ) {

        TextView label = makeText(
                activity,
                labelText,
                12,
                DARK,
                true
        );

        LinearLayout.LayoutParams labelParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        labelParams.topMargin =
                dp(activity, 10);

        labelParams.bottomMargin =
                dp(activity, 7);

        parent.addView(
                label,
                labelParams
        );

        LinearLayout inputBox =
                new LinearLayout(activity);

        inputBox.setOrientation(
                LinearLayout.HORIZONTAL
        );

        inputBox.setGravity(
                Gravity.CENTER_VERTICAL
        );

        inputBox.setBackground(
                rounded(
                        activity,
                        INPUT_BG,
                        11,
                        BORDER
                )
        );

        parent.addView(
                inputBox,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 52)
                )
        );

        EditText input =
                new EditText(activity);

        input.setHint(hint);
        input.setTextSize(14);

        input.setTextColor(DARK);
        input.setHintTextColor(MUTED);

        input.setInputType(inputType);

        input.setSingleLine(true);
        input.setSaveEnabled(false);

        input.setBackgroundColor(
                Color.TRANSPARENT
        );

        input.setPadding(
                dp(activity, 14),
                0,
                dp(activity, 8),
                0
        );

        inputBox.addView(
                input,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1f
                )
        );

        input.setOnFocusChangeListener(
                (view, focused) -> {

                    inputBox.setBackground(
                            rounded(
                                    activity,
                                    INPUT_BG,
                                    11,
                                    focused ? TEAL : BORDER
                            )
                    );
                }
        );

        if (passwordField) {

            final boolean[] visible = {
                    false
            };

            TextView toggle = makeText(
                    activity,
                    "Hiện",
                    12,
                    TEAL,
                    true
            );

            toggle.setGravity(
                    Gravity.CENTER
            );

            toggle.setPadding(
                    dp(activity, 5),
                    0,
                    dp(activity, 12),
                    0
            );

            inputBox.addView(
                    toggle,
                    new LinearLayout.LayoutParams(
                            dp(activity, 54),
                            ViewGroup.LayoutParams.MATCH_PARENT
                    )
            );

            toggle.setOnClickListener(v -> {

                visible[0] = !visible[0];

                if (visible[0]) {

                    input.setTransformationMethod(
                            null
                    );

                    toggle.setText("Ẩn");

                } else {

                    input.setTransformationMethod(
                            PasswordTransformationMethod
                                    .getInstance()
                    );

                    toggle.setText("Hiện");
                }

                input.setSelection(
                        input.getText().length()
                );
            });
        }

        return input;
    }

    // =========================================
    // 11. CAC HAM HO TRO
    // =========================================

    private static TextView makeText(
            Activity activity,
            String content,
            int size,
            int color,
            boolean bold
    ) {

        TextView view =
                new TextView(activity);

        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {

            view.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private static GradientDrawable rounded(
            Activity activity,
            int color,
            int radius,
            int strokeColor
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);

        drawable.setCornerRadius(
                dp(activity, radius)
        );

        if (strokeColor != Color.TRANSPARENT) {

            drawable.setStroke(
                    dp(activity, 1),
                    strokeColor
            );
        }

        return drawable;
    }

    private static void addDivider(
            Activity activity,
            LinearLayout parent
    ) {

        View divider =
                new View(activity);

        divider.setBackgroundColor(
                BORDER
        );

        parent.addView(
                divider,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 1)
                )
        );
    }

    private static void setLoading(
            Dialog dialog,
            TextView create,
            TextView cancel,
            TextView close,
            boolean loading
    ) {

        create.setEnabled(!loading);
        cancel.setEnabled(!loading);
        close.setEnabled(!loading);

        create.setAlpha(
                loading ? 0.65f : 1f
        );

        create.setText(
                loading
                        ? "Đang tạo bác sĩ..."
                        : "✚  Tạo bác sĩ"
        );

        dialog.setCancelable(
                !loading
        );

        dialog.setCanceledOnTouchOutside(
                !loading
        );
    }

    private static String parseError(
            Response<JsonObject> response
    ) {

        String fallback =
                "Không thể thêm bác sĩ (HTTP " +
                        response.code() + ")";

        try {

            if (response.errorBody() != null) {

                JSONObject json =
                        new JSONObject(
                                response.errorBody()
                                        .string()
                        );

                return json.optString(
                        "message",
                        fallback
                );
            }

        } catch (Exception ignored) {
        }

        return fallback;
    }

    private static String value(
            EditText input
    ) {

        return input.getText()
                .toString()
                .trim();
    }

    private static int dp(
            Activity activity,
            int value
    ) {

        return Math.round(
                value *
                        activity.getResources()
                                .getDisplayMetrics()
                                .density
        );
    }

    private static void showToast(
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
