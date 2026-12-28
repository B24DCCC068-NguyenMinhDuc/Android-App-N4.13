
package com.carely.hospital;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public final class AdminRequiredFields {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF718681;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int LIGHT = 0xFFF8FBFA;

    private AdminRequiredFields() {
    }

    // =====================================
    // 1. CLASS LUU GIOI TINH DUOC CHON
    // =====================================

    public static final class GenderField {

        private final TextView view;

        private String value = "";

        private GenderField(TextView view) {
            this.view = view;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String raw) {

            value = normalizeGender(raw);

            String label;

            switch (value) {

                case "male":
                    label = "Nam";
                    break;

                case "female":
                    label = "Nữ";
                    break;

                case "other":
                    label = "Khác";
                    break;

                default:
                    label = "Chọn giới tính";
                    break;
            }

            view.setText(label + "  ▾");

            view.setTextColor(
                    value.isEmpty() ? MUTED : DARK
            );
        }
    }

    // =====================================
    // 2. TAO O CHON GIOI TINH
    // =====================================

    public static GenderField addGender(
            Activity activity,
            LinearLayout parent,
            String initialValue
    ) {

        // Tieu de
        TextView label = new TextView(activity);

        label.setText("Giới tính *");
        label.setTextSize(12);
        label.setTextColor(DARK);
        label.setTypeface(
                null,
                Typeface.BOLD
        );

        LinearLayout.LayoutParams labelParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        labelParams.topMargin = dp(activity, 13);
        labelParams.bottomMargin = dp(activity, 7);

        parent.addView(label, labelParams);

        // O chon
        TextView picker = new TextView(activity);

        picker.setTextSize(14);
        picker.setGravity(Gravity.CENTER_VERTICAL);

        picker.setPadding(
                dp(activity, 14),
                0,
                dp(activity, 14),
                0
        );

        picker.setBackground(
                rounded(
                        activity,
                        LIGHT,
                        BORDER,
                        11
                )
        );

        picker.setClickable(true);
        picker.setFocusable(true);

        parent.addView(
                picker,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, 52)
                )
        );

        // Gia tri ban dau
        GenderField field = new GenderField(picker);

        field.setValue(initialValue);

        // Danh sach gioi tinh
        String[] labels = {
                "Nam",
                "Nữ",
                "Khác"
        };

        String[] values = {
                "male",
                "female",
                "other"
        };

        picker.setOnClickListener(v -> {

            int selectedIndex = -1;

            for (int i = 0; i < values.length; i++) {

                if (values[i].equals(
                        field.getValue()
                )) {

                    selectedIndex = i;
                    break;
                }
            }

            // Su dung popup bo goc cua Carely
            AdminPatientChoiceDialog.show(
                    activity,
                    picker,
                    "Chọn giới tính",
                    labels,
                    selectedIndex,
                    index -> {

                        field.setValue(
                                values[index]
                        );
                    }
            );
        });

        return field;
    }

    // =====================================
    // 3. KIEM TRA SO DIEN THOAI
    // =====================================

    public static boolean validPhone(
            String phone
    ) {

        if (phone == null) {
            return false;
        }

        return phone.trim().matches(
                "0[0-9]{9}"
        );
    }

    // =====================================
    // 4. KIEM TRA GIOI TINH
    // =====================================

    public static boolean validGender(
            String gender
    ) {

        String value = normalizeGender(gender);

        return value.equals("male")
                || value.equals("female")
                || value.equals("other");
    }

    // =====================================
    // 5. KIEM TRA DIA CHI
    // =====================================

    public static boolean validAddress(
            String address
    ) {

        if (address == null) {
            return false;
        }

        String value = address.trim();

        return value.length() >= 5
                && value.length() <= 300;
    }

    // =====================================
    // 6. CHUAN HOA GIOI TINH
    // =====================================

    public static String normalizeGender(
            String value
    ) {

        if (value == null) {
            return "";
        }

        String gender = value.trim()
                .toLowerCase(Locale.ROOT);

        switch (gender) {

            case "male":
            case "nam":
                return "male";

            case "female":
            case "nữ":
            case "nu":
                return "female";

            case "other":
            case "khác":
            case "khac":
                return "other";

            default:
                return "";
        }
    }

    // =====================================
    // 7. BACKGROUND BO GOC
    // =====================================

    private static GradientDrawable rounded(
            Activity activity,
            int background,
            int border,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(background);

        drawable.setCornerRadius(
                dp(activity, radius)
        );

        drawable.setStroke(
                dp(activity, 1),
                border
        );

        return drawable;
    }

    // =====================================
    // 8. DOI DP
    // =====================================

    private static int dp(
            Activity activity,
            int value
    ) {

        return Math.round(
                value
                        * activity.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
