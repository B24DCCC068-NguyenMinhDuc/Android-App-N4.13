package com.carely.hospital;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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

    // =====================================
    // MAU GIAO DIEN CARELY
    // =====================================

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF718681;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int MINT = 0xFFE5F7F1;
    private static final int BLUE = 0xFF2563EB;
    private static final int BLUE_SOFT = 0xFFDBEAFE;
    private static final int LIGHT = 0xFFF8FBFA;
    private static final int WHITE = Color.WHITE;

    private final Activity activity;
    private final View root;
    private final LinearLayout list;
    private final View firstDemoCard;

    private final List<Profile> profiles =
            new ArrayList<>();

    private final List<View> dynamicViews =
            new ArrayList<>();

    private EditText search;
    private TextView countView;
    private TextView footer;
    private TextView pageView;
    private TextView addButton;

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

    // =====================================
    // 1. KHOI TAO GIAO DIEN
    // =====================================

    public static void bind(
            Activity activity,
            View root,
            Runnable openDepartments
    ) {

        View firstCard = root.findViewById(
                R.id.staffCardMaya
        );

        if (firstCard == null
                || !(firstCard.getParent()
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

    // =====================================
    // 2. CAI DAT CAC NUT
    // =====================================

    private void setup(Runnable openDepartments) {

        search = root.findViewById(
                R.id.adminStaffSearch
        );

        countView = root.findViewById(
                R.id.adminStaffCount
        );

        footer = root.findViewById(
                R.id.adminStaffFooter
        );

        pageView = root.findViewById(
                R.id.adminStaffPage
        );

        View addView = root.findViewById(
                R.id.adminStaffAdd
        );

        if (addView instanceof TextView) {

            addButton = (TextView) addView;
        }

        if (countView != null) {
            countView.setText("Đang tải...");
        }

        if (footer != null) {
            footer.setText("");
        }

        if (pageView != null) {
            pageView.setText("");
        }

        // An cac card du lieu mau Figma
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

        // Them tai khoan
        setClick(
                R.id.adminStaffAdd,
                this::handleAddAccount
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

        // Tim kiem nhan su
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

        updateAddButton();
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

    // =====================================
    // 3. DIEU HUONG THEM TAI KHOAN
    // =====================================

    private void handleAddAccount() {

        // Dang loc bac si
        if (filter == 1) {

            openCreateDoctor();
            return;
        }

        // Dang loc benh nhan
        if (filter == 2) {

            openCreatePatient();
            return;
        }

        // Dang o tab Tat ca
        showAddAccountDialog();
    }

    private void showAddAccountDialog() {

        if (activity.isFinishing()
                || activity.isDestroyed()) {

            return;
        }

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        LinearLayout panel = column();

        panel.setPadding(
                dp(22),
                dp(22),
                dp(22),
                dp(20)
        );

        panel.setBackground(
                rounded(
                        WHITE,
                        WHITE,
                        20
                )
        );

        panel.setClipToOutline(true);

        // Header
        LinearLayout header = row();

        LinearLayout heading = column();

        heading.addView(
                uiText(
                        "Thêm tài khoản",
                        20,
                        DARK,
                        true
                )
        );

        TextView subtitle = uiText(
                "Chọn loại tài khoản cần tạo mới",
                12,
                MUTED,
                false
        );

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subParams.topMargin = dp(5);

        heading.addView(
                subtitle,
                subParams
        );

        header.addView(
                heading,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView closeIcon = uiText(
                "×",
                24,
                MUTED,
                false
        );

        closeIcon.setGravity(Gravity.CENTER);

        closeIcon.setOnClickListener(
                v -> dialog.dismiss()
        );

        header.addView(
                closeIcon,
                new LinearLayout.LayoutParams(
                        dp(34),
                        dp(34)
                )
        );

        panel.addView(header);

        // Lua chon 1: Them bac si
        View doctorOption = createAccountOption(
                "BS",
                MINT,
                TEAL,
                "Thêm bác sĩ",
                "Tạo hồ sơ bác sĩ và chuyên khoa làm việc",
                v -> {
                    dialog.dismiss();
                    openCreateDoctor();
                }
        );

        LinearLayout.LayoutParams doctorParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        doctorParams.topMargin = dp(18);

        panel.addView(
                doctorOption,
                doctorParams
        );

        // Lua chon 2: Them benh nhan
        View patientOption = createAccountOption(
                "BN",
                BLUE_SOFT,
                BLUE,
                "Thêm bệnh nhân",
                "Tạo tài khoản khám chữa bệnh mới",
                v -> {
                    dialog.dismiss();
                    openCreatePatient();
                }
        );

        LinearLayout.LayoutParams patientParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        patientParams.topMargin = dp(10);

        panel.addView(
                patientOption,
                patientParams
        );

        // Nut Huy
        TextView cancelButton = uiButton(
                "Hủy",
                LIGHT,
                DARK,
                BORDER
        );

        cancelButton.setOnClickListener(
                v -> dialog.dismiss()
        );

        LinearLayout.LayoutParams cancelParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                );

        cancelParams.topMargin = dp(18);

        panel.addView(
                cancelButton,
                cancelParams
        );

        dialog.setContentView(panel);

        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.50f;

            window.setAttributes(params);

            int screenWidth =
                    activity.getResources()
                            .getDisplayMetrics()
                            .widthPixels;

            window.setLayout(
                    Math.min(
                            screenWidth - dp(36),
                            dp(420)
                    ),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );

            window.setGravity(Gravity.CENTER);
        }
    }

    private View createAccountOption(
            String code,
            int badgeBg,
            int badgeTextColor,
            String title,
            String subtitle,
            View.OnClickListener onClick
    ) {

        LinearLayout option = row();

        option.setPadding(
                dp(14),
                dp(13),
                dp(12),
                dp(13)
        );

        option.setBackground(
                rounded(
                        LIGHT,
                        BORDER,
                        14
                )
        );

        option.setClickable(true);
        option.setFocusable(true);
        option.setOnClickListener(onClick);

        TextView badge = uiText(
                code,
                14,
                badgeTextColor,
                true
        );

        badge.setGravity(Gravity.CENTER);

        badge.setBackground(
                rounded(
                        badgeBg,
                        badgeBg,
                        11
                )
        );

        LinearLayout.LayoutParams badgeParams =
                new LinearLayout.LayoutParams(
                        dp(42),
                        dp(42)
                );

        badgeParams.rightMargin = dp(12);

        option.addView(
                badge,
                badgeParams
        );

        LinearLayout texts = column();

        texts.addView(
                uiText(
                        title,
                        15,
                        DARK,
                        true
                )
        );

        TextView sub = uiText(
                subtitle,
                12,
                MUTED,
                false
        );

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subParams.topMargin = dp(3);

        texts.addView(
                sub,
                subParams
        );

        option.addView(
                texts,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView arrow = uiText(
                "›",
                22,
                MUTED,
                false
        );

        arrow.setGravity(Gravity.CENTER);
        arrow.setPadding(dp(8), 0, dp(2), 0);

        option.addView(arrow);

        return option;
    }

    // =====================================
    // 4. THEM BAC SI
    // =====================================

    private void openCreateDoctor() {

        AdminCreateDoctorDialog.show(
                activity,
                this::loadProfiles
        );
    }

    // =====================================
    // 5. THEM BENH NHAN
    // =====================================

    private void openCreatePatient() {

        AdminCreatePatientDialog.show(
                activity,
                this::loadProfiles
        );
    }

    // =====================================
    // 6. CAP NHAT TEN NUT THEM
    // =====================================

    private void updateAddButton() {

        if (addButton == null) {
            return;
        }

        switch (filter) {

            case 1:

                addButton.setText(
                        "+ Thêm bác sĩ"
                );
                break;

            case 2:

                addButton.setText(
                        "+ Thêm bệnh nhân"
                );
                break;

            default:

                addButton.setText(
                        "+ Thêm tài khoản"
                );
                break;
        }
    }

    // =====================================
    // 7. TAI DANH SACH NHAN SU
    // =====================================

    private void loadProfiles() {

        loaded = false;

        if (countView != null) {
            countView.setText("Đang tải...");
        }

        if (footer != null) {
            footer.setText("");
        }

        if (pageView != null) {
            pageView.setText("");
        }

        showMessage(
                "Đang tải danh sách nhân sự..."
        );

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(
                        "id,full_name,role,phone,"
                                + "specialty,department,"
                                + "consultation_fee,is_active"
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

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    if (countView != null) {
                                        countView.setText("Chưa tải được");
                                    }

                                    if (footer != null) {
                                        footer.setText("");
                                    }

                                    if (pageView != null) {
                                        pageView.setText("");
                                    }

                                    showMessage(
                                            "Không tải được nhân sự (HTTP "
                                                    + response.code()
                                                    + ")"
                                    );

                                    return;
                                }

                                profiles.clear();

                                for (Profile profile : response.body()) {

                                    if (profile == null) {
                                        continue;
                                    }

                                    String role =
                                            profile.getRole();

                                    if ("doctor".equalsIgnoreCase(role)
                                            || "patient".equalsIgnoreCase(role)) {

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

                                    if (countView != null) {
                                        countView.setText("Chưa tải được");
                                    }

                                    if (footer != null) {
                                        footer.setText("");
                                    }

                                    if (pageView != null) {
                                        pageView.setText("");
                                    }

                                    showMessage(
                                            "Lỗi kết nối Supabase"
                                    );
                                }
                            }
                        });
    }

    // =====================================
    // 8. TIM KIEM VA LOC
    // =====================================

    private void selectFilter(int newFilter) {

        filter = newFilter;

        updateFilterButtons();

        updateAddButton();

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

    // =====================================
    // 9. HIEN THI DANH SACH
    // =====================================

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

            String role =
                    profile.getRole();

            if (filter == 1
                    && !"doctor".equalsIgnoreCase(role)) {

                continue;
            }

            if (filter == 2
                    && !"patient".equalsIgnoreCase(role)) {

                continue;
            }

            String searchable = normalize(
                    safe(profile.getFullName()) + " "
                            + safe(profile.getSpecialty()) + " "
                            + safe(profile.getDepartment()) + " "
                            + safe(profile.getId())
            );

            if (searchable.contains(keyword)) {

                results.add(profile);
            }
        }

        if (countView != null) {

            countView.setText(
                    results.size() + " tài khoản"
            );
        }

        if (footer != null) {

            footer.setText(
                    "Hiển thị "
                            + results.size()
                            + " trong "
                            + profiles.size()
                            + " tài khoản"
            );
        }

        if (pageView != null) {

            pageView.setText(
                    results.isEmpty()
                            ? ""
                            : "Trang 1 / 1"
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

    // =====================================
    // 10. TAO CARD NHAN SU
    // =====================================

    private View createCard(Profile profile) {

        boolean isDoctor =
                "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

        LinearLayout card = column();

        card.setPadding(
                dp(14),
                dp(12),
                dp(14),
                dp(12)
        );

        card.setBackground(
                rounded(
                        WHITE,
                        BORDER,
                        13
                )
        );

        String name = safe(
                profile.getFullName()
        );

        if (name.isEmpty()) {

            name = "Chưa cập nhật tên";
        }

        if (isDoctor
                && !name.startsWith("BS.")
                && !name.startsWith("Bác sĩ")) {

            name = "BS. " + name;
        }

        TextView nameView = textRes(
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

        TextView subtitleView = textRes(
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

        // Vai tro va trang thai
        LinearLayout bottom = row();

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

        TextView roleView = textRes(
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

        boolean active =
                Boolean.TRUE.equals(
                        profile.getActive()
                );

        TextView status = textRes(
                active ? "Hoạt động" : "Tạm ngưng",
                11,
                active
                        ? R.color.teal
                        : R.color.text_muted,
                false
        );

        bottom.addView(status);

        // Mo chi tiet
        card.setClickable(true);
        card.setFocusable(true);

        card.setOnClickListener(
                v -> showDetails(profile)
        );

        return card;
    }

    // =====================================
    // 11. POPUP THONG TIN NHAN SU
    // =====================================

    private void showDetails(Profile profile) {

        if (activity.isFinishing()
                || activity.isDestroyed()) {

            return;
        }

        boolean isDoctor =
                "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

        boolean active =
                Boolean.TRUE.equals(
                        profile.getActive()
                );

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        LinearLayout panel = column();

        panel.setBackground(
                rounded(
                        WHITE,
                        WHITE,
                        20
                )
        );

        panel.setClipToOutline(true);

        // =====================================
        // 11.1. HEADER
        // =====================================

        LinearLayout header = row();

        header.setPadding(
                dp(18),
                dp(18),
                dp(16),
                dp(17)
        );

        panel.addView(header);

        TextView icon = uiText(
                isDoctor ? "BS" : "BN",
                15,
                TEAL,
                true
        );

        icon.setGravity(Gravity.CENTER);

        icon.setBackground(
                rounded(
                        MINT,
                        MINT,
                        12
                )
        );

        header.addView(
                icon,
                new LinearLayout.LayoutParams(
                        dp(44),
                        dp(44)
                )
        );

        LinearLayout heading = column();

        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );

        headingParams.leftMargin = dp(11);

        header.addView(
                heading,
                headingParams
        );

        heading.addView(
                uiText(
                        isDoctor
                                ? "Thông tin bác sĩ"
                                : "Thông tin bệnh nhân",
                        18,
                        DARK,
                        true
                )
        );

        TextView subtitle = uiText(
                "Thông tin tài khoản",
                11,
                MUTED,
                false
        );

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subParams.topMargin = dp(4);

        heading.addView(
                subtitle,
                subParams
        );

        TextView closeIcon = uiText(
                "×",
                24,
                MUTED,
                false
        );

        closeIcon.setGravity(Gravity.CENTER);

        header.addView(
                closeIcon,
                new LinearLayout.LayoutParams(
                        dp(34),
                        dp(34)
                )
        );

        closeIcon.setOnClickListener(
                v -> dialog.dismiss()
        );

        addDivider(panel);

        // =====================================
        // 11.2. NOI DUNG CHI TIET
        // =====================================

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        panel.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                )
        );

        LinearLayout content = column();

        content.setPadding(
                dp(20),
                dp(18),
                dp(20),
                dp(20)
        );

        scroll.addView(content);

        addSectionTitle(
                content,
                "THÔNG TIN CÁ NHÂN"
        );

        addInfo(
                content,
                "Họ và tên",
                display(profile.getFullName())
        );

        addInfo(
                content,
                "Vai trò",
                isDoctor ? "Bác sĩ" : "Bệnh nhân"
        );

        addInfo(
                content,
                "Số điện thoại",
                display(profile.getPhone())
        );

        // Chi hien thi chuyen mon neu la bac si
        if (isDoctor) {

            addDividerWithMargin(content);

            addSectionTitle(
                    content,
                    "THÔNG TIN CHUYÊN MÔN"
            );

            addInfo(
                    content,
                    "Chuyên khoa",
                    display(profile.getSpecialty())
            );

            addInfo(
                    content,
                    "Khoa / Phòng ban",
                    display(profile.getDepartment())
            );

            addInfo(
                    content,
                    "Phí khám",
                    formatMoney(
                            profile.getConsultationFee()
                    )
            );
        }

        addDividerWithMargin(content);

        // =====================================
        // 11.3. TRANG THAI TAI KHOAN
        // =====================================

        LinearLayout statusRow = row();

        statusRow.setPadding(
                0,
                dp(8),
                0,
                dp(5)
        );

        content.addView(statusRow);

        TextView statusTitle = uiText(
                "Trạng thái tài khoản",
                13,
                MUTED,
                false
        );

        statusRow.addView(
                statusTitle,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView statusBadge = uiText(
                active
                        ? "Hoạt động"
                        : "Tạm ngưng",
                12,
                active ? TEAL : MUTED,
                true
        );

        statusBadge.setGravity(Gravity.CENTER);

        statusBadge.setPadding(
                dp(11),
                dp(7),
                dp(11),
                dp(7)
        );

        statusBadge.setBackground(
                rounded(
                        active
                                ? MINT
                                : 0xFFF0F2F2,
                        active
                                ? 0xFFC8EBDF
                                : BORDER,
                        12
                )
        );

        statusRow.addView(statusBadge);

        // =====================================
        // 11.4. FOOTER
        // =====================================

        addDivider(panel);

        LinearLayout footerRow = row();

        footerRow.setPadding(
                dp(18),
                dp(13),
                dp(18),
                dp(16)
        );

        panel.addView(footerRow);

        // NUT DONG
        TextView closeButton = uiButton(
                "Đóng",
                LIGHT,
                DARK,
                BORDER
        );

        footerRow.addView(
                closeButton,
                new LinearLayout.LayoutParams(
                        0,
                        dp(46),
                        1f
                )
        );

        closeButton.setOnClickListener(
                v -> dialog.dismiss()
        );

        // =====================================
        // 12. NUT SUA BAC SI / BENH NHAN
        // =====================================

        TextView editButton = uiButton(
                isDoctor
                        ? "Chỉnh sửa"
                        : "Sửa hồ sơ",
                TEAL,
                WHITE,
                TEAL
        );

        LinearLayout.LayoutParams editParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(46),
                        1.35f
                );

        editParams.leftMargin = dp(10);

        footerRow.addView(
                editButton,
                editParams
        );

        editButton.setOnClickListener(v -> {

            dialog.dismiss();

            if (isDoctor) {

                // UC22 - SUA BAC SI
                AdminEditDoctorDialog.show(
                        activity,
                        profile,
                        this::loadProfiles
                );

            } else {

                // SUA HO SO BENH NHAN - MOI
                AdminEditPatientDialog.show(
                        activity,
                        profile,
                        this::loadProfiles
                );
            }
        });

        // =====================================
        // 13. HIEN THI POPUP
        // =====================================

        dialog.setContentView(panel);

        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.50f;

            window.setAttributes(params);

            int screenWidth =
                    activity.getResources()
                            .getDisplayMetrics()
                            .widthPixels;

            int screenHeight =
                    activity.getResources()
                            .getDisplayMetrics()
                            .heightPixels;

            int dialogWidth = Math.min(
                    screenWidth - dp(32),
                    dp(430)
            );

            int dialogHeight = Math.min(
                    dp(isDoctor ? 585 : 390),
                    (int) (screenHeight * 0.82f)
            );

            window.setLayout(
                    dialogWidth,
                    dialogHeight
            );

            window.setGravity(Gravity.CENTER);
        }
    }

    // =====================================
    // 14. THEM THONG TIN VAO POPUP
    // =====================================

    private void addInfo(
            LinearLayout parent,
            String label,
            String value
    ) {

        LinearLayout block = column();

        LinearLayout.LayoutParams blockParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        blockParams.topMargin = dp(14);

        parent.addView(
                block,
                blockParams
        );

        TextView labelView = uiText(
                label,
                11,
                MUTED,
                false
        );

        block.addView(labelView);

        TextView valueView = uiText(
                value,
                15,
                DARK,
                true
        );

        LinearLayout.LayoutParams valueParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        valueParams.topMargin = dp(5);

        block.addView(
                valueView,
                valueParams
        );
    }

    private void addSectionTitle(
            LinearLayout parent,
            String title
    ) {

        parent.addView(
                uiText(
                        title,
                        11,
                        TEAL,
                        true
                )
        );
    }

    private void addDividerWithMargin(
            LinearLayout parent
    ) {

        View divider = new View(activity);

        divider.setBackgroundColor(BORDER);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        params.topMargin = dp(17);
        params.bottomMargin = dp(15);

        parent.addView(
                divider,
                params
        );
    }

    private void addDivider(
            LinearLayout parent
    ) {

        View divider = new View(activity);

        divider.setBackgroundColor(BORDER);

        parent.addView(
                divider,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                )
        );
    }

    // =====================================
    // 15. HAM TAO GIAO DIEN
    // =====================================

    private LinearLayout column() {

        LinearLayout view =
                new LinearLayout(activity);

        view.setOrientation(
                LinearLayout.VERTICAL
        );

        return view;
    }

    private LinearLayout row() {

        LinearLayout view =
                new LinearLayout(activity);

        view.setOrientation(
                LinearLayout.HORIZONTAL
        );

        view.setGravity(
                Gravity.CENTER_VERTICAL
        );

        return view;
    }

    private TextView uiText(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(activity);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {

            view.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private TextView uiButton(
            String title,
            int background,
            int textColor,
            int stroke
    ) {

        TextView button = uiText(
                title,
                14,
                textColor,
                true
        );

        button.setGravity(Gravity.CENTER);

        button.setBackground(
                rounded(
                        background,
                        stroke,
                        11
                )
        );

        button.setClickable(true);
        button.setFocusable(true);

        return button;
    }

    private GradientDrawable rounded(
            int background,
            int stroke,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(background);

        drawable.setCornerRadius(
                dp(radius)
        );

        drawable.setStroke(
                dp(1),
                stroke
        );

        return drawable;
    }

    // =====================================
    // 16. XOA CARD CU KHI TAI LAI
    // =====================================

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

        TextView notice = textRes(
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

    private TextView textRes(
            String value,
            int size,
            int colorId,
            boolean bold
    ) {

        TextView view =
                new TextView(activity);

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

    // =====================================
    // 17. DINH DANG SO TIEN
    // =====================================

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

        } catch (NumberFormatException error) {

            return "Chưa cập nhật";
        }
    }

    // =====================================
    // 18. CHUAN HOA TIM KIEM
    // =====================================

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return Normalizer.normalize(
                        value.toLowerCase(
                                new Locale("vi", "VN")
                        ),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .replace("đ", "d")
                .trim();
    }

    private String safe(String value) {

        return value == null
                ? ""
                : value;
    }

    private String display(String value) {

        return value == null
                || value.trim().isEmpty()
                ? "Chưa cập nhật"
                : value.trim();
    }

    private int dp(int value) {

        return Math.round(
                value
                        * activity.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // =====================================
    // 19. KIEM TRA TRANG HIEN TAI
    // =====================================

    private boolean isCurrentPage() {

        return root.getParent() != null
                && root.isAttachedToWindow()
                && !activity.isFinishing()
                && !activity.isDestroyed();
    }
}
