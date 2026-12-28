
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ScrollView;
import android.widget.TextView;

public final class AdminAppointmentDialog {

    private AdminAppointmentDialog() {
    }

    // Ham tuong thich voi loi goi cu
    public static void show(Activity activity) {

        if (activity == null ||
                activity.isFinishing() ||
                activity.isDestroyed()) {
            return;
        }

        // Su dung XML moi theo Figma
        View content = activity.getLayoutInflater()
                .inflate(
                        R.layout.dialog_admin_appointment,
                        null,
                        false
                );

        // Phien ban cu khong nhan du lieu lich hen
        // Tranh hien thi thong tin benh nhan mau
        TextView patient = content.findViewById(
                R.id.dialogPatientName
        );

        if (patient != null) {
            patient.setText(
                    "Chọn lịch hẹn trong danh sách để xem"
            );
        }

        int[] emptyFields = {
                R.id.dialogAppointmentCode,
                R.id.dialogPatientDobGender,
                R.id.dialogPatientPhone,
                R.id.dialogPatientId,
                R.id.dialogDoctorName,
                R.id.dialogDoctorInfo,
                R.id.dialogAppointmentTime,
                R.id.dialogLocation,
                R.id.dialogReason
        };

        for (int id : emptyFields) {
            TextView field = content.findViewById(id);
            if (field != null) {
                field.setText("Chưa có dữ liệu");
            }
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        scroll.addView(
                content,
                new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(scroll)
                        .create();

        View closeButton = content.findViewById(
                R.id.dialogClose
        );

        View finishButton = content.findViewById(
                R.id.dialogDone
        );

        if (closeButton != null) {
            closeButton.setOnClickListener(
                    v -> dialog.dismiss()
            );
        }

        if (finishButton != null) {
            finishButton.setOnClickListener(
                    v -> dialog.dismiss()
            );
        }

        // Khong cap nhat Supabase tu dialog cu
        int[] statusButtons = {
                R.id.dialogBtnPending,
                R.id.dialogBtnConfirmed,
                R.id.dialogBtnDone,
                R.id.dialogBtnCancelled
        };

        for (int id : statusButtons) {
            View button = content.findViewById(id);
            if (button != null) {
                button.setEnabled(false);
            }
        }

        // Hien thi dialog
        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            window.addFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.5f;
            window.setAttributes(params);

            int screenWidth =
                    activity.getResources()
                            .getDisplayMetrics()
                            .widthPixels;

            int screenHeight =
                    activity.getResources()
                            .getDisplayMetrics()
                            .heightPixels;

            window.setLayout(
                    (int) (screenWidth * 0.9f),
                    (int) (screenHeight * 0.85f)
            );
        }
    }
}