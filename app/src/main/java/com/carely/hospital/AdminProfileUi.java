
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;

public class AdminProfileUi {

    public static void bind(
            Activity activity,
            View root,
            Runnable onLogout) {

        // BAO MAT TAI KHOAN
        root.findViewById(R.id.profileSecurity)
                .setOnClickListener(v ->
                        showInfo(
                                activity,
                                "Bảo mật tài khoản",
                                "Mật khẩu và xác thực tài khoản.\n"
                                        + "Chức năng đang ở chế độ demo."
                        )
                );

        // THONG BAO
        root.findViewById(R.id.profileNotifications)
                .setOnClickListener(v ->
                        showInfo(
                                activity,
                                "Thông báo",
                                "Quản lý thông báo hệ thống.\n"
                                        + "Chức năng đang ở chế độ demo."
                        )
                );

        // NGON NGU
        root.findViewById(R.id.profileLanguage)
                .setOnClickListener(v ->
                        new AlertDialog.Builder(activity)
                                .setTitle("Ngôn ngữ")
                                .setSingleChoiceItems(
                                        new String[]{"Tiếng Việt"},
                                        0,
                                        (dialog, which) ->
                                                dialog.dismiss()
                                )
                                .setNegativeButton("Đóng", null)
                                .show()
                );

        // THIET LAP BENH VIEN
        root.findViewById(R.id.profileHospitalSettings)
                .setOnClickListener(v ->
                        showInfo(
                                activity,
                                "Thiết lập bệnh viện",
                                "Thông tin và phân quyền.\n"
                                        + "Chức năng đang ở chế độ demo."
                        )
                );

        // TRO GIUP
        root.findViewById(R.id.profileHelp)
                .setOnClickListener(v ->
                        showInfo(
                                activity,
                                "Trợ giúp & hỗ trợ",
                                "Trung tâm hỗ trợ Carely Hospital.\n"
                                        + "Phiên bản 1.0.0"
                        )
                );

        // DANG XUAT
        root.findViewById(R.id.profileLogout)
                .setOnClickListener(v ->
                        new AlertDialog.Builder(activity)
                                .setTitle("Đăng xuất")
                                .setMessage(
                                        "Bạn có chắc chắn muốn đăng xuất?"
                                )
                                .setNegativeButton("Hủy", null)
                                .setPositiveButton(
                                        "Đăng xuất",
                                        (dialog, which) -> {
                                            if (onLogout != null) {
                                                onLogout.run();
                                            }
                                        }
                                )
                                .show()
                );
    }

    private static void showInfo(
            Activity activity,
            String title,
            String message) {

        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Đóng", null)
                .show();
    }
}
