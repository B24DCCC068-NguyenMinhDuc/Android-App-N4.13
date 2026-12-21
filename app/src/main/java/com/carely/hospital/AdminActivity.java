package com.carely.hospital;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AdminActivity extends BaseActivity {

    private FrameLayout adminContent;

    private int selectedTab = 0;
    private boolean showingRevenue = false;

    // CAC MUC DIEU HUONG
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

        // Anh dai dien Admin
        TextView avatar = findViewById(
                R.id.headerInitials
        );

        if (avatar != null) {

            String initials =
                    sessionManager.getInitials();

            if (initials != null
                    && !initials.trim().isEmpty()) {

                avatar.setText(initials);
            }

            avatar.setOnClickListener(
                    v -> showTab(4)
            );
        }

        // Nut thong bao
        View notification =
                findViewById(R.id.notificationButton);

        if (notification != null) {
            notification.setOnClickListener(
                    v -> showToast(
                            "Chưa có thông báo mới"
                    )
            );
        }

        // Dieu huong 5 tab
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

        showTab(firstTab);
    }

    @Override
    protected void onSaveInstanceState(
            Bundle outState) {

        super.onSaveInstanceState(outState);

        outState.putInt(
                "selected_tab",
                selectedTab
        );
    }

    // ===================================
    // CHUYEN CAC TAB ADMIN
    // ===================================

    private void showTab(int tab) {

        selectedTab = tab;
        showingRevenue = false;

        adminContent.removeAllViews();

        if (tab == 0) {

            // 01 - TONG QUAN
            getLayoutInflater().inflate(
                    R.layout.content_admin,
                    adminContent,
                    true
            );

            TextView report =
                    adminContent.findViewById(
                            R.id.adminReportLink
                    );

            if (report != null) {
                report.setOnClickListener(
                        v -> showRevenue()
                );
            }

        } else if (tab == 1) {

            // 05 - QUAN LY LICH TRUC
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

            // 06 - QUAN LY LICH HEN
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

            // 02 - QUAN LY NHAN SU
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

            // 04 - CA NHAN
            showTemporaryPage(
                    "Cá nhân",
                    "Thông tin và cài đặt tài khoản quản trị viên."
            );
        }

        updateNavigationColor();
    }

    // ===================================
    // 03 - VIEN PHI VA DOANH THU
    // ===================================

    private void showRevenue() {

        showingRevenue = true;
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

    // ===================================
    // 08 - KHOA VA PHONG BAN
    // ===================================

    private void showDepartments() {

        selectedTab = 3;
        showingRevenue = false;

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

    // ===================================
    // GIAO DIEN TAM
    // ===================================

    private void showTemporaryPage(
            String title,
            String subtitle) {

        LinearLayout wrapper =
                new LinearLayout(this);

        wrapper.setOrientation(
                LinearLayout.VERTICAL
        );

        wrapper.setPadding(
                dp(20), dp(24),
                dp(20), dp(24)
        );

        // Tieu de
        TextView heading = new TextView(this);

        heading.setText(title);
        heading.setTextSize(23);

        heading.setTextColor(
                getColor(R.color.text_primary)
        );

        heading.setTypeface(
                null,
                Typeface.BOLD
        );

        wrapper.addView(heading);

        // Mo ta
        TextView description =
                new TextView(this);

        description.setText(subtitle);
        description.setTextSize(14);

        description.setTextColor(
                getColor(R.color.text_muted)
        );

        description.setPadding(
                0, dp(8), 0, 0
        );

        wrapper.addView(description);

        // Ghi chu
        TextView note = new TextView(this);

        note.setText(
                "Màn hình đang được phát triển theo bản Figma."
        );

        note.setTextSize(13);

        note.setTextColor(
                getColor(R.color.teal)
        );

        note.setPadding(
                0, dp(24), 0, 0
        );

        wrapper.addView(note);

        // Dang xuat tai trang Ca nhan
        if (selectedTab == 4) {

            TextView logoutButton =
                    new TextView(this);

            logoutButton.setText("Đăng xuất");

            logoutButton.setTextColor(
                    getColor(R.color.white)
            );

            logoutButton.setTextSize(16);

            logoutButton.setGravity(
                    Gravity.CENTER
            );

            logoutButton.setBackgroundResource(
                    R.drawable.bg_logout_button
            );

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(48)
                    );

            params.topMargin = dp(24);

            wrapper.addView(
                    logoutButton,
                    params
            );

            logoutButton.setOnClickListener(
                    v -> logout()
            );
        }

        adminContent.addView(wrapper);
    }

    // ===================================
    // CAP NHAT MAU THANH DIEU HUONG
    // ===================================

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

    // ===================================
    // NUT BACK CUA DIEN THOAI
    // ===================================

    @Override
    public void onBackPressed() {

        if (showingRevenue) {
            showTab(0);
        } else {
            super.onBackPressed();
        }
    }

    // ===================================
    // DOI DP THANH PIXEL
    // ===================================

    private int dp(float value) {

        return (int) (
                value
                        * getResources()
                        .getDisplayMetrics().density
                        + 0.5f
        );
    }
}
