
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.carely.hospital.data.api.SupabaseClient;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminDepartmentPicker {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF81918E;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int MINT = 0xFFE3F7F0;
    private static final int WHITE = Color.WHITE;

    private AdminDepartmentPicker() {
    }

    public interface OnDepartmentSelected {
        void onSelected(String departmentName);
    }

    // =====================================
    // 1. GAN BO CHON KHOA VAO O NHAP
    // =====================================

    public static void attach(
            Activity activity,
            TextView departmentField
    ) {

        if (activity == null || departmentField == null) {
            return;
        }

        departmentField.setFocusable(false);
        departmentField.setClickable(true);

        departmentField.setOnClickListener(v -> {

            String current =
                    departmentField.getText() == null
                            ? ""
                            : departmentField.getText().toString();

            show(
                    activity,
                    current,
                    departmentField::setText
            );
        });
    }

    // =====================================
    // 2. MO POPUP CHON KHOA
    // =====================================

    public static void show(
            Activity activity,
            String selectedDepartment,
            OnDepartmentSelected callback
    ) {

        if (activity == null
                || activity.isFinishing()
                || activity.isDestroyed()) {
            return;
        }

        String current = selectedDepartment == null
                ? ""
                : selectedDepartment.trim();

        LinearLayout panel =
                new LinearLayout(activity);

        panel.setOrientation(LinearLayout.VERTICAL);

        panel.setPadding(
                dp(activity, 18),
                dp(activity, 20),
                dp(activity, 18),
                dp(activity, 18)
        );

        panel.setBackground(
                rounded(activity, WHITE, BORDER, 20)
        );

        panel.setClipToOutline(true);

        // =====================================
        // 3. HEADER
        // =====================================

        LinearLayout header =
                new LinearLayout(activity);

        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView heading = text(
                activity,
                "Chọn khoa / Phòng ban",
                19,
                DARK,
                true
        );

        header.addView(
                heading,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView close = text(
                activity,
                "×",
                26,
                MUTED,
                false
        );

        close.setGravity(Gravity.CENTER);

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(activity, 34),
                        dp(activity, 34)
                )
        );

        panel.addView(header);

        TextView subtitle = text(
                activity,
                "Chọn khoa đã được quản lý trong hệ thống",
                12,
                MUTED,
                false
        );

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subParams.topMargin = dp(activity, 5);

        panel.addView(subtitle, subParams);

        // =====================================
        // 4. O TIM KIEM
        // =====================================

        EditText search = new EditText(activity);

        search.setSingleLine(true);
        search.setHint("Tìm tên khoa...");
        search.setTextSize(14);
        search.setTextColor(DARK);
        search.setHintTextColor(MUTED);

        search.setPadding(
                dp(activity, 14),
                0,
                dp(activity, 14),
                0
        );

        search.setBackground(
                rounded(
                        activity,
                        0xFFF8FBFA,
                        BORDER,
                        12
                )
        );

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 48)
                );

        searchParams.topMargin = dp(activity, 17);

        panel.addView(search, searchParams);

        // =====================================
        // 5. DANH SACH KHOA
        // =====================================

        ScrollView scroll = new ScrollView(activity);

        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout list =
                new LinearLayout(activity);

        list.setOrientation(LinearLayout.VERTICAL);

        list.setPadding(
                0,
                dp(activity, 10),
                0,
                dp(activity, 5)
        );

        scroll.addView(list);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 290)
                );

        scrollParams.topMargin = dp(activity, 5);

        panel.addView(scroll, scrollParams);

        // DA BO DONG HUONG DAN O CUOI:
        // "Danh sach khoa duoc tai tu Supabase"

        // =====================================
        // 6. HIEN THI POPUP
        // =====================================

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(panel)
                        .create();

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            int width = activity.getResources()
                    .getDisplayMetrics()
                    .widthPixels;

            window.setLayout(
                    Math.min(
                            width - dp(activity, 32),
                            dp(activity, 420)
                    ),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        showMessage(
                activity,
                list,
                "Đang tải danh sách khoa..."
        );

        // =====================================
        // 7. TAI DU LIEU TU SUPABASE
        // =====================================

        SupabaseClient.getInstance()
                .getApi()
                .getAdminDepartments(
                        "id,name",
                        "name.asc"
                )
                .enqueue(
                        new Callback<List<JsonObject>>() {

                            @Override
                            public void onResponse(
                                    Call<List<JsonObject>> call,
                                    Response<List<JsonObject>> response
                            ) {

                                if (!dialog.isShowing()
                                        || activity.isFinishing()
                                        || activity.isDestroyed()) {
                                    return;
                                }

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    showMessage(
                                            activity,
                                            list,
                                            "Không tải được khoa (HTTP "
                                                    + response.code()
                                                    + "). Kiểm tra quyền Admin."
                                    );

                                    return;
                                }

                                List<String> names =
                                        new ArrayList<>();

                                for (JsonObject item : response.body()) {

                                    if (item == null) {
                                        continue;
                                    }

                                    String name =
                                            jsonString(item, "name");

                                    if (!name.isEmpty()) {
                                        names.add(name);
                                    }
                                }

                                Runnable refresh = () ->
                                        renderOptions(
                                                activity,
                                                list,
                                                names,
                                                search.getText().toString(),
                                                current,
                                                dialog,
                                                callback
                                        );

                                search.addTextChangedListener(
                                        new TextWatcher() {

                                            @Override
                                            public void beforeTextChanged(
                                                    CharSequence s,
                                                    int start,
                                                    int count,
                                                    int after
                                            ) {
                                            }

                                            @Override
                                            public void onTextChanged(
                                                    CharSequence s,
                                                    int start,
                                                    int before,
                                                    int count
                                            ) {
                                                refresh.run();
                                            }

                                            @Override
                                            public void afterTextChanged(
                                                    Editable s
                                            ) {
                                            }
                                        });

                                refresh.run();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<JsonObject>> call,
                                    Throwable error
                            ) {

                                if (!dialog.isShowing()) {
                                    return;
                                }

                                showMessage(
                                        activity,
                                        list,
                                        "Không kết nối được Supabase"
                                );
                            }
                        });
    }

    // =====================================
    // 8. HIEN THI CAC KHOA
    // =====================================

    private static void renderOptions(
            Activity activity,
            LinearLayout list,
            List<String> names,
            String keyword,
            String selectedDepartment,
            AlertDialog dialog,
            OnDepartmentSelected callback
    ) {

        list.removeAllViews();

        String query = keyword == null
                ? ""
                : keyword.trim().toLowerCase(Locale.ROOT);

        int visible = 0;

        for (String name : names) {

            if (!name.toLowerCase(Locale.ROOT)
                    .contains(query)) {
                continue;
            }

            boolean selected =
                    name.equalsIgnoreCase(
                            selectedDepartment
                    );

            LinearLayout option =
                    new LinearLayout(activity);

            option.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            option.setGravity(Gravity.CENTER_VERTICAL);

            option.setPadding(
                    dp(activity, 14),
                    0,
                    dp(activity, 12),
                    0
            );

            option.setBackground(
                    rounded(
                            activity,
                            selected ? MINT : WHITE,
                            selected
                                    ? 0xFFB8E8D8
                                    : BORDER,
                            11
                    )
            );

            LinearLayout.LayoutParams optionParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(activity, 49)
                    );

            optionParams.topMargin = dp(activity, 8);

            list.addView(option, optionParams);

            TextView nameView = text(
                    activity,
                    name,
                    14,
                    selected ? TEAL : DARK,
                    selected
            );

            option.addView(
                    nameView,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f
                    )
            );

            if (selected) {

                TextView check = text(
                        activity,
                        "✓",
                        18,
                        TEAL,
                        true
                );

                option.addView(check);
            }

            option.setClickable(true);

            option.setOnClickListener(v -> {

                dialog.dismiss();

                if (callback != null) {
                    callback.onSelected(name);
                }
            });

            visible++;
        }

        if (visible == 0) {

            showMessage(
                    activity,
                    list,
                    names.isEmpty()
                            ? "Chưa có khoa nào được trả về. "
                              + "Kiểm tra dữ liệu và quyền Admin."
                            : "Không tìm thấy khoa phù hợp"
            );
        }
    }

    // =====================================
    // 9. HAM HO TRO
    // =====================================

    private static String jsonString(
            JsonObject object,
            String key
    ) {

        if (object == null) {
            return "";
        }

        JsonElement value = object.get(key);

        if (value == null
                || value.isJsonNull()
                || !value.isJsonPrimitive()) {
            return "";
        }

        return value.getAsString().trim();
    }

    private static void showMessage(
            Activity activity,
            LinearLayout list,
            String message
    ) {

        list.removeAllViews();

        TextView view = text(
                activity,
                message,
                13,
                MUTED,
                false
        );

        view.setGravity(Gravity.CENTER);

        view.setPadding(
                dp(activity, 12),
                dp(activity, 20),
                dp(activity, 12),
                dp(activity, 20)
        );

        list.addView(view);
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
            int fill,
            int stroke,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(fill);

        drawable.setCornerRadius(
                dp(activity, radius)
        );

        drawable.setStroke(
                dp(activity, 1),
                stroke
        );

        return drawable;
    }

    private static int dp(
            Activity activity,
            float value
    ) {

        return Math.round(
                value
                        * activity.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
