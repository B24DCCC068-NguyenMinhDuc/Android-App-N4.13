
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

public class AdminRevenueUi {

    public static void bind(
            Activity activity,
            View root,
            Runnable onBack) {

        // 1. NUT QUAY LAI
        View backButton =
                root.findViewById(R.id.revenueBack);

        backButton.setOnClickListener(v -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        // 2. CHUONG THONG BAO
        View notification =
                root.findViewById(R.id.revenueNotification);

        notification.setOnClickListener(v ->
                Toast.makeText(
                        activity,
                        "Chưa có thông báo mới",
                        Toast.LENGTH_SHORT
                ).show()
        );

        // 3. AVATAR ADMIN
        View avatar =
                root.findViewById(R.id.revenueAvatar);

        avatar.setOnClickListener(v ->
                Toast.makeText(
                        activity,
                        "Tài khoản quản trị viên",
                        Toast.LENGTH_SHORT
                ).show()
        );

        // 4. BO LOC THANG
        View monthButton =
                root.findViewById(R.id.revenueMonthFilter);

        TextView monthLabel =
                root.findViewById(R.id.revenueMonthText);

        monthButton.setOnClickListener(v -> {

            String[] months = {
                    "Tháng 6, 2024"
            };

            new AlertDialog.Builder(activity)
                    .setTitle("Chọn tháng thống kê")
                    .setItems(
                            months,
                            (dialog, which) -> {

                                monthLabel.setText(
                                        months[which] + "  ▾"
                                );

                                Toast.makeText(
                                        activity,
                                        "Dữ liệu giao diện mẫu",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                    )
                    .show();
        });

        // 5. HOA DON NGUYEN MINH ANH
        root.findViewById(R.id.revenueInvoice1)
                .setOnClickListener(v -> showInvoice(
                        activity,
                        "HĐ-0248",
                        "Nguyễn Minh Anh",
                        "Khám tổng quát",
                        "$150",
                        "Đã thanh toán"
                ));

        // 6. HOA DON TRAN QUOC HUY
        root.findViewById(R.id.revenueInvoice2)
                .setOnClickListener(v -> showInvoice(
                        activity,
                        "HĐ-0247",
                        "Trần Quốc Huy",
                        "Xét nghiệm máu",
                        "$85",
                        "Chưa thu"
                ));

        // 7. HOA DON LE THU HA
        root.findViewById(R.id.revenueInvoice3)
                .setOnClickListener(v -> showInvoice(
                        activity,
                        "HĐ-0246",
                        "Lê Thu Hà",
                        "Siêu âm bụng",
                        "$120",
                        "Đã thanh toán"
                ));
    }

    // HIEN THI CHI TIET HOA DON
    private static void showInvoice(
            Activity activity,
            String code,
            String patient,
            String service,
            String amount,
            String status) {

        String message =
                "Bệnh nhân: " + patient
                        + "\n\nDịch vụ: " + service
                        + "\n\nSố tiền: " + amount
                        + "\n\nTrạng thái: " + status;

        new AlertDialog.Builder(activity)
                .setTitle("Chi tiết hóa đơn " + code)
                .setMessage(message)
                .setPositiveButton("Đóng", null)
                .show();
    }
}
