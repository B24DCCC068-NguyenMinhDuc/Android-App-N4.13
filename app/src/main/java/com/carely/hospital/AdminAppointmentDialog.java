
package com.carely.hospital;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

public class AdminAppointmentDialog {

    public static void show(Activity activity) {

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        View root = LayoutInflater.from(activity)
                .inflate(
                        R.layout.dialog_admin_appointment,
                        null
                );

        dialog.setContentView(root);
        dialog.setCancelable(true);

        // Dong khi bam vao nen xam
        root.setOnClickListener(v -> dialog.dismiss());

        // Khong dong khi bam vao the trang
        View card = root.findViewById(
                R.id.appointmentCard
        );

        if (card != null) {
            card.setOnClickListener(v -> {});
        }

        // Nut X
        View closeButton = root.findViewById(
                R.id.dialogApptClose
        );

        if (closeButton != null) {
            closeButton.setOnClickListener(
                    v -> dialog.dismiss()
            );
        }

        // Danh sach trang thai
        String[] statuses = {
                "Chờ xác nhận",
                "Đã xác nhận",
                "Đã khám",
                "Đã hủy"
        };

        int[] colors = {
                Color.parseColor("#D97706"),
                Color.parseColor("#0D9488"),
                Color.parseColor("#2563EB"),
                Color.parseColor("#F43F63")
        };

        // ID da dong bo voi XML
        int[] buttonIds = {
                R.id.dialogStatusPending,
                R.id.dialogStatusConfirmed,
                R.id.dialogStatusDone,
                R.id.dialogStatusCancelled
        };

        final String[] selectedStatus = {
                "Chờ xác nhận"
        };

        TextView statusLabel = root.findViewById(
                R.id.dialogApptStatus
        );

        // Xu ly chon trang thai
        for (int i = 0; i < buttonIds.length; i++) {

            final int index = i;

            TextView button = root.findViewById(
                    buttonIds[i]
            );

            if (button == null) {
                continue;
            }

            button.setOnClickListener(v -> {

                selectedStatus[0] = statuses[index];

                if (statusLabel != null) {
                    statusLabel.setText(
                            selectedStatus[0]
                    );

                    statusLabel.setTextColor(
                            colors[index]
                    );
                }

                // To dam nut dang chon
                for (int j = 0; j < buttonIds.length; j++) {

                    TextView item = root.findViewById(
                            buttonIds[j]
                    );

                    if (item != null) {
                        item.setTypeface(
                                null,
                                j == index
                                        ? Typeface.BOLD
                                        : Typeface.NORMAL
                        );

                        item.setAlpha(
                                j == index ? 1.0f : 0.75f
                        );
                    }
                }
            });
        }

        // Nut Hoan tat
        View saveButton = root.findViewById(
                R.id.dialogApptSave
        );

        if (saveButton != null) {
            saveButton.setOnClickListener(v -> {

                Toast.makeText(
                        activity,
                        "Trạng thái demo: "
                                + selectedStatus[0],
                        Toast.LENGTH_SHORT
                ).show();

                dialog.dismiss();
            });
        }

        // Hien thi dialog
        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.setDimAmount(0f);
            window.setGravity(Gravity.CENTER);

            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
            );
        }
    }
}
