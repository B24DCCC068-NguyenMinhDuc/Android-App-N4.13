package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AppointmentRepository;
import com.carely.hospital.data.repository.DoctorRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class PatientBookingController {

    private final Activity activity;
    private final SessionManager sessionManager;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final Runnable onBookingSuccess;

    private List<Profile> availableDoctors = new ArrayList<>();
    private List<Profile> filteredDoctors = new ArrayList<>();
    private final Map<String, List<DoctorSchedule>> doctorSchedulesMap = new HashMap<>();
    private final List<Appointment> doctorBookedAppointments = new ArrayList<>();

    private String selectedDoctorId = null;
    private String selectedDateStr = null;
    private String resolvedPatientId = null;
    private String selectedTimeSlot = "09:00";
    private final String[] ALL_TIME_SLOTS = new String[]{
            "08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "14:00", "14:30", "15:00", "15:30"
    };
    private Calendar selectedCalendar = Calendar.getInstance();

    public PatientBookingController(
            Activity activity,
            SessionManager sessionManager,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            Runnable onBookingSuccess
    ) {
        this.activity = activity;
        this.sessionManager = sessionManager;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.onBookingSuccess = onBookingSuccess;
    }

    public void setPatientId(String patientId) {
        this.resolvedPatientId = patientId;
    }

    public void init() {
        selectedCalendar = Calendar.getInstance();
        selectedCalendar.add(Calendar.DAY_OF_MONTH, 1);
        updateSelectedDateText();

        View btnDatePicker = activity.findViewById(R.id.btnOpenDatePicker);
        if (btnDatePicker != null) {
            btnDatePicker.setOnClickListener(v -> showDatePickerDialog());
        }

        View cardSelectedDate = activity.findViewById(R.id.cardSelectedDate);
        if (cardSelectedDate != null) {
            cardSelectedDate.setOnClickListener(v -> showDatePickerDialog());
        }

        TextView btnConfirm = activity.findViewById(R.id.btnConfirmBooking);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> submitBookingToSupabase());
        }

        bindSpecialtyChipsDynamic();
        bindDoctorSelectionList();
    }

    private String selectedSpecialtyFilter = "all";

    private void bindSpecialtyChipsDynamic() {
        LinearLayout container = activity.findViewById(R.id.containerSpecialtyChips);
        if (container == null) return;
        container.removeAllViews();

        List<String> specialties = new ArrayList<>();
        specialties.add("Tất cả");

        for (Profile doc : availableDoctors) {
            String spec = doc.getDisplaySpecialty();
            if (spec != null && !spec.trim().isEmpty() && !specialties.contains(spec)) {
                specialties.add(spec);
            }
        }

        for (int i = 0; i < specialties.size(); i++) {
            final String spec = specialties.get(i);
            boolean isAll = "Tất cả".equals(spec);
            final String filterValue = isAll ? "all" : spec;
            boolean isSelected = filterValue.equalsIgnoreCase(selectedSpecialtyFilter);

            TextView chip = new TextView(activity);
            chip.setText(spec);
            chip.setTextSize(13f);
            chip.setPadding(36, 20, 36, 20);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.setMargins(16, 0, 0, 0);
            chip.setLayoutParams(lp);

            if (isSelected) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected);
                chip.setTextColor(activity.getColor(R.color.white));
                chip.setTypeface(null, Typeface.BOLD);
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_unselected);
                chip.setTextColor(activity.getColor(R.color.text_muted));
                chip.setTypeface(null, Typeface.NORMAL);
            }

            chip.setOnClickListener(v -> {
                selectedSpecialtyFilter = filterValue;
                applySpecialtyFilter();
                bindSpecialtyChipsDynamic();
            });

            container.addView(chip);
        }
    }

    private void applySpecialtyFilter() {
        filteredDoctors.clear();
        if ("all".equalsIgnoreCase(selectedSpecialtyFilter)) {
            filteredDoctors.addAll(availableDoctors);
        } else {
            for (Profile doc : availableDoctors) {
                if (doc.getDisplaySpecialty().toLowerCase().contains(selectedSpecialtyFilter.toLowerCase())) {
                    filteredDoctors.add(doc);
                }
            }
        }
        if (filteredDoctors.isEmpty()) {
            filteredDoctors.addAll(availableDoctors);
        }
        bindDoctorSelectionList();
    }

    public void updateDoctors(List<Profile> doctors) {
        this.availableDoctors = doctors != null ? new ArrayList<>(doctors) : new ArrayList<>();
        bindSpecialtyChipsDynamic();
        loadDoctorSchedulesForBooking();
    }

    private void loadDoctorSchedulesForBooking() {
        if (availableDoctors.isEmpty()) return;
        doctorSchedulesMap.clear();

        for (Profile doc : availableDoctors) {
            final String docId = doc.getId();
            doctorRepository.getDoctorSchedules(docId).enqueue(new Callback<>() {
                @Override
                public void onResponse(Call<List<DoctorSchedule>> call, Response<List<DoctorSchedule>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        doctorSchedulesMap.put(docId, response.body());
                    } else {
                        doctorSchedulesMap.put(docId, new ArrayList<>());
                    }
                    if (docId.equals(selectedDoctorId)) {
                        updateBookingScheduleNotice();
                    }
                }

                @Override
                public void onFailure(Call<List<DoctorSchedule>> call, Throwable t) {
                    doctorSchedulesMap.put(docId, new ArrayList<>());
                }
            });
        }
        bindDoctorSelectionList();
    }

    private void showDatePickerDialog() {
        int year = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(activity, (view, y, m, d) -> {
            selectedCalendar.set(Calendar.YEAR, y);
            selectedCalendar.set(Calendar.MONTH, m);
            selectedCalendar.set(Calendar.DAY_OF_MONTH, d);
            updateSelectedDateText();
        }, year, month, day);

        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void updateSelectedDateText() {
        SimpleDateFormat sdfFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        selectedDateStr = sdfFormat.format(selectedCalendar.getTime());

        SimpleDateFormat sdfDisplay = new SimpleDateFormat("EEEE, 'Ngày' dd/MM/yyyy", new Locale("vi", "VN"));
        String display = sdfDisplay.format(selectedCalendar.getTime());

        TextView tvFormatted = activity.findViewById(R.id.tvSelectedDateFormatted);
        if (tvFormatted != null) tvFormatted.setText(display);

        updateBookingScheduleNotice();
        loadDoctorBookedAppointments();
        updateBookingSummaryText();
    }

    private void loadDoctorBookedAppointments() {
        if (selectedDoctorId == null) {
            doctorBookedAppointments.clear();
            bindTimeSlotChips();
            return;
        }

        appointmentRepository.getAppointmentsForDoctor(selectedDoctorId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                doctorBookedAppointments.clear();
                if (response.isSuccessful() && response.body() != null) {
                    doctorBookedAppointments.addAll(response.body());
                }
                bindTimeSlotChips();
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                doctorBookedAppointments.clear();
                bindTimeSlotChips();
            }
        });
    }

    private void bindTimeSlotChips() {
        LinearLayout container = activity.findViewById(R.id.containerTimeSlots);
        if (container == null) return;
        container.removeAllViews();

        LinearLayout row = null;
        for (int i = 0; i < ALL_TIME_SLOTS.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(activity);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBaselineAligned(false);
                if (i > 0) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getLayoutParams();
                    lp.topMargin = 16;
                    row.setLayoutParams(lp);
                }
                container.addView(row);
            }

            final String slot = ALL_TIME_SLOTS[i];
            boolean isBooked = isSlotBooked(slot);
            boolean isSelected = slot.equals(selectedTimeSlot);

            TextView tvSlot = new TextView(activity);
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    0, 100, 1f);
            if (i % 4 != 0) itemLp.setMargins(16, 0, 0, 0);
            tvSlot.setLayoutParams(itemLp);
            tvSlot.setGravity(Gravity.CENTER);
            tvSlot.setTextSize(12f);

            if (isBooked) {
                tvSlot.setText(slot + "\n(Đã đặt)");
                tvSlot.setBackgroundResource(R.drawable.bg_chip_unselected);
                tvSlot.setTextColor(activity.getColor(R.color.text_muted));
                tvSlot.setAlpha(0.5f);
                tvSlot.setClickable(false);
            } else {
                tvSlot.setText(slot);
                tvSlot.setBackgroundResource(isSelected ? R.drawable.bg_chip_mint_selected : R.drawable.bg_chip_unselected);
                tvSlot.setTextColor(activity.getColor(isSelected ? R.color.teal : R.color.text_primary));
                tvSlot.setTypeface(null, isSelected ? Typeface.BOLD : Typeface.NORMAL);
                tvSlot.setAlpha(1.0f);
                tvSlot.setClickable(true);
                tvSlot.setOnClickListener(v -> {
                    selectedTimeSlot = slot;
                    bindTimeSlotChips();
                    updateBookingSummaryText();
                });
            }

            if (row != null) row.addView(tvSlot);
        }
    }

    private boolean isSlotBooked(String slot) {
        if (selectedDateStr == null || doctorBookedAppointments.isEmpty()) return false;
        for (Appointment appt : doctorBookedAppointments) {
            if ("cancelled".equalsIgnoreCase(appt.getStatus())) continue;
            String apptDate = appt.getAppointmentDate();
            if (apptDate != null && apptDate.contains(selectedDateStr)) {
                String timePart = appt.getDisplayTime();
                if (timePart != null && timePart.contains(slot)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void updateBookingScheduleNotice() {
        TextView tvStatus = activity.findViewById(R.id.tvSelectedDateStatus);
        if (tvStatus == null) return;

        if (selectedDoctorId == null) {
            tvStatus.setText("Vui lòng chọn bác sĩ để kiểm tra lịch trực");
            tvStatus.setTextColor(activity.getColor(R.color.text_muted));
            return;
        }

        int dayOfWeek = selectedCalendar.get(Calendar.DAY_OF_WEEK);
        int dbDayOfWeek = (dayOfWeek == Calendar.SUNDAY) ? 0 : (dayOfWeek - Calendar.MONDAY + 1);

        List<DoctorSchedule> schedules = doctorSchedulesMap.get(selectedDoctorId);
        boolean hasSchedule = false;

        if (schedules != null) {
            for (DoctorSchedule s : schedules) {
                if (s.getDayOfWeek() == dbDayOfWeek && Boolean.TRUE.equals(s.getAvailable())) {
                    hasSchedule = true;
                    break;
                }
            }
        }

        if (hasSchedule) {
            tvStatus.setText("✓ Bác sĩ có lịch trực vào ngày này");
            tvStatus.setTextColor(activity.getColor(R.color.teal));
        } else {
            tvStatus.setText("⚠️ Bác sĩ chưa đăng ký lịch trực ngày này");
            tvStatus.setTextColor(activity.getColor(R.color.amber));
        }
    }

    private void bindDoctorSelectionList() {
        LinearLayout container = activity.findViewById(R.id.containerDoctorCards);
        if (container == null) return;
        container.removeAllViews();

        List<Profile> docsToRender = filteredDoctors.isEmpty() ? availableDoctors : filteredDoctors;

        if (docsToRender.isEmpty()) {
            Profile defaultDoc = new Profile();
            defaultDoc.setId("doc-default");
            defaultDoc.setFullName("BS. Maya Chen");
            defaultDoc.setRole("doctor");
            defaultDoc.setSpecialty("Khoa Nội tổng quát");
            defaultDoc.setDepartment("Phòng 302");
            docsToRender.add(defaultDoc);
        }

        if (selectedDoctorId == null && !docsToRender.isEmpty()) {
            selectedDoctorId = docsToRender.get(0).getId();
        }

        for (Profile doc : docsToRender) {
            container.addView(createDoctorCardView(doc));
        }

        loadDoctorBookedAppointments();
        updateBookingSummaryText();
    }

    private View createDoctorCardView(Profile doc) {
        boolean isSelected = doc.getId().equals(selectedDoctorId);

        LinearLayout card = new LinearLayout(activity);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(32, 28, 32, 28);
        card.setBackgroundResource(isSelected ? R.drawable.bg_doctor_selected : R.drawable.bg_doctor_unselected);

        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) card.getLayoutParams();
        lp.topMargin = 16;
        card.setLayoutParams(lp);

        TextView tvAvatar = new TextView(activity);
        tvAvatar.setLayoutParams(new LinearLayout.LayoutParams(88, 88));
        tvAvatar.setBackgroundResource(R.drawable.bg_avatar);
        tvAvatar.setGravity(Gravity.CENTER);
        tvAvatar.setText(PatientProfileController.getInitials(doc.getFullName()));
        tvAvatar.setTextColor(activity.getColor(R.color.teal_dark));
        tvAvatar.setTypeface(null, Typeface.BOLD);

        LinearLayout info = new LinearLayout(activity);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(24, 0, 0, 0);

        TextView tvName = new TextView(activity);
        tvName.setText(doc.getFullName());
        tvName.setTextSize(15f);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(activity.getColor(R.color.text_primary));

        TextView tvDept = new TextView(activity);
        String specInfo = doc.getDisplaySpecialty();
        if (doc.getDepartment() != null && !doc.getDepartment().trim().isEmpty()) {
            specInfo += " · " + doc.getDepartment();
        }
        tvDept.setText(specInfo);
        tvDept.setTextSize(12f);
        tvDept.setTextColor(activity.getColor(R.color.text_muted));

        info.addView(tvName);
        info.addView(tvDept);

        ImageView ivCheck = new ImageView(activity);
        ivCheck.setLayoutParams(new LinearLayout.LayoutParams(48, 48));
        ivCheck.setImageResource(isSelected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);

        card.addView(tvAvatar);
        card.addView(info);
        card.addView(ivCheck);

        card.setOnClickListener(v -> {
            selectedDoctorId = doc.getId();
            bindDoctorSelectionList();
            updateBookingScheduleNotice();
        });

        return card;
    }

    private void updateBookingSummaryText() {
        TextView tvSummary = activity.findViewById(R.id.tvBookingSummary);
        if (tvSummary == null) return;

        String docName = "Bác sĩ";
        for (Profile p : availableDoctors) {
            if (p.getId().equals(selectedDoctorId)) {
                docName = p.getFullName();
                break;
            }
        }

        String dateFormatted = selectedDateStr != null ? selectedDateStr : "";
        tvSummary.setText(dateFormatted + " · " + selectedTimeSlot + " · " + docName);
    }

    private void submitBookingToSupabase() {
        String patientId = resolvedPatientId != null ? resolvedPatientId : sessionManager.getUserId();
        if (patientId == null || patientId.isEmpty()) {
            toast("Vui lòng đăng nhập để đặt lịch");
            return;
        }

        if (selectedDoctorId == null) {
            toast("Vui lòng chọn bác sĩ khám");
            return;
        }

        EditText etSymptoms = activity.findViewById(R.id.etSymptoms);
        String symptoms = etSymptoms != null ? etSymptoms.getText().toString().trim() : "";

        String fullIsoDateTime = selectedDateStr + "T" + selectedTimeSlot + ":00+07:00";

        Appointment newAppt = new Appointment();
        newAppt.setPatientId(patientId);
        newAppt.setDoctorId(selectedDoctorId);
        newAppt.setAppointmentDate(fullIsoDateTime);
        newAppt.setStatus("pending");
        newAppt.setReason(symptoms.isEmpty() ? "Đặt lịch khám tổng quát" : symptoms);

        appointmentRepository.createAppointment(newAppt).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful()) {
                    toast("🎉 Đặt lịch khám thành công!");
                    if (etSymptoms != null) etSymptoms.setText("");
                    if (onBookingSuccess != null) onBookingSuccess.run();
                } else {
                    toast("Không thể đặt lịch: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                toast("Lỗi đặt lịch: " + t.getMessage());
            }
        });
    }

    private void toast(String msg) {
        Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show();
    }
}
