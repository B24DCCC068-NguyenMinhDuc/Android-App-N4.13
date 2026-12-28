package com.carely.hospital;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AuthRepository;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminActivity extends BaseActivity {

    private static final int TEAL = 0xFF0D9488;

    private FrameLayout adminContent;
    private AuthRepository authRepository;

    private int selectedTab = 0;
    private boolean showingRevenue = false;
    private boolean showingDepartments = false;

    // 5 NUT DIEU HUONG ADMIN
    private final int[] navIds = {
            R.id.navHome,
            R.id.navSchedule,
            R.id.navAdminAppointments,
            R.id.navPeople,
            R.id.navProfile
    };

    private final int[] iconIds = {
            R.id.navHomeIcon,
            R.id.navScheduleIcon,
            R.id.navAdminAppointmentsIcon,
            R.id.navPeopleIcon,
            R.id.navProfileIcon
    };

    private final int[] labelIds = {
            R.id.navHomeLabel,
            R.id.navScheduleLabel,
            R.id.navAdminAppointmentsLabel,
            R.id.navPeopleLabel,
          R.id.navProfileLabel
    };

    // ====================================
    // 1. KHOI TAO ADMIN
    // ====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!sessionManager.restoreSession()
                || !sessionManager.hasSavedSession()) {
            redirectToLogin();
            return;
        }

        authRepository = new AuthRepository();

        setContentView(R.layout.activity_admin);

        adminContent = findViewById(
                R.id.adminContent
        );

        // Avatar Admin
        updateHeaderAvatar();

        // Avatar Admin
        TextView avatar = findViewById(
                R.id.headerInitials
        );

        if (avatar != null) {

            String initials = sessionManager.getInitials();

            if (initials != null &&
                    !initials.trim().isEmpty()) {
                avatar.setText(initials);
            }

            avatar.setOnClickListener(
                    v -> showTab(4)
            );
        }

        // Nut thong bao (dong bo voi cai dat thong bao trang Ca nhan)
        View notification = findViewById(
                R.id.notificationButton
        );

        if (notification != null) {

            notification.setOnClickListener(v -> {
                boolean en = AdminProfileUi.isEnglish(this);
                String summary = AdminProfileUi.getNotificationSummary(
                        this,
                        sessionManager.getEmail()
                );
                String message = (en
                        ? "No new notifications.\n\n"
                        : "Chưa có thông báo mới.\n\n") + summary;

                AlertDialog dialog = new AlertDialog.Builder(this)
                        .setTitle(en ? "Notification status" : "Trạng thái thông báo")
                        .setMessage(message)
                        .setNegativeButton(en ? "Close" : "Đóng", null)
                        .setPositiveButton(
                                en ? "Settings" : "Cài đặt",
                                (d, which) -> AdminProfileUi.openNotificationSettings(
                                        this,
                                        adminContent
                                )
                        )
                        .create();
                dialog.show();

                if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(TEAL);
                }
                if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.GRAY);
                }
            });
        }

        // Gan su kien 5 tab
        for (int i = 0; i < navIds.length; i++) {

            final int position = i;
            View nav = findViewById(navIds[i]);

            if (nav != null) {

                nav.setOnClickListener(
                        v -> showTab(position)
                );
            }
        }

        int firstTab = savedInstanceState == null
                ? 0
                : savedInstanceState.getInt(
                "selected_tab",
                0
        );

        if (savedInstanceState != null &&
                savedInstanceState.getBoolean(
                        "showing_revenue", false
                )) {

            showRevenue();

        } else if (savedInstanceState != null &&
                savedInstanceState.getBoolean(
                        "showing_departments", false
                )) {

            showDepartments();

        } else {

            showTab(firstTab);
        }

        // Cap nhat lai thong tin ten/chu viet tat tu Supabase o nen
        refreshAdminProfile(null);
    }

    // ====================================
    // 2. LUU TRANG THAI
    // ====================================

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(
                "selected_tab",
                selectedTab
        );

        outState.putBoolean(
                "showing_revenue",
                showingRevenue
        );

        outState.putBoolean(
                "showing_departments",
                showingDepartments
        );
    }

    // ====================================
    // 3. CHUYEN CAC TAB ADMIN
    // ====================================

    private void showTab(int tab) {

        if (tab < 0 || tab >= navIds.length) {
            return;
        }

        selectedTab = tab;
        showingRevenue = false;
        showingDepartments = false;

        adminContent.removeAllViews();

        if (tab == 0) {

            // 01 - DASHBOARD TONG QUAN
            getLayoutInflater().inflate(
                    R.layout.content_admin,
                    adminContent,
                    true
            );

            View dashboardRoot =
                    adminContent.getChildAt(0);

            TextView report =
                    adminContent.findViewById(
                            R.id.adminReportLink
                    );

            if (report != null) {

                report.setOnClickListener(
                        v -> showRevenue()
                );
            }

            // Lay thong ke that tu Supabase
            loadOverviewStats(dashboardRoot);

        } else if (tab == 1) {

            // 02 - QUAN LY LICH TRUC
            getLayoutInflater().inflate(
                    R.layout.content_admin_duty,
                    adminContent,
                    true
            );

            AdminDutyUi.bind(
                    this,
                    adminContent
            );

        } else if (tab == 2) {

            // 03 - QUAN LY LICH HEN
            getLayoutInflater().inflate(
                    R.layout.content_admin_appointments,
                    adminContent,
                    true
            );

            AdminAppointmentsUi.bind(
                    this,
                    adminContent
            );

        } else if (tab == 3) {

            // 04 - QUAN LY NHAN SU
            getLayoutInflater().inflate(
                    R.layout.content_admin_staff,
                    adminContent,
                    true
            );

            AdminStaffUi.bind(
                    this,
                    adminContent,
                    () -> showDepartments()
            );

        } else if (tab == 4) {

            // 05 - TRANG CA NHAN
            getLayoutInflater().inflate(
                    R.layout.content_admin_profile,
                    adminContent,
                    true
            );

            View profileRoot =
                    adminContent.getChildCount() > 0
                            ? adminContent.getChildAt(0)
                            : adminContent;

            AdminProfileUi.bind(
                    this,
                    profileRoot,
                    sessionManager.getFullName(),
                    sessionManager.getEmail(),
                    this::handleLogout
            );

            if (isBlank(sessionManager.getFullName())) {
                refreshAdminProfile(profileRoot);
            }
        }

        updateNavigationColor();
    }

    // ====================================
    // 4. UC19 - THONG KE TONG QUAN
    // ====================================

    private void loadOverviewStats(
            View dashboardRoot
    ) {

        if (dashboardRoot == null) {
            return;
        }

        // Hien thi trang thai dang tai
        AdminOverviewUi.showLoading(dashboardRoot);

        String columns =
                "active_doctors," +
                        "total_patients," +
                        "today_appointments," +
                        "all_time_revenue";

        SupabaseClient.getInstance()
                .getApi()
                .getAdminOverviewStats(columns)
                .enqueue(
                        new Callback<List<AdminOverviewStats>>() {

                            @Override
                            public void onResponse(
                                    Call<List<AdminOverviewStats>> call,
                                    Response<List<AdminOverviewStats>> response
                            ) {

                                if (!isCurrentDashboard(
                                        dashboardRoot
                                )) {
                                    return;
                                }

                                if (response.code() == 401) {
                                    handleSessionExpired();
                                    return;
                                }

                                if (response.isSuccessful()
                                        && response.body() != null
                                        && !response.body().isEmpty()) {

                                    AdminOverviewStats stats =
                                            response.body().get(0);

                                    // Dua du lieu that len giao dien
                                    AdminOverviewUi.showData(
                                            dashboardRoot,
                                            stats
                                    );

                                } else {

                                    AdminOverviewUi.showError(
                                            dashboardRoot
                                    );

                                    if (response.isSuccessful()) {

                                        showToast(
                                                "Chưa có dữ liệu thống kê"
                                        );

                                    } else {

                                        showToast(
                                                "Lỗi tải thống kê (HTTP "
                                                        + response.code() + ")"
                                        );
                                    }
                                }
                            }

                            @Override
                            public void onFailure(
                                    Call<List<AdminOverviewStats>> call,
                                    Throwable error
                            ) {

                                if (!isCurrentDashboard(
                                        dashboardRoot
                                )) {
                                    return;
                                }

                                AdminOverviewUi.showError(
                                        dashboardRoot
                                );

                                showToast(
                                        "Không thể kết nối để tải thống kê"
                                );
                            }
                        });
    }

    // ====================================
    // 5. DONG BO HO SO ADMIN
    // ====================================

    private void refreshAdminProfile(
            View targetProfileRoot
    ) {

        String userId = sessionManager.getUserId();

        if (isBlank(userId) || authRepository == null) {
            return;
        }

        authRepository.getMyProfile(userId)
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (response.code() == 401) {
                            handleSessionExpired();
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null
                                || response.body().isEmpty()) {
                            return;
                        }

                        sessionManager.saveProfile(
                                response.body().get(0)
                        );

                        updateHeaderAvatar();

                        if (selectedTab == 4
                                && !showingRevenue
                                && !showingDepartments
                                && adminContent != null
                                && adminContent.getChildCount() > 0) {

                            View currentRoot =
                                    targetProfileRoot != null
                                            && adminContent.getChildAt(0) == targetProfileRoot
                                            ? targetProfileRoot
                                            : adminContent.getChildAt(0);

                            AdminProfileUi.updateProfile(
                                    currentRoot,
                                    sessionManager.getFullName(),
                                    sessionManager.getEmail()
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {
                        // Giu du lieu hien thi tu SessionManager neu tam mat mang
                    }
                });
    }

    private void updateHeaderAvatar() {

        TextView avatar = findViewById(
                R.id.headerInitials
        );

        if (avatar == null) {
            return;
        }

        String initials = sessionManager.getInitials();

        if (isBlank(initials)) {
            initials = buildInitials(
                    sessionManager.getFullName()
            );
        }

        avatar.setText(initials);
    }

    private String buildInitials(String name) {

        if (isBlank(name)) {
            return "AD";
        }

        String[] parts = name.trim().split("\\s+");

        if (parts.length == 1) {
            return parts[0]
                    .substring(0, Math.min(2, parts[0].length()))
                    .toUpperCase(Locale.ROOT);
        }

        return (parts[0].substring(0, 1)
                + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
    }

    // ====================================
    // 6. KIEM TRA DASHBOARD HIEN TAI
    // ====================================

    private boolean isCurrentDashboard(
            View root
    ) {

        return adminContent != null
                && adminContent.getChildCount() > 0
                && adminContent.getChildAt(0) == root
                && selectedTab == 0
                && !showingRevenue
                && !showingDepartments
                && !isFinishing()
                && !isDestroyed();
    }

    // ====================================
    // 7. TRANG VIEN PHI VA DOANH THU
    // ====================================

    private void showRevenue() {

        showingRevenue = true;
        showingDepartments = false;
        selectedTab = 0;

        adminContent.removeAllViews();

        getLayoutInflater().inflate(
                R.layout.content_admin_revenue,
                adminContent,
                true
            );

        // Giu nguyen chuc nang doanh thu
        AdminRevenueUi.bind(
                this,
                adminContent,
                () -> showTab(0)
        );

        // MOI: NUT MO UC24
        View openInvoices =
                adminContent.findViewById(
                        R.id.openAdminInvoices
                );

        if (openInvoices != null) {

            openInvoices.setOnClickListener(
                    this::openAdminInvoices
            );
        }

        updateNavigationColor();
    }

    // ====================================
    // 8. UC24 - QUAN LY HOA DON VIEN PHI
    // ====================================

    public void openAdminInvoices(View view) {

        Intent intent = new Intent(
                this,
                AdminInvoicesActivity.class
        );

        startActivity(intent);
    }

    // ====================================
    // 9. TRANG KHOA / PHONG BAN
    // ====================================

    private void showDepartments() {

        selectedTab = 3;
        showingRevenue = false;
        showingDepartments = true;

        adminContent.removeAllViews();

        getLayoutInflater().inflate(
                R.layout.content_admin_departments,
                adminContent,
                true
        );

        AdminDepartmentsUi.bind(
                this,
                adminContent,
                () -> showTab(3)
        );

        updateNavigationColor();
    }

    // ====================================
    // 10. DANG XUAT & HET PHIEN
    // ====================================

    private void handleLogout() {
        sessionManager.clearSession();
        logout();
    }

    private void handleSessionExpired() {
        sessionManager.clearSession();
        showToast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
        redirectToLogin();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(
                this,
                LoginActivity.class
        );
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );
        startActivity(intent);
        finish();
    }

    // ====================================
    // 11. CAP NHAT MAU TAB
    // DANG XUAT
    // ====================================

    private void setupProfileLogout(View root) {

        if (root instanceof TextView) {

            TextView textView = (TextView) root;
            CharSequence content = textView.getText();

            if (content != null &&
                    content.toString()
                            .trim()
                            .equalsIgnoreCase("Đăng xuất")) {

                textView.setOnClickListener(
                        v -> logout()
                );

                if (textView.getParent() instanceof View) {

                    View parent =
                            (View) textView.getParent();

                    if (parent != adminContent) {

                        parent.setOnClickListener(
                                v -> logout()
                        );
                    }
                }
            }
        }

        if (root instanceof ViewGroup) {

            ViewGroup group = (ViewGroup) root;

            for (int i = 0;
                 i < group.getChildCount();
                 i++) {

                setupProfileLogout(
                        group.getChildAt(i)
                );
            }
        }
    }

    // ====================================
    // MAU THANH DIEU HUONG
    // ====================================

    private void updateNavigationColor() {

        for (int i = 0; i < navIds.length; i++) {

            boolean active =
                    i == selectedTab;

            int color = getColor(
                    active
                            ? R.color.teal
                            : R.color.text_muted
            );

            ImageView icon =
                    findViewById(iconIds[i]);

            TextView label =
                    findViewById(labelIds[i]);

            if (icon != null) {

                icon.setColorFilter(color);
            }

            if (label != null) {

                label.setTextColor(color);

                label.setTypeface(
                        null,
                        active
                                ? Typeface.BOLD
                                : Typeface.NORMAL
                );
            }
        }
    }

    // ====================================
    // 12. NUT BACK
    // ====================================

    @Override
    public void onBackPressed() {

        if (showingRevenue) {

            showTab(0);

        } else if (showingDepartments) {

            showTab(3);

        } else if (selectedTab != 0) {

            showTab(0);

        } else {

            super.onBackPressed();
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}