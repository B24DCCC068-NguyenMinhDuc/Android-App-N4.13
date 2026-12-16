
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Profile;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminStaffUi {

    private final Activity activity;
    private final View root;
    private final LinearLayout list;
    private final View firstDemoCard;

    private final List<Profile> profiles =
            new ArrayList<>();

    private final List<View> dynamicViews =
            new ArrayList<>();

    private EditText search;
    private TextView footer;

    // 0: Tat ca
    // 1: Bac si
    // 2: Benh nhan
    private int filter = 0;
    private boolean loaded = false;

    private AdminStaffUi(
            Activity activity,
            View root,
            LinearLayout list,
            View firstDemoCard
    ) {
        this.activity = activity;
        this.root = root;
        this.list = list;
        this.firstDemoCard = firstDemoCard;
    }

    // ====================================
    // 1. KHOI TAO NHAN SU
    // ====================================

    public static void bind(
            Activity activity,
            View root,
            Runnable openDepartments
    ) {

        View firstCard = root.findViewById(
                R.id.staffCardMaya
        );

        if (firstCard == null ||
                !(firstCard.getParent()
                        instanceof LinearLayout)) {

            Toast.makeText(
                    activity,
                    "Không tìm thấy danh sách nhân sự",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        LinearLayout container =
                (LinearLayout) firstCard.getParent();

        AdminStaffUi ui = new AdminStaffUi(
                activity,
                root,
                container,
                firstCard
        );

        ui.setup(openDepartments);
        ui.loadProfiles();
    }

    // ====================================
    // 2. SU KIEN CAC NUT
    // ====================================

    private void setup(
            Runnable openDepartments
    ) {

        search = root.findViewById(
                R.id.adminStaffSearch
        );

        footer = root.findViewById(
                R.id.adminStaffFooter
        );

        // An cac card nhan su mau trong Figma
        int[] sampleIds = {
                R.id.staffCardMaya,
                R.id.staffCardAlex,
                R.id.staffCardMinhAnh,
                R.id.staffCardQuocHuy
        };

        for (int id : sampleIds) {
            View card = root.findViewById(id);

            if (card != null) {
                card.setVisibility(View.GONE);
            }
        }

        // Loc tat ca
        setClick(
                R.id.adminStaffFilterAll,
                () -> selectFilter(0)
        );

        // Loc bac si
        setClick(
                R.id.adminStaffFilterDoctor,
                () -> selectFilter(1)
        );

        // Loc benh nhan
        setClick(
                R.id.adminStaffFilterPatient,
                () -> selectFilter(2)
        );

        // UC21 - Them bac si
        setClick(
                R.id.adminStaffAdd,
                () -> AdminCreateDoctorDialog.show(
                        activity,
                        this::loadProfiles
                )
        );

        // Khoa / Phong ban
        setClick(
                R.id.adminStaffTabDepartments,
                () -> {
                    if (openDepartments != null) {
                        openDepartments.run();
                    }
                }
        );

        // Tim kiem
        if (search != null) {

            search.setHint(
                    "Tìm theo tên hoặc chuyên khoa"
            );

            search.addTextChangedListener(
                    new TextWatcher() {

                        @Override
                        public void beforeTextChanged(
                                CharSequence s,
                                int start,
                                int count,
                                int after
                        ) {
                        }

                        @Override
                        public void onTextChanged(
                                CharSequence s,
                                int start,
                                int before,
                                int count
                        ) {
                            renderList();
                        }

                        @Override
                        public void afterTextChanged(
                                Editable s
                        ) {
                        }
                    });
        }

        updateFilterButtons();
    }

    private void setClick(
            int id,
            Runnable action
    ) {

        View button = root.findViewById(id);

        if (button != null) {
            button.setOnClickListener(
                    v -> action.run()
            );
        }
    }

    // ====================================
    // 3. TAI DU LIEU SUPABASE
    // ====================================

    private void loadProfiles() {

        loaded = false;

        showMessage(
                "Đang tải danh sách nhân sự..."
        );

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(
                        "id,full_name,role,phone," +
                                "specialty,department," +
                                "consultation_fee,is_active"
                )
                .enqueue(
                        new Callback<List<Profile>>() {

                            @Override
                            public void onResponse(
                                    Call<List<Profile>> call,
                                    Response<List<Profile>> response
                            ) {

                                if (!isCurrentPage()) {
                                    return;
                                }

                                if (!response.isSuccessful() ||
                                        response.body() == null) {

                                    showMessage(
                                            "Không tải được nhân sự (HTTP " +
                                                    response.code() + ")"
                                    );

                                    return;
                                }

                                profiles.clear();

                                for (Profile profile : response.body()) {

                                    if (profile == null) {
                                        continue;
                                    }

                                    String role = profile.getRole();

                                    if ("doctor".equalsIgnoreCase(role) ||
                                            "patient".equalsIgnoreCase(role)) {

                                        profiles.add(profile);
                                    }
                                }

                                loaded = true;
                                renderList();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<Profile>> call,
                                    Throwable error
                            ) {

                                if (isCurrentPage()) {
                                    showMessage(
                                            "Lỗi kết nối Supabase"
                                    );
                                }
                            }
                        });
    }

    // ====================================
    // 4. TIM KIEM VA LOC
    // ====================================

    private void selectFilter(int value) {

        filter = value;

        updateFilterButtons();
        renderList();
    }

    private void updateFilterButtons() {

        updateChip(
                R.id.adminStaffFilterAll,
                filter == 0
        );

        updateChip(
                R.id.adminStaffFilterDoctor,
                filter == 1
        );

        updateChip(
                R.id.adminStaffFilterPatient,
                filter == 2
        );
    }

    private void updateChip(
            int id,
            boolean selected
    ) {

        TextView chip = root.findViewById(id);

        if (chip == null) {
            return;
        }

        chip.setBackgroundResource(
                selected
                        ? R.drawable.bg_mint_card
                        : R.drawable.bg_chip_unselected
        );

        chip.setTextColor(
                activity.getColor(
                        selected
                                ? R.color.teal
                                : R.color.text_muted
                )
        );
    }

    private void renderList() {

        if (!loaded || !isCurrentPage()) {
            return;
        }

        clearDynamicViews();

        String keyword = search == null
                ? ""
                : normalize(
                search.getText().toString()
        );

        List<Profile> results =
                new ArrayList<>();

        for (Profile profile : profiles) {

            String role = profile.getRole();

            if (filter == 1 &&
                    !"doctor".equalsIgnoreCase(role)) {
                continue;
            }

            if (filter == 2 &&
                    !"patient".equalsIgnoreCase(role)) {
                continue;
            }

            String searchable = normalize(
                    safe(profile.getFullName()) + " " +
                            safe(profile.getSpecialty()) + " " +
                            safe(profile.getDepartment()) + " " +
                            safe(profile.getId())
            );

            if (searchable.contains(keyword)) {
                results.add(profile);
            }
        }

        if (footer != null) {
            footer.setText(
                    "Hiển thị " + results.size() +
                            " trong " + profiles.size() +
                            " tài khoản"
            );
        }

        if (results.isEmpty()) {

            showMessage(
                    "Không có tài khoản phù hợp"
            );

            return;
        }

        int index = list.indexOfChild(
                firstDemoCard
        );

        if (index < 0) {
            return;
        }

        for (Profile profile : results) {

            View card = createCard(profile);

            list.addView(
                    card,
                    index++,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

            dynamicViews.add(card);

            View space = new View(activity);

            list.addView(
                    space,
                    index++,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(8)
                    )
            );

            dynamicViews.add(space);
        }
    }

    // ====================================
    // 5. HIEN THI THE NHAN SU
    // ====================================

    private View createCard(Profile profile) {

        boolean isDoctor =
                "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

        LinearLayout card =
                new LinearLayout(activity);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                dp(14),
                dp(12),
                dp(14),
                dp(12)
        );

        GradientDrawable background =
                new GradientDrawable();

        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));

        background.setStroke(
                dp(1),
                0xFFE0EAE7
        );

        card.setBackground(background);

        String name = safe(
                profile.getFullName()
        );

        if (name.isEmpty()) {
            name = "Chưa cập nhật tên";
        }

        if (isDoctor &&
                !name.startsWith("BS.") &&
                !name.startsWith("Bác sĩ")) {

            name = "BS. " + name;
        }

        TextView nameView = text(
                name,
                14,
                R.color.text_primary,
                true
        );

        nameView.setSingleLine(true);

        nameView.setEllipsize(
                TextUtils.TruncateAt.END
        );

        card.addView(nameView);

        String subtitle = isDoctor
                ? safe(profile.getDisplaySpecialty())
                : "Tài khoản bệnh nhân";

        TextView subtitleView = text(
                subtitle,
                11,
                R.color.text_muted,
                false
        );

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subtitleParams.topMargin = dp(6);

        card.addView(
                subtitleView,
                subtitleParams
        );

        LinearLayout bottom =
                new LinearLayout(activity);

        bottom.setOrientation(
                LinearLayout.HORIZONTAL
        );

        bottom.setGravity(
                Gravity.CENTER_VERTICAL
        );

        LinearLayout.LayoutParams bottomParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        bottomParams.topMargin = dp(12);

        card.addView(
                bottom,
                bottomParams
        );

        TextView roleView = text(
                isDoctor ? "Bác sĩ" : "Bệnh nhân",
                11,
                R.color.teal,
                false
        );

        bottom.addView(
                roleView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        boolean active = Boolean.TRUE.equals(
                profile.getActive()
        );

        TextView status = text(
                active ? "Hoạt động" : "Tạm ngưng",
                11,
                active
                        ? R.color.teal
                        : R.color.text_muted,
                false
        );

        bottom.addView(status);

        card.setClickable(true);
        card.setFocusable(true);

        card.setOnClickListener(
                v -> showDetails(profile)
        );

        return card;
    }

    // ====================================
    // 6. CHI TIET VA UC22 CHINH SUA
    // ====================================

    private void showDetails(Profile profile) {

        boolean isDoctor =
                "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

        StringBuilder message =
                new StringBuilder();

        message.append("Họ tên: ")
                .append(display(profile.getFullName()))
                .append("\n\n");

        message.append("Vai trò: ")
                .append(
                        isDoctor ? "Bác sĩ" : "Bệnh nhân"
                )
                .append("\n\n");

        message.append("Số điện thoại: ")
                .append(display(profile.getPhone()))
                .append("\n\n");

        if (isDoctor) {

            message.append("Chuyên khoa: ")
                    .append(
                            display(profile.getSpecialty())
                    )
                    .append("\n\n");

            message.append("Khoa: ")
                    .append(
                            display(profile.getDepartment())
                    )
                    .append("\n\n");

            message.append("Phí khám: ")
                    .append(formatMoney(
                            profile.getConsultationFee()
                    ))
                    .append("\n\n");
        }

        message.append("Trạng thái: ")
                .append(
                        Boolean.TRUE.equals(
                                profile.getActive()
                        )
                                ? "Hoạt động"
                                : "Tạm ngưng"
                );

        AlertDialog.Builder builder =
                new AlertDialog.Builder(activity)
                        .setTitle(
                                isDoctor
                                        ? "Thông tin bác sĩ"
                                        : "Thông tin bệnh nhân"
                        )
                        .setMessage(
                                message.toString()
                        )
                        .setPositiveButton(
                                "Đóng",
                                null
                        );

        // CHI BAC SI MOI CO NUT CHINH SUA
        if (isDoctor) {

            builder.setNeutralButton(
                    "Chỉnh sửa",
                    (dialog, which) ->
                            AdminEditDoctorDialog.show(
                                    activity,
                                    profile,
                                    this::loadProfiles
                            )
            );
        }

        builder.show();
    }

    // ====================================
    // 7. HAM HO TRO
    // ====================================

    private void clearDynamicViews() {

        for (View view : dynamicViews) {
            if (view.getParent() == list) {
                list.removeView(view);
            }
        }

        dynamicViews.clear();
    }

    private void showMessage(String message) {

        clearDynamicViews();

        int index = list.indexOfChild(
                firstDemoCard
        );

        if (index < 0) {
            return;
        }

        TextView notice = text(
                message,
                12,
                R.color.text_muted,
                false
        );

        notice.setGravity(Gravity.CENTER);

        list.addView(
                notice,
                index,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(60)
                )
        );

        dynamicViews.add(notice);
    }

    private TextView text(
            String value,
            int size,
            int colorId,
            boolean bold
    ) {

        TextView view = new TextView(activity);

        view.setText(value);
        view.setTextSize(size);

        view.setTextColor(
                activity.getColor(colorId)
        );

        if (bold) {
            view.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private String formatMoney(Object amount) {

        if (amount == null) {
            return "Chưa cập nhật";
        }

        try {
            double value = Double.parseDouble(
                    String.valueOf(amount)
            );

            NumberFormat formatter =
                    NumberFormat.getNumberInstance(
                            new Locale("vi", "VN")
                    );

            formatter.setMaximumFractionDigits(0);

            return formatter.format(value) + " đ";

        } catch (NumberFormatException e) {
            return "Chưa cập nhật";
        }
    }

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return Normalizer.normalize(
                        value.toLowerCase(
                                new Locale("vi", "VN")
                        ),
                        Normalizer.Form.NFD
                ).replaceAll("\\p{M}+", "")
                .replace("đ", "d")
                .trim();
    }

    private String display(String value) {

        return value == null ||
                value.trim().isEmpty()
                ? "Chưa cập nhật"
                : value;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {

        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private boolean isCurrentPage() {

        return root.getParent() != null
                && root.isAttachedToWindow()
                && !activity.isFinishing()
                && !activity.isDestroyed();
    }
}
