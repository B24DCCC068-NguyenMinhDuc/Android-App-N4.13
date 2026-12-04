
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

public class AdminAppointmentsUi {

    // Cac trang thai lich hen
    private static final String[] STATUSES = {
            "Chờ xác nhận",
            "Đã xác nhận",
            "Đã khám",
            "Đã hủy"
    };

    public static void bind(Activity activity, View root) {

        // Du lieu mau theo Figma
        final String[] currentStatuses = {
                "Chờ xác nhận",
                "Đã xác nhận"
        };

        View[] cards = {
                root.findViewById(R.id.appointmentCardMinhAnh),
                root.findViewById(R.id.appointmentCardQuocHuy)
        };

        TextView[] badges = {
                root.findViewById(R.id.appointmentStatusMinhAnh),
                root.findViewById(R.id.appointmentStatusQuocHuy)
        };

        // Cac nut loc trang thai
        int[] chipIds = {
                R.id.apptChipAll,
                R.id.apptChipPending,
                R.id.apptChipConfirmed,
                R.id.apptChipDone,
                R.id.apptChipCancelled
        };

        // 0: Tat ca; 1-4: tung trang thai
        final int[] statusFilter = {0};

        // 0: Tat ca; 1: 24/06; 2: 25/06
        final int[] dateFilter = {1};

        // 0: Tat ca; 1: Maya; 2: Alex
        final int[] doctorFilter = {0};

        // 0: Tat ca; 1: Tim mach; 2: Noi tong quat
        final int[] departmentFilter = {0};

        TextView dateButton =
                root.findViewById(R.id.apptFilterDate);

        TextView doctorButton =
                root.findViewById(R.id.apptFilterDoctor);

        TextView departmentButton =
                root.findViewById(R.id.apptFilterDepartment);

        TextView listTitle =
                root.findViewById(R.id.apptListTitle);

        TextView total =
                root.findViewById(R.id.apptTotal);

        TextView footer =
                root.findViewById(R.id.apptFooterCount);

        View empty =
                root.findViewById(R.id.apptEmpty);

        // ==================================
        // 1. CAP NHAT DANH SACH LICH HEN
        // ==================================

        Runnable refresh = () -> {

            int visibleCount = 0;

            for (int i = 0; i < cards.length; i++) {

                // Loc theo trang thai
                boolean matchStatus =
                        statusFilter[0] == 0
                                || currentStatuses[i].equals(
                                STATUSES[statusFilter[0] - 1]
                        );

                // Hai lich mau deu thuoc ngay 24/06
                boolean matchDate =
                        dateFilter[0] == 0
                                || dateFilter[0] == 1;

                // Maya ung voi lich 1, Alex lich 2
                boolean matchDoctor =
                        doctorFilter[0] == 0
                                || doctorFilter[0] == i + 1;

                // Tim mach ung voi lich 1
                // Noi tong quat ung voi lich 2
                boolean matchDepartment =
                        departmentFilter[0] == 0
                                || departmentFilter[0] == i + 1;

                boolean visible =
                        matchStatus
                                && matchDate
                                && matchDoctor
                                && matchDepartment;

                cards[i].setVisibility(
                        visible ? View.VISIBLE : View.GONE
                );

                if (visible) {
                    visibleCount++;
                }

                badges[i].setText(currentStatuses[i]);

                updateStatusBadge(
                        activity,
                        badges[i],
                        currentStatuses[i]
                );
            }

            // Cap nhat so luong
            total.setText(visibleCount + " lịch hẹn");

            footer.setText(
                    "Hiển thị " + visibleCount
                            + " trong 2 lịch hẹn"
            );

            empty.setVisibility(
                    visibleCount == 0
                            ? View.VISIBLE
                            : View.GONE
            );

            // Tieu de ngay
            if (dateFilter[0] == 2) {
                listTitle.setText("Lịch hẹn ngày 25/06");
            } else if (dateFilter[0] == 0) {
                listTitle.setText("Danh sách lịch hẹn");
            } else {
                listTitle.setText("Lịch hẹn ngày 24/06");
            }

            // To mau bo loc dang chon
            for (int i = 0; i < chipIds.length; i++) {

                TextView chip =
                        root.findViewById(chipIds[i]);

                boolean selected =
                        i == statusFilter[0];

                chip.setBackgroundResource(
                        selected
                                ? R.drawable.bg_mint_card
                                : R.drawable.bg_appt_pill
                );

                int color;

                switch (i) {
                    case 1:
                        color = Color.parseColor("#C58A16");
                        break;

                    case 3:
                        color = activity.getColor(R.color.blue);
                        break;

                    case 4:
                        color = activity.getColor(R.color.coral);
                        break;

                    default:
                        color = activity.getColor(R.color.teal);
                        break;
                }

                chip.setTextColor(color);

                chip.setTypeface(
                        null,
                        selected
                                ? Typeface.BOLD
                                : Typeface.NORMAL
                );
            }
        };

        // ==================================
        // 2. LOC TRANG THAI
        // ==================================

        for (int i = 0; i < chipIds.length; i++) {

            final int index = i;

            root.findViewById(chipIds[i])
                    .setOnClickListener(v -> {

                        statusFilter[0] = index;
                        refresh.run();
                    });
        }

        // ==================================
        // 3. LOC THEO NGAY
        // ==================================

        dateButton.setOnClickListener(v -> {

            String[] options = {
                    "Tất cả ngày",
                    "24/06/2024",
                    "25/06/2024"
            };

            showChoices(
                    activity,
                    "Chọn ngày",
                    options,
                    index -> {

                        dateFilter[0] = index;

                        if (index == 0) {
                            dateButton.setText("Ngày ▾");
                        } else if (index == 1) {
                            dateButton.setText("24/06 ▾");
                        } else {
                            dateButton.setText("25/06 ▾");
                        }

                        refresh.run();
                    }
            );
        });

        // ==================================
        // 4. LOC THEO BAC SI
        // ==================================

        doctorButton.setOnClickListener(v -> {

            String[] options = {
                    "Tất cả bác sĩ",
                    "BS. Maya Chen",
                    "BS. Alex Rivera"
            };

            showChoices(
                    activity,
                    "Chọn bác sĩ",
                    options,
                    index -> {

                        doctorFilter[0] = index;

                        if (index == 0) {
                            doctorButton.setText("Bác sĩ ▾");
                        } else if (index == 1) {
                            doctorButton.setText("Maya ▾");
                        } else {
                            doctorButton.setText("Alex ▾");
                        }

                        refresh.run();
                    }
            );
        });

        // ==================================
        // 5. LOC THEO KHOA
        // ==================================

        departmentButton.setOnClickListener(v -> {

            String[] options = {
                    "Tất cả khoa",
                    "Tim mạch",
                    "Nội tổng quát"
            };

            showChoices(
                    activity,
                    "Chọn khoa",
                    options,
                    index -> {

                        departmentFilter[0] = index;

                        if (index == 0) {
                            departmentButton.setText("Khoa ▾");
                        } else if (index == 1) {
                            departmentButton.setText("Tim mạch ▾");
                        } else {
                            departmentButton.setText("Nội TQ ▾");
                        }

                        refresh.run();
                    }
            );
        });

        // ==================================
        // 6. MO CHI TIET NGUYEN MINH ANH
        // ==================================

        root.findViewById(R.id.appointmentOpenMinhAnh)
                .setOnClickListener(v -> {

                    showAppointmentDetail(
                            activity,
                            0,
                            currentStatuses,
                            refresh
                    );
                });

        // ==================================
        // 7. MO CHI TIET TRAN QUOC HUY
        // ==================================

        root.findViewById(R.id.appointmentOpenQuocHuy)
                .setOnClickListener(v -> {

                    showAppointmentDetail(
                            activity,
                            1,
                            currentStatuses,
                            refresh
                    );
                });

        refresh.run();
    }

    // ==================================
    // 8. HOP THOAI CHI TIET LICH HEN
    // ==================================

    private static void showAppointmentDetail(
            Activity activity,
            int index,
            String[] currentStatuses,
            Runnable refresh) {

        View view = LayoutInflater.from(activity).inflate(
                R.layout.dialog_admin_appointment,
                null,
                false
        );

        boolean isMinhAnh = index == 0;

        // Ma lich hen
        setText(
                view,
                R.id.dialogApptCode,
                isMinhAnh
                        ? "Mã LH · LH-240601"
                        : "Mã LH · LH-240602"
        );

        // Ho ten benh nhan
        setText(
                view,
                R.id.dialogApptPatientName,
                isMinhAnh
                        ? "Nguyễn Minh Anh"
                        : "Trần Quốc Huy"
        );

        // Thong tin ca nhan
        setText(
                view,
                R.id.dialogApptPatientExtra,
                isMinhAnh
                        ? "12/03/1992 · Nữ · 32 tuổi"
                        : "Nam · 45 tuổi"
        );

        // Thong tin lien he
        setText(
                view,
                R.id.dialogApptPatientContact,
                isMinhAnh
                        ? "Điện thoại: 090 123 4567 · BN-018"
                        : "Mã bệnh nhân: BN-019"
        );

        // Bac si phu trach
        setText(
                view,
                R.id.dialogApptDoctorName,
                isMinhAnh
                        ? "BS. Maya Chen"
                        : "BS. Alex Rivera"
        );

        // Khoa
        setText(
                view,
                R.id.dialogApptDoctorExtra,
                isMinhAnh
                        ? "BS-001 · Khoa Tim mạch"
                        : "BS-002 · Khoa Nội tổng quát"
        );

        // Gio kham
        setText(
                view,
                R.id.dialogApptTime,
                isMinhAnh
                        ? "08:30 · 24/06/2024"
                        : "09:15 · 24/06/2024"
        );

        // Phong kham
        setText(
                view,
                R.id.dialogApptRoom,
                isMinhAnh
                        ? "Phòng 302"
                        : "Chưa cập nhật"
        );

        // Ly do kham
        setText(
                view,
                R.id.dialogApptReason,
                isMinhAnh
                        ? "Đau ngực nhẹ, hồi hộp khi vận động "
                          + "trong 2 ngày gần đây."
                        : "Chưa ghi nhận lý do khám (demo)."
        );

        TextView statusLabel =
                view.findViewById(R.id.dialogApptStatus);

        int[] statusButtonIds = {
                R.id.dialogStatusPending,
                R.id.dialogStatusConfirmed,
                R.id.dialogStatusDone,
                R.id.dialogStatusCancelled
        };

        // Trang thai ban dau
        final int[] selectedStatus = {0};

        for (int i = 0; i < STATUSES.length; i++) {

            if (STATUSES[i].equals(currentStatuses[index])) {
                selectedStatus[0] = i;
                break;
            }
        }

        // Cap nhat giao dien khi chon trang thai
        Runnable updateSelection = () -> {

            String selected =
                    STATUSES[selectedStatus[0]];

            statusLabel.setText(selected);

            updateStatusBadge(
                    activity,
                    statusLabel,
                    selected
            );

            for (int i = 0; i < statusButtonIds.length; i++) {

                TextView option =
                        view.findViewById(statusButtonIds[i]);

                boolean active = selectedStatus[0] == i;

                option.setBackgroundResource(
                        active
                                ? R.drawable.bg_mint_card
                                : R.drawable.bg_appt_pill
                );

                option.setTypeface(
                        null,
                        active
                                ? Typeface.BOLD
                                : Typeface.NORMAL
                );
            }
        };

        // Su kien chon trang thai
        for (int i = 0; i < statusButtonIds.length; i++) {

            final int position = i;

            view.findViewById(statusButtonIds[i])
                    .setOnClickListener(v -> {

                        selectedStatus[0] = position;
                        updateSelection.run();
                    });
        }

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(view)
                        .create();

        // Nut dong
        view.findViewById(R.id.dialogApptClose)
                .setOnClickListener(v -> dialog.dismiss());

        // Nut Hoan tat
        view.findViewById(R.id.dialogApptSave)
                .setOnClickListener(v -> {

                    currentStatuses[index] =
                            STATUSES[selectedStatus[0]];

                    refresh.run();

                    dialog.dismiss();

                    Toast.makeText(
                            activity,
                            "Đã cập nhật trạng thái (demo)",
                            Toast.LENGTH_SHORT
                    ).show();
                });

        updateSelection.run();
        dialog.show();

        // Chieu rong hop thoai bang 92% man hinh
        if (dialog.getWindow() != null) {

            int screenWidth =
                    activity.getResources()
                            .getDisplayMetrics()
                            .widthPixels;

            dialog.getWindow().setLayout(
                    (int) (screenWidth * 0.92f),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }

    // ==================================
    // 9. MAU TRANG THAI
    // ==================================

    private static void updateStatusBadge(
            Activity activity,
            TextView badge,
            String status) {

        int color;
        int background;

        switch (status) {

            case "Đã xác nhận":
                color = activity.getColor(R.color.teal);
                background = R.drawable.bg_appt_confirmed;
                break;

            case "Đã khám":
                color = activity.getColor(R.color.blue);
                background = R.drawable.bg_appt_pill;
                break;

            case "Đã hủy":
                color = activity.getColor(R.color.coral);
                background = R.drawable.bg_appt_pill;
                break;

            default:
                color = Color.parseColor("#C58A16");
                background = R.drawable.bg_appt_pending;
                break;
        }

        badge.setTextColor(color);
        badge.setBackgroundResource(background);
    }

    // ==================================
    // 10. GAN NOI DUNG CHO TEXTVIEW
    // ==================================

    private static void setText(
            View root,
            int id,
            String value) {

        TextView target = root.findViewById(id);

        if (target != null) {
            target.setText(value);
        }
    }

    // ==================================
    // 11. HOP THOAI LUA CHON
    // ==================================

    private interface ChoiceCallback {
        void onSelected(int index);
    }

    private static void showChoices(
            Activity activity,
            String title,
            String[] choices,
            ChoiceCallback callback) {

        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setItems(
                        choices,
                        (dialog, which) ->
                                callback.onSelected(which)
                )
                .show();
    }
}
