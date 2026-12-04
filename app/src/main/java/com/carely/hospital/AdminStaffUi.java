
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class AdminStaffUi {

    public static void bind(
            Activity activity,
            View root,
            Runnable openDepartments) {

        // 4 thẻ nhân sự mẫu
        int[] cardIds = {
                R.id.staffCardMaya,
                R.id.staffCardAlex,
                R.id.staffCardMinhAnh,
                R.id.staffCardQuocHuy
        };

        int[] nameIds = {
                R.id.staffNameMaya,
                R.id.staffNameAlex,
                R.id.staffNameMinhAnh,
                R.id.staffNameQuocHuy
        };

        int[] statusIds = {
                R.id.staffStatusMaya,
                R.id.staffStatusAlex,
                R.id.staffStatusMinhAnh,
                R.id.staffStatusQuocHuy
        };

        int[] switchIds = {
                R.id.staffSwitchMaya,
                R.id.staffSwitchAlex,
                R.id.staffSwitchMinhAnh,
                R.id.staffSwitchQuocHuy
        };

        int[] editIds = {
                R.id.staffEditMaya,
                R.id.staffEditAlex,
                R.id.staffEditMinhAnh,
                R.id.staffEditQuocHuy
        };

        int[] deleteIds = {
                R.id.staffDeleteMaya,
                R.id.staffDeleteAlex,
                R.id.staffDeleteMinhAnh,
                R.id.staffDeleteQuocHuy
        };

        // Mã và vai trò phục vụ tìm kiếm
        String[] codes = {
                "BS-001",
                "BS-002",
                "BN-018",
                "BN-019"
        };

        String[] roles = {
                "Bác sĩ",
                "Bác sĩ",
                "Bệnh nhân",
                "Bệnh nhân"
        };

        View[] cards = new View[4];
        TextView[] names = new TextView[4];
        TextView[] statuses = new TextView[4];

        boolean[] removed = new boolean[4];

        EditText search =
                root.findViewById(R.id.adminStaffSearch);

        TextView footer =
                root.findViewById(R.id.adminStaffFooter);

        int[] filterIds = {
                R.id.adminStaffFilterAll,
                R.id.adminStaffFilterDoctor,
                R.id.adminStaffFilterPatient
        };

        // 0 = Tất cả, 1 = Bác sĩ, 2 = Bệnh nhân
        final int[] selectedFilter = {0};

        for (int i = 0; i < 4; i++) {
            cards[i] = root.findViewById(cardIds[i]);
            names[i] = root.findViewById(nameIds[i]);
            statuses[i] = root.findViewById(statusIds[i]);
        }

        // Cập nhật danh sách khi tìm kiếm hoặc lọc
        Runnable refresh = () -> {

            String keyword = search.getText()
                    .toString()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            int visibleCount = 0;

            for (int i = 0; i < cards.length; i++) {

                String accountText =
                        names[i].getText().toString()
                                + " " + codes[i];

                boolean matchesSearch = accountText
                        .toLowerCase(Locale.ROOT)
                        .contains(keyword);

                boolean matchesRole =
                        selectedFilter[0] == 0
                                || (selectedFilter[0] == 1
                                && roles[i].equals("Bác sĩ"))
                                || (selectedFilter[0] == 2
                                && roles[i].equals("Bệnh nhân"));

                boolean visible =
                        !removed[i]
                                && matchesSearch
                                && matchesRole;

                cards[i].setVisibility(
                        visible ? View.VISIBLE : View.GONE
                );

                if (visible) {
                    visibleCount++;
                }
            }

            footer.setText(
                    "Hiển thị " + visibleCount
                            + " trong 228 tài khoản"
            );
        };

        // 1. BỘ LỌC NHÂN SỰ
        for (int i = 0; i < filterIds.length; i++) {

            final int position = i;

            TextView chip = root.findViewById(filterIds[i]);

            chip.setOnClickListener(v -> {

                selectedFilter[0] = position;

                for (int j = 0; j < filterIds.length; j++) {

                    TextView item =
                            root.findViewById(filterIds[j]);

                    boolean active = j == position;

                    item.setBackgroundResource(
                            active
                                    ? R.drawable.bg_mint_card
                                    : R.drawable.bg_chip_unselected
                    );

                    item.setTextColor(
                            activity.getColor(
                                    active
                                            ? R.color.teal
                                            : R.color.text_muted
                            )
                    );
                }

                refresh.run();
            });
        }

        // 2. TÌM KIẾM
        search.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                refresh.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // 3. KHÓA / MỞ KHÓA
        for (int i = 0; i < 4; i++) {

            final int index = i;

            Switch toggle =
                    root.findViewById(switchIds[i]);

            toggle.setOnCheckedChangeListener(
                    (button, isChecked) -> {

                        statuses[index].setText(
                                isChecked
                                        ? "Hoạt động"
                                        : "Khóa"
                        );

                        statuses[index].setTextColor(
                                activity.getColor(
                                        isChecked
                                                ? R.color.teal
                                                : R.color.text_muted
                                )
                        );
                    }
            );
        }

        // 4. SỬA VÀ XÓA TÀI KHOẢN
        for (int i = 0; i < 4; i++) {

            final int index = i;

            // Sửa tên hiển thị mẫu
            root.findViewById(editIds[i])
                    .setOnClickListener(v -> {

                        EditText input = new EditText(activity);

                        input.setSingleLine(true);
                        input.setText(names[index].getText());

                        new AlertDialog.Builder(activity)
                                .setTitle("Sửa tài khoản")
                                .setView(input)
                                .setPositiveButton(
                                        "Lưu",
                                        (dialog, which) -> {

                                            String newName =
                                                    input.getText()
                                                            .toString()
                                                            .trim();

                                            if (!newName.isEmpty()) {
                                                names[index].setText(newName);
                                                refresh.run();
                                            }
                                        }
                                )
                                .setNegativeButton("Hủy", null)
                                .show();
                    });

            // Xóa tài khoản khỏi danh sách demo
            root.findViewById(deleteIds[i])
                    .setOnClickListener(v -> {

                        new AlertDialog.Builder(activity)
                                .setTitle("Xóa tài khoản")
                                .setMessage(
                                        "Bạn muốn ẩn tài khoản này "
                                                + "khỏi danh sách demo?"
                                )
                                .setPositiveButton(
                                        "Xóa",
                                        (dialog, which) -> {

                                            removed[index] = true;
                                            refresh.run();
                                        }
                                )
                                .setNegativeButton("Hủy", null)
                                .show();
                    });
        }

        // 5. THÊM TÀI KHOẢN - FORM DEMO
        root.findViewById(R.id.adminStaffAdd)
                .setOnClickListener(v -> {

                    EditText input = new EditText(activity);
                    input.setSingleLine(true);
                    input.setHint("Nhập họ và tên");

                    new AlertDialog.Builder(activity)
                            .setTitle("Thêm tài khoản")
                            .setView(input)
                            .setPositiveButton(
                                    "Tiếp tục",
                                    (dialog, which) -> {

                                        String name = input.getText()
                                                .toString()
                                                .trim();

                                        Toast.makeText(
                                                activity,
                                                name.isEmpty()
                                                        ? "Chưa nhập họ tên"
                                                        : "Đã nhập: " + name
                                                          + " (demo)",
                                                Toast.LENGTH_SHORT
                                        ).show();
                                    }
                            )
                            .setNegativeButton("Hủy", null)
                            .show();
                });

        // 6. CHUYỂN SANG KHOA / PHÒNG BAN
        root.findViewById(R.id.adminStaffTabDepartments)
                .setOnClickListener(v -> {

                    if (openDepartments != null) {
                        openDepartments.run();
                    }
                });

        refresh.run();
    }
}
