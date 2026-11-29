package com.carely.hospital;

import android.os.Bundle;
import android.view.View;

public class DoctorActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor);

        View registerScheduleButton = findViewById(R.id.registerScheduleButton);
        if (registerScheduleButton != null) {
            registerScheduleButton.setOnClickListener(
                    view -> showToast("Schedule registered")
            );
        }

        View reviewProfileButton = findViewById(R.id.reviewProfileButton);
        if (reviewProfileButton != null) {
            reviewProfileButton.setOnClickListener(
                    view -> showToast("Profile selected")
            );
        }

        View editProfileButton = findViewById(R.id.editProfileButton);
        if (editProfileButton != null) {
            editProfileButton.setOnClickListener(
                    view -> showToast("Edit profile selected")
            );
        }

        View notificationButton = findViewById(R.id.notificationButton);
        if (notificationButton != null) {
            notificationButton.setOnClickListener(
                    view -> showToast("No new notifications")
            );
        }

        View headerInitials = findViewById(R.id.headerInitials);
        if (headerInitials != null) {
            headerInitials.setOnClickListener(
                    view -> showToast("Doctor Profile clicked")
            );
        }

        setupBottomNavigation();
    }
}
