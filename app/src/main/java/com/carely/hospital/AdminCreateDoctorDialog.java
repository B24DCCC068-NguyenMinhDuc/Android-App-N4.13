
package com.carely.hospital;

import android.app.Activity;

public final class AdminCreateDoctorDialog {

    private AdminCreateDoctorDialog() {
    }

    public static void show(
            Activity activity,
            Runnable onSuccess
    ) {
        AdminStaffPersonForm.createDoctor(
                activity,
                onSuccess
        );
    }
}
