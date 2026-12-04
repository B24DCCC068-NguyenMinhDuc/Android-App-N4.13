
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class AdminDutyUi {

    public static void bind(Activity activity, View root) {

        // Danh sách 7 ngày
        int[] dayIds = {
                R.id.dutyDay24,
                R.id.dutyDay25,
                R.id.dutyDay26,
                R.id.dutyDay27,
                R.id.dutyDay28,
                R.id.dutyDay29,
                R.id.dutyDay30
        };

        TextView[] days = new TextView[7];

        for (int i = 0; i < 7; i++) {
            days[i] = root.findViewById(dayIds[i]);
        }

        TextView tabDay =
                root.findViewById(R.id.dutyTabDay);

        TextView tabWeek =
                root.findViewById(R.id.dutyTabWeek);

        TextView selectedDate =
                root.findViewById(R.id.dutySelectedDate);

        TextView assignedCount =
                root.findViewById(R.id.dutyAssignedCount);

        View empty =
                root.findViewById(R.id.dutyEmptyMessage);

        // Các yêu cầu chờ duyệt
        View[] pendingCards = {
                root.findViewById(R.id.dutyPendingMaya),
                root.findViewById(R.id.dutyPendingAlex)
        };

        // Các ca đã phân công
        View[] assignedCards = {
                root.findViewById(R.id.dutyAssignedAlex),
                root.findViewById(R.id.dutyAssignedEmma)
        };

        final int[] currentDay = {0};
        final boolean[] isWeek = {false};
        final boolean[] cancelled = {false, false};

        // =====================================
        // CẬP NHẬT GIAO DIỆN NGÀY / TUẦN
        // =====================================

        Runnable refresh = () -> {

            boolean hasData =
                    isWeek[0] || currentDay[0] == 0;

            for (int i = 0; i < 7; i++) {

                boolean active = currentDay[0] == i;

                days[i].setBackgroundResource(
                        active
                                ? R.drawable.bg_button
                                : R.drawable.bg_chip_unselected
                );

                days[i].setTextColor(activity.getColor(
                        active
                                ? R.color.white
                                : R.color.text_primary
                ));

                days[i].setTypeface(
                        null,
                        active
                                ? Typeface.BOLD
                                : Typeface.NORMAL
                );
            }

            updateTab(activity, tabDay, !isWeek[0]);
            updateTab(activity, tabWeek, isWeek[0]);

            if (isWeek[0]) {
                selectedDate.setText("Tuần 24–30/06");
            } else if (currentDay[0] == 0) {
                selectedDate.setText("Hôm nay · 24/06");
            } else {
                selectedDate.setText(
                        "Ngày " + (24 + currentDay[0]) + "/06"
                );
            }

            // Dữ liệu mẫu chỉ có ngày 24/06
            for (View card : pendingCards) {
                card.setVisibility(
                        hasData ? View.VISIBLE : View.GONE
                );
            }

            int count = 0;

            for (int i = 0; i < assignedCards.length; i++) {

                boolean visible =
                        hasData && !cancelled[i];

                assignedCards[i].setVisibility(
                        visible ? View.VISIBLE : View.GONE
                );

                if (visible) {
                    count++;
                }
            }

            assignedCount.setText(count + " ca");

            empty.setVisibility(
                    hasData ? View.GONE : View.VISIBLE
            );
        };

        // =====================================
        // CHỌN NGÀY 24 - 30
        // =====================================

        for (int i = 0; i < days.length; i++) {

            final int index = i;

            days[i].setOnClickListener(v -> {
                currentDay[0] = index;
                isWeek[0] = false;
                refresh.run();
            });
        }

        // =====================================
        // CHUYỂN THEO NGÀY / THEO TUẦN
        // =====================================

        tabDay.setOnClickListener(v -> {
            isWeek[0] = false;
            refresh.run();
        });

        tabWeek.setOnClickListener(v -> {
            isWeek[0] = true;
            refresh.run();
        });

        // =====================================
        // DUYỆT YÊU CẦU MAYA
        // =====================================

        bindDecision(
                activity,
                root,
                R.id.dutyApproveMaya,
                R.id.dutyRejectMaya,
                R.id.dutyActionsMaya,
                R.id.dutyResultMaya
        );

        // =====================================
        // DUYỆT YÊU CẦU ALEX
        // =====================================

        bindDecision(
                activity,
                root,
                R.id.dutyApproveAlex,
                R.id.dutyRejectAlex,
                R.id.dutyActionsAlex,
                R.id.dutyResultAlex
        );

        // =====================================
        // SỬA / HỦY CA ALEX
        // =====================================

        bindAssigned(
                activity,
                root,
                R.id.dutyEditAlex,
                R.id.dutyCancelAlex,
                R.id.dutyAssignedTimeAlex,
                cancelled,
                0,
                refresh
        );

        // =====================================
        // SỬA / HỦY CA EMMA
        // =====================================

        bindAssigned(
                activity,
                root,
                R.id.dutyEditEmma,
                R.id.dutyCancelEmma,
                R.id.dutyAssignedTimeEmma,
                cancelled,
                1,
                refresh
        );

        refresh.run();
    }

    // =====================================
    // ĐỊNH DẠNG TAB ĐANG CHỌN
    // =====================================

    private static void updateTab(
            Activity activity,
            TextView tab,
            boolean selected) {

        if (selected) {
            tab.setBackgroundResource(
                    R.drawable.bg_admin_tab_white
            );
        } else {
            tab.setBackgroundColor(Color.TRANSPARENT);
        }

        tab.setTextColor(activity.getColor(
                selected
                        ? R.color.teal
                        : R.color.text_muted
        ));

        tab.setTypeface(
                null,
                selected
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );
    }

    // =====================================
    // XÁC NHẬN HOẶC TỪ CHỐI
    // =====================================

    private static void bindDecision(
            Activity activity,
            View root,
            int approveId,
            int rejectId,
            int actionsId,
            int resultId) {

        View approve = root.findViewById(approveId);
        View reject = root.findViewById(rejectId);
        View actions = root.findViewById(actionsId);

        TextView result = root.findViewById(resultId);

        approve.setOnClickListener(v -> {

            result.setText("Đã xác nhận");
            result.setTextColor(
                    activity.getColor(R.color.teal)
            );

            actions.setVisibility(View.GONE);
            result.setVisibility(View.VISIBLE);

            toast(activity, "Đã xác nhận ca trực");
        });

        reject.setOnClickListener(v -> {

            result.setText("Đã từ chối");
            result.setTextColor(
                    activity.getColor(R.color.coral)
            );

            actions.setVisibility(View.GONE);
            result.setVisibility(View.VISIBLE);

            toast(activity, "Đã từ chối ca trực");
        });
    }

    // =====================================
    // SỬA VÀ HỦY CA ĐÃ PHÂN CÔNG
    // =====================================

    private static void bindAssigned(
            Activity activity,
            View root,
            int editId,
            int cancelId,
            int timeId,
            boolean[] cancelled,
            int index,
            Runnable refresh) {

        TextView time = root.findViewById(timeId);

        // Nút sửa ca trực
        root.findViewById(editId).setOnClickListener(v -> {

            EditText input = new EditText(activity);

            input.setSingleLine(true);
            input.setText(time.getText());
            input.setSelectAllOnFocus(true);

            new AlertDialog.Builder(activity)
                    .setTitle("Sửa ca trực")
                    .setMessage(
                            "Nhập thời gian và phòng trực mới"
                    )
                    .setView(input)
                    .setPositiveButton("Lưu", (dialog, which) -> {

                        String newTime = input.getText()
                                .toString()
                                .trim();

                        if (!newTime.isEmpty()) {
                            time.setText(newTime);
                            toast(activity, "Đã sửa ca trực");
                        }
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });

        // Nút hủy lịch
        root.findViewById(cancelId).setOnClickListener(v -> {

            new AlertDialog.Builder(activity)
                    .setTitle("Hủy lịch trực")
                    .setMessage(
                            "Bạn có muốn hủy ca trực này?"
                    )
                    .setPositiveButton(
                            "Hủy lịch",
                            (dialog, which) -> {

                                cancelled[index] = true;
                                refresh.run();

                                toast(
                                        activity,
                                        "Đã hủy ca trực"
                                );
                            }
                    )
                    .setNegativeButton("Quay lại", null)
                    .show();
        });
    }

    private static void toast(
            Activity activity,
            String message) {

        Toast.makeText(
                activity,
                message + " (demo)",
                Toast.LENGTH_SHORT
        ).show();
    }
}
