
package com.carely.hospital;

import java.math.BigDecimal;

public class AdminOverviewStats {

    private Long active_doctors;
    private Long total_patients;
    private Long today_appointments;
    private BigDecimal all_time_revenue;

    public long getActiveDoctors() {
        return active_doctors == null
                ? 0 : active_doctors;
    }

    public long getTotalPatients() {
        return total_patients == null
                ? 0 : total_patients;
    }

    public long getTodayAppointments() {
        return today_appointments == null
                ? 0 : today_appointments;
    }

    public BigDecimal getAllTimeRevenue() {
        return all_time_revenue == null
                ? BigDecimal.ZERO : all_time_revenue;
    }
}
