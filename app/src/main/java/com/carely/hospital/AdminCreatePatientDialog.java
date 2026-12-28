
package com.carely.hospital;

import android.app.Activity;

public final class AdminCreatePatientDialog {

    private AdminCreatePatientDialog() {
    }

    public static void show(
            Activity activity,
            Runnable onSuccess
    ) {
        AdminStaffPersonForm.createPatient(
                activity,
                onSuccess
        );
    }
}
