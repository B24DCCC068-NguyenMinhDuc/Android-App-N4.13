
package com.carely.hospital;

import android.app.Activity;
import com.carely.hospital.data.model.Profile;

public final class AdminEditPatientDialog {

    private AdminEditPatientDialog() {
    }

    public static void show(
            Activity activity,
            Profile patient,
            Runnable onSuccess
    ) {
        AdminStaffPersonForm.editPatient(
                activity,
                patient,
                onSuccess
        );
    }
}
