package com.carely.hospital;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.carely.hospital.data.api.SupabaseClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminActivity extends BaseActivity {

    private FrameLayout adminContent;

    private int selectedTab = 0;
    private boolean showingRevenue = false;
    private boolean showingDepartments = false;

    // 5 NUT DIEU HUONG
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_admin);

        adminContent = findViewById(R.id.adminContent);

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

        // Nut thong bao
        View notification = findViewById(
                R.id.notificationButton
        );

        if (notification != null) {
            notification.setOnClickListener(
                    v -> showToast("Chưa có thông báo mới")
            );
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
                "selected_tab", 0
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
    }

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
    // CHUYEN GIAO DIEN ADMIN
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

            // Nut xem bao cao doanh thu
            TextView report = adminContent.findViewById(
                    R.id.adminReportLink
            );

            if (report != null) {
                report.setOnClickListener(
                        v -> showRevenue()
                );
            }

            // MOI: Lay thong ke that tu Supabase
            loadOverviewStats(dashboardRoot);

        } else if (tab == 1) {

            // 02 - LICH TRUC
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

            // 03 - LICH HEN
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

            // 04 - NHAN SU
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

            // 05 - CA NHAN
            getLayoutInflater().inflate(
                    R.layout.content_admin_profile,
                    adminContent,
                    true
            );

            setupProfileLogout(adminContent);
        }

        updateNavigationColor();
    }

    // ====================================
    // UC19 - LAY THONG KE SUPABASE
    // ====================================

    private void loadOverviewStats(View dashboardRoot) {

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

                                // Khong cap nhat neu da chuyen tab
                                if (!isCurrentDashboard(dashboardRoot)) {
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
                                    Throwable t
                            ) {

                                if (!isCurrentDashboard(dashboardRoot)) {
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

    // Kiem tra dashboard cu con hien khong
    private boolean isCurrentDashboard(View root) {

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
    // TRANG DOANH THU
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

        AdminRevenueUi.bind(
                this,
                adminContent,
                () -> showTab(0)
        );

        updateNavigationColor();
    }

    // ====================================
    // TRANG KHOA / PHONG BAN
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

            boolean active = i == selectedTab;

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
    // NUT BACK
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
}
