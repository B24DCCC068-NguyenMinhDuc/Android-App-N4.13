
package com.carely.hospital;

import android.app.Activity;
import com.carely.hospital.data.model.Profile;

public final class AdminEditDoctorDialog {

    private AdminEditDoctorDialog() {
    }

    public static void show(
            Activity activity,
            Profile doctor,
            Runnable onSuccess
    ) {
        AdminStaffPersonForm.editDoctor(
                activity,
                doctor,
                onSuccess
        );
    }
}
