
package com.carely.hospital;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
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

        // Bam vao nen xam de dong
        root.setOnClickListener(v -> dialog.dismiss());

        // Bam vao the trang khong dong
        View card = root.findViewById(
                R.id.appointmentCard
        );

        card.setOnClickListener(v -> {
            // Giu hop thoai mo
        });

        // NUT X
        root.findViewById(R.id.appointmentDialogClose)
                .setOnClickListener(
                        v -> dialog.dismiss()
                );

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

        int[] buttonIds = {
                R.id.appointmentStatusPending,
                R.id.appointmentStatusConfirmed,
                R.id.appointmentStatusCompleted,
                R.id.appointmentStatusCancelled
        };

        final String[] selectedStatus = {
                "Chờ xác nhận"
        };

        TextView statusLabel = root.findViewById(
                R.id.appointmentDialogStatus
        );

        // CHON TRANG THAI
        for (int i = 0; i < buttonIds.length; i++) {

            final int index = i;

            root.findViewById(buttonIds[i])
                    .setOnClickListener(v -> {

                        selectedStatus[0] =
                                statuses[index];

                        statusLabel.setText(
                                selectedStatus[0]
                        );

                        statusLabel.setTextColor(
                                colors[index]
                        );
                    });
        }

        // HOAN TAT
        root.findViewById(R.id.appointmentDialogSave)
                .setOnClickListener(v -> {

                    Toast.makeText(
                            activity,
                            "Trạng thái demo: "
                                    + selectedStatus[0],
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                });

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            // Nen xam da duoc ve trong XML
            window.setDimAmount(0f);

            window.setGravity(Gravity.CENTER);

            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
            );
        }
    }
}
