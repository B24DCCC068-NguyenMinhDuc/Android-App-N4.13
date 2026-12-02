
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class AdminDepartmentsUi {

    public static void bind(
            Activity activity,
            View root,
            Runnable openAccounts) {

        int[] cardIds = {
                R.id.deptCardHeart,
                R.id.deptCardNeuro,
                R.id.deptCardPediatric,
                R.id.deptCardGeneral
        };

        int[] nameIds = {
                R.id.deptNameHeart,
                R.id.deptNameNeuro,
                R.id.deptNamePediatric,
                R.id.deptNameGeneral
        };

        int[] editIds = {
                R.id.deptEditHeart,
                R.id.deptEditNeuro,
                R.id.deptEditPediatric,
                R.id.deptEditGeneral
        };

        int[] deleteIds = {
                R.id.deptDeleteHeart,
                R.id.deptDeleteNeuro,
                R.id.deptDeletePediatric,
                R.id.deptDeleteGeneral
        };

        View[] cards = new View[4];
        TextView[] names = new TextView[4];

        Set<Integer> deleted = new HashSet<>();

        EditText search =
                root.findViewById(R.id.adminDeptSearch);

        TextView counter =
                root.findViewById(R.id.adminDeptCount);

        for (int i = 0; i < 4; i++) {
            cards[i] = root.findViewById(cardIds[i]);
            names[i] = root.findViewById(nameIds[i]);
        }

        // TIM KIEM KHOA
        Runnable refresh = () -> {

            String keyword = search.getText()
                    .toString()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            int visible = 0;

            for (int i = 0; i < 4; i++) {

                boolean matches = names[i].getText()
                        .toString()
                        .toLowerCase(Locale.ROOT)
                        .contains(keyword);

                boolean show =
                        !deleted.contains(i) && matches;

                cards[i].setVisibility(
                        show ? View.VISIBLE : View.GONE
                );

                if (show) {
                    visible++;
                }
            }

            counter.setText(visible + " khoa");
        };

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

        // SUA VA XOA KHOA
        for (int i = 0; i < 4; i++) {

            final int index = i;

            // NUT SUA
            root.findViewById(editIds[i])
                    .setOnClickListener(v -> {

                        EditText input =
                                new EditText(activity);

                        input.setSingleLine(true);
                        input.setText(names[index].getText());

                        new AlertDialog.Builder(activity)
                                .setTitle("Sửa tên khoa")
                                .setView(input)
                                .setPositiveButton(
                                        "Lưu",
                                        (dialog, which) -> {

                                            String name = input
                                                    .getText()
                                                    .toString()
                                                    .trim();

                                            if (!name.isEmpty()) {
                                                names[index].setText(name);
                                                refresh.run();
                                            }
                                        }
                                )
                                .setNegativeButton("Hủy", null)
                                .show();
                    });

            // NUT XOA
            root.findViewById(deleteIds[i])
                    .setOnClickListener(v -> {

                        new AlertDialog.Builder(activity)
                                .setTitle("Xóa khoa")
                                .setMessage(
                                        "Bạn có muốn xóa khoa này?"
                                )
                                .setPositiveButton(
                                        "Xóa",
                                        (dialog, which) -> {

                                            deleted.add(index);
                                            refresh.run();
                                        }
                                )
                                .setNegativeButton("Hủy", null)
                                .show();
                    });
        }

        // NUT THEM KHOA
        root.findViewById(R.id.adminDeptAdd)
                .setOnClickListener(v -> {

                    EditText input =
                            new EditText(activity);

                    input.setHint("Nhập tên khoa");
                    input.setSingleLine(true);

                    new AlertDialog.Builder(activity)
                            .setTitle("Thêm khoa mới")
                            .setView(input)
                            .setPositiveButton(
                                    "Thêm",
                                    (dialog, which) -> {

                                        Toast.makeText(
                                                activity,
                                                "Chức năng thêm khoa đang ở chế độ demo",
                                                Toast.LENGTH_SHORT
                                        ).show();
                                    }
                            )
                            .setNegativeButton("Hủy", null)
                            .show();
                });

        // CHUYEN VE TAI KHOAN NHAN SU
        root.findViewById(R.id.adminDeptAccounts)
                .setOnClickListener(v -> {

                    if (openAccounts != null) {
                        openAccounts.run();
                    }
                });

        refresh.run();
    }
}
