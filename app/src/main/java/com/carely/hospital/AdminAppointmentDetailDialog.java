
package com.carely.hospital;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class AdminAppointmentDetailDialog {

    private static final int TEAL = Color.rgb(19, 137, 120);
    private static final int DARK = Color.rgb(25, 57, 65);
    private static final int MUTED = Color.rgb(112, 128, 138);
    private static final int LINE = Color.rgb(231, 238, 240);

    private static final String[] LABELS = {
            "Mã lịch hẹn",
            "Bệnh nhân",
            "Bác sĩ",
            "Chuyên khoa",
            "Khoa / Phòng ban",
            "Ngày giờ khám",
            "Trạng thái",
            "Số thứ tự",
            "Lý do khám"
    };

    // Dung duoc voi chuoi chi tiet hien tai
    public static void show(Context context, String message) {
        if (message == null) message = "";

        show(context,
                extract(message, "Mã lịch hẹn"),
                extract(message, "Bệnh nhân"),
                extract(message, "Bác sĩ"),
                extract(message, "Chuyên khoa"),
                extract(message, "Khoa / Phòng ban"),
                extract(message, "Ngày giờ khám"),
                extract(message, "Trạng thái"),
                extract(message, "Số thứ tự"),
                extract(message, "Lý do khám")
        );
    }

    // Co the truyen truc tiep du lieu tu Supabase
    public static void show(
            Context context,
            String id,
            String patient,
            String doctor,
            String specialty,
            String department,
            String dateTime,
            String status,
            String queue,
            String reason) {

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(round(
                context, Color.WHITE, 24));
        root.setClipToOutline(true);

        // HEADER
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(context, 20),
                dp(context, 20),
                dp(context, 20),
                dp(context, 20));

        GradientDrawable headerBg =
                new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{
                                Color.rgb(221, 247, 239),
                                Color.rgb(241, 251, 247)
                        });

        header.setBackground(headerBg);

        TextView brand = text(context,
                "CARELY HOSPITAL", 11,
                TEAL, true);
        header.addView(brand);

        TextView title = text(context,
                "Chi tiết lịch hẹn", 22,
                DARK, true);
        title.setPadding(0, dp(context, 7), 0, 0);
        header.addView(title);

        TextView date = text(context,
                safe(dateTime), 18,
                DARK, true);
        date.setPadding(0, dp(context, 14), 0,
                dp(context, 10));
        header.addView(date);

        TextView statusView = text(context,
                "●  " + safe(status), 13,
                statusColor(status), true);

        statusView.setPadding(
                dp(context, 12),
                dp(context, 7),
                dp(context, 12),
                dp(context, 7));

        statusView.setBackground(round(
                context,
                statusBackground(status),
                18));

        LinearLayout.LayoutParams chipParams =
                new LinearLayout.LayoutParams(
                        -2, -2);
        header.addView(statusView, chipParams);

        root.addView(header);

        // SCROLLABLE DETAILS
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(
                dp(context, 20),
                dp(context, 8),
                dp(context, 20),
                dp(context, 16));

        section(context, content,
                "THÔNG TIN BỆNH NHÂN");

        field(context, content,
                "Họ tên bệnh nhân", patient);

        field(context, content,
                "Số thứ tự khám", queue);

        divider(context, content);

        section(context, content,
                "THÔNG TIN KHÁM");

        field(context, content,
                "Bác sĩ phụ trách", doctor);

        field(context, content,
                "Chuyên khoa", specialty);

        field(context, content,
                "Khoa / Phòng ban", department);

        divider(context, content);

        section(context, content,
                "CHI TIẾT BỔ SUNG");

        field(context, content,
                "Lý do khám", reason);

        field(context, content,
                "Mã lịch hẹn", id);

        scroll.addView(content);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        // FOOTER BUTTON
        LinearLayout footer = new LinearLayout(context);
        footer.setPadding(
                dp(context, 20),
                dp(context, 12),
                dp(context, 20),
                dp(context, 18));

        TextView close = text(context,
                "Đóng", 16,
                Color.WHITE, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(round(
                context, TEAL, 14));

        footer.addView(close,
                new LinearLayout.LayoutParams(
                        -1, dp(context, 48)));

        root.addView(footer);

        AlertDialog dialog =
                new AlertDialog.Builder(context)
                        .setView(root)
                        .create();

        close.setOnClickListener(
                v -> dialog.dismiss());

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {
            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT));

            android.util.DisplayMetrics metrics =
                    context.getResources()
                            .getDisplayMetrics();

            int width = Math.min(
                    metrics.widthPixels - dp(context, 32),
                    dp(context, 440));

            int height = Math.min(
                    (int)(metrics.heightPixels * 0.80),
                    dp(context, 650));

            window.setLayout(width, height);
            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND);

            WindowManager.LayoutParams params =
                    window.getAttributes();
            params.dimAmount = 0.45f;
            window.setAttributes(params);
        }
    }

    private static void section(
            Context c,
            LinearLayout parent,
            String title) {

        TextView tv = text(c, title, 11,
                TEAL, true);

        tv.setPadding(0, dp(c, 18),
                0, dp(c, 8));

        parent.addView(tv);
    }

    private static void field(
            Context c,
            LinearLayout parent,
            String label,
            String value) {

        LinearLayout item = new LinearLayout(c);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(0, dp(c, 7),
                0, dp(c, 7));

        TextView labelView =
                text(c, label, 12,
                        MUTED, false);

        TextView valueView =
                text(c, safe(value), 15,
                        DARK, true);

        valueView.setPadding(0, dp(c, 4),
                0, 0);

        item.addView(labelView);
        item.addView(valueView);
        parent.addView(item);
    }

    private static void divider(
            Context c,
            LinearLayout parent) {

        View line = new View(c);
        line.setBackgroundColor(LINE);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(
                        -1, dp(c, 1));

        p.topMargin = dp(c, 12);
        parent.addView(line, p);
    }

    private static TextView text(
            Context c,
            String value,
            int size,
            int color,
            boolean bold) {

        TextView tv = new TextView(c);
        tv.setText(value);
        tv.setTextColor(color);
        tv.setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                size);

        if (bold) {
            tv.setTypeface(null,
                    android.graphics.Typeface.BOLD);
        }

        return tv;
    }

    private static GradientDrawable round(
            Context c,
            int color,
            int radius) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(
                dp(c, radius));

        return drawable;
    }

    private static int statusColor(String status) {
        String s = safe(status).toLowerCase(
                java.util.Locale.ROOT);

        if (s.contains("chờ") || s.contains("pending"))
            return Color.rgb(151, 98, 0);

        if (s.contains("hủy") || s.contains("cancel"))
            return Color.rgb(190, 45, 45);

        if (s.contains("đã khám") || s.contains("complete"))
            return Color.rgb(48, 87, 167);

        return TEAL;
    }

    private static int statusBackground(String status) {
        String s = safe(status).toLowerCase(
                java.util.Locale.ROOT);

        if (s.contains("chờ") || s.contains("pending"))
            return Color.rgb(255, 244, 211);

        if (s.contains("hủy") || s.contains("cancel"))
            return Color.rgb(255, 235, 235);

        if (s.contains("đã khám") || s.contains("complete"))
            return Color.rgb(232, 239, 255);

        return Color.rgb(218, 246, 235);
    }

    private static String safe(String value) {
        return value == null || value.trim().isEmpty()
                ? "Chưa cập nhật"
                : value.trim();
    }

    // Doc cac truong tu message cua dialog cu
    private static String extract(
            String message,
            String label) {

        String prefix = label + ":";
        int start = message.indexOf(prefix);

        if (start < 0) return "Chưa cập nhật";

        start += prefix.length();
        int end = message.length();

        for (String other : LABELS) {
            int next = message.indexOf(
                    other + ":", start);

            if (next >= 0 && next < end) {
                end = next;
            }
        }

        return safe(
                message.substring(start, end));
    }

    private static int dp(Context c, int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                c.getResources()
                        .getDisplayMetrics());
    }
}
