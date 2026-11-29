package com.carely.hospital;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;

/**
 * Base Activity providing shared session management, role-based navigation,
 * logout, and bottom navigation bar setup across screens.
 */
public abstract class BaseActivity extends Activity {

    protected SessionManager sessionManager;

    private ImageView navHomeIcon, navScheduleIcon, navPeopleIcon, navProfileIcon;
    private TextView navHomeLabel, navScheduleLabel, navPeopleLabel, navProfileLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
    }

    protected void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    /**
     * Navigate to the dashboard corresponding to the user's role
     * and finish the current activity.
     */
    protected void navigateToRoleScreen(String role) {
        String normalizedRole = role != null ? role.trim().toLowerCase() : "patient";
        Intent intent;
        switch (normalizedRole) {
            case "admin":
                intent = new Intent(this, AdminActivity.class);
                break;
            case "doctor":
                intent = new Intent(this, DoctorActivity.class);
                break;
            case "patient":
            default:
                intent = new Intent(this, PatientActivity.class);
                break;
        }
        startActivity(intent);
        finish();
    }

    /** Clear the current session and return to LoginActivity. */
    protected void logout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** Bind and wire the shared 4-tab bottom navigation bar if present in the layout. */
    protected void setupBottomNavigation() {
        navHomeIcon = findViewById(R.id.navHomeIcon);
        navScheduleIcon = findViewById(R.id.navScheduleIcon);
        navPeopleIcon = findViewById(R.id.navPeopleIcon);
        navProfileIcon = findViewById(R.id.navProfileIcon);

        navHomeLabel = findViewById(R.id.navHomeLabel);
        navScheduleLabel = findViewById(R.id.navScheduleLabel);
        navPeopleLabel = findViewById(R.id.navPeopleLabel);
        navProfileLabel = findViewById(R.id.navProfileLabel);

        View navHome = findViewById(R.id.navHome);
        View navSchedule = findViewById(R.id.navSchedule);
        View navPeople = findViewById(R.id.navPeople);
        View navProfile = findViewById(R.id.navProfile);

        if (navHome != null) navHome.setOnClickListener(v -> selectBottomTab("home"));
        if (navSchedule != null) navSchedule.setOnClickListener(v -> selectBottomTab("schedule"));
        if (navPeople != null) navPeople.setOnClickListener(v -> selectBottomTab("people"));
        if (navProfile != null) navProfile.setOnClickListener(v -> selectBottomTab("profile"));
    }

    protected void selectBottomTab(String tab) {
        boolean isHome = "home".equals(tab);
        boolean isSchedule = "schedule".equals(tab);
        boolean isPeople = "people".equals(tab);
        boolean isProfile = "profile".equals(tab);

        int activeColor = getColor(R.color.teal);
        int inactiveColor = getColor(R.color.text_muted);

        applyTabColor(navHomeIcon, navHomeLabel, isHome ? activeColor : inactiveColor);
        applyTabColor(navScheduleIcon, navScheduleLabel, isSchedule ? activeColor : inactiveColor);
        applyTabColor(navPeopleIcon, navPeopleLabel, isPeople ? activeColor : inactiveColor);
        applyTabColor(navProfileIcon, navProfileLabel, isProfile ? activeColor : inactiveColor);

        onBottomTabSelected(tab);
    }

    protected void onBottomTabSelected(String tab) {
        if (!"home".equals(tab)) {
            showToast(tab.substring(0, 1).toUpperCase() + tab.substring(1) + " tab selected");
        }
    }

    private void applyTabColor(ImageView icon, TextView label, int color) {
        if (icon != null && label != null) {
            icon.setColorFilter(color);
            label.setTextColor(color);
        }
    }
}
