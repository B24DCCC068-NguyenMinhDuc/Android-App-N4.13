package com.carely.hospital;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

public class DoctorActivity extends Activity {

    private ImageView navHomeIcon, navScheduleIcon, navPeopleIcon, navProfileIcon;
    private TextView navHomeLabel, navScheduleLabel, navPeopleLabel, navProfileLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor);

        View registerScheduleButton = findViewById(R.id.registerScheduleButton);
        if (registerScheduleButton != null) {
            registerScheduleButton.setOnClickListener(
                    view -> Toast.makeText(this, "Schedule registered", Toast.LENGTH_SHORT).show()
            );
        }

        View reviewProfileButton = findViewById(R.id.reviewProfileButton);
        if (reviewProfileButton != null) {
            reviewProfileButton.setOnClickListener(
                    view -> Toast.makeText(this, "Profile selected", Toast.LENGTH_SHORT).show()
            );
        }

        View editProfileButton = findViewById(R.id.editProfileButton);
        if (editProfileButton != null) {
            editProfileButton.setOnClickListener(
                    view -> Toast.makeText(this, "Edit profile selected", Toast.LENGTH_SHORT).show()
            );
        }

        View notificationButton = findViewById(R.id.notificationButton);
        if (notificationButton != null) {
            notificationButton.setOnClickListener(
                    view -> Toast.makeText(this, "No new notifications", Toast.LENGTH_SHORT).show()
            );
        }

        View headerInitials = findViewById(R.id.headerInitials);
        if (headerInitials != null) {
            headerInitials.setOnClickListener(
                    view -> Toast.makeText(this, "Doctor Profile clicked", Toast.LENGTH_SHORT).show()
            );
        }

        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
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

    private void selectBottomTab(String tab) {
        boolean isHome = tab.equals("home");
        boolean isSchedule = tab.equals("schedule");
        boolean isPeople = tab.equals("people");
        boolean isProfile = tab.equals("profile");

        int activeColor = getColor(R.color.teal);
        int inactiveColor = getColor(R.color.text_muted);

        if (navHomeIcon != null && navHomeLabel != null) {
            navHomeIcon.setColorFilter(isHome ? activeColor : inactiveColor);
            navHomeLabel.setTextColor(isHome ? activeColor : inactiveColor);
        }
        if (navScheduleIcon != null && navScheduleLabel != null) {
            navScheduleIcon.setColorFilter(isSchedule ? activeColor : inactiveColor);
            navScheduleLabel.setTextColor(isSchedule ? activeColor : inactiveColor);
        }
        if (navPeopleIcon != null && navPeopleLabel != null) {
            navPeopleIcon.setColorFilter(isPeople ? activeColor : inactiveColor);
            navPeopleLabel.setTextColor(isPeople ? activeColor : inactiveColor);
        }
        if (navProfileIcon != null && navProfileLabel != null) {
            navProfileIcon.setColorFilter(isProfile ? activeColor : inactiveColor);
            navProfileLabel.setTextColor(isProfile ? activeColor : inactiveColor);
        }

        if (!isHome) {
            Toast.makeText(this, tab.substring(0, 1).toUpperCase() + tab.substring(1) + " tab selected", Toast.LENGTH_SHORT).show();
        }
    }
}
