package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.model.DoctorSchedule;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class DoctorScheduleController {

    /** Báo cho màn hình biết phòng khám của bác sĩ (lấy từ room_number trong lịch trực). */
    public interface OnRoomResolvedListener {
        void onRoomResolved(String room);
    }

    private final Activity activity;
    private final SessionManager sessionManager;
    private final DoctorApiHelper apiHelper;
    private String defaultRoom;
    private OnRoomResolvedListener roomListener;

    private final List<DoctorSchedule> doctorSchedules = new ArrayList<>();
    private Calendar currentWeekStart;
    private int selectedDayIndex = 0;

    public DoctorScheduleController(Activity activity, SessionManager sessionManager, DoctorApiHelper apiHelper, String defaultRoom) {
        this.activity = activity;
        this.sessionManager = sessionManager;
        this.apiHelper = apiHelper;
        this.defaultRoom = defaultRoom;
    }

    /** Danh sách lịch trực đã tải từ Supabase (bản sao, chỉ để đọc). */
    public List<DoctorSchedule> getSchedules() {
        return new ArrayList<>(doctorSchedules);
    }

    public void setOnRoomResolvedListener(OnRoomResolvedListener listener) {
        this.roomListener = listener;
    }

    /** Lấy room_number đầu tiên có giá trị trong danh sách lịch trực. */
    private void resolveRoomFromSchedules() {
        for (DoctorSchedule s : doctorSchedules) {
            String r = s.getRoomNumber();
            if (r != null && !r.trim().isEmpty()) {
                defaultRoom = r.trim();
                if (roomListener != null) roomListener.onRoomResolved(defaultRoom);
                return;
            }
        }
    }

    public void init() {
        Calendar today = Calendar.getInstance();
        int dayOfWeek = today.get(Calendar.DAY_OF_WEEK);
        selectedDayIndex = (dayOfWeek == Calendar.SUNDAY) ? 6 : (dayOfWeek - Calendar.MONDAY);

        currentWeekStart = (Calendar) today.clone();
        currentWeekStart.add(Calendar.DAY_OF_MONTH, -selectedDayIndex);

        View btnPrevWeek = activity.findViewById(R.id.btnPrevWeek);
        View btnNextWeek = activity.findViewById(R.id.btnNextWeek);
        Button btnSubmitShift = activity.findViewById(R.id.btnSubmitShiftSchedule);

        if (btnPrevWeek != null) {
            btnPrevWeek.setOnClickListener(v -> {
                currentWeekStart.add(Calendar.DAY_OF_MONTH, -7);
                renderWeekCalendar();
            });
        }
        if (btnNextWeek != null) {
            btnNextWeek.setOnClickListener(v -> {
                currentWeekStart.add(Calendar.DAY_OF_MONTH, 7);
                renderWeekCalendar();
            });
        }

        int[] dayIds = {R.id.dayMon, R.id.dayTue, R.id.dayWed, R.id.dayThu, R.id.dayFri, R.id.daySat, R.id.daySun};
        for (int i = 0; i < dayIds.length; i++) {
            final int idx = i;
            View dayView = activity.findViewById(dayIds[i]);
            if (dayView != null) {
                dayView.setOnClickListener(v -> {
                    selectedDayIndex = idx;
                    renderWeekCalendar();
                });
            }
        }

        if (btnSubmitShift != null) {
            btnSubmitShift.setOnClickListener(v -> showRegisterShiftDialog());
        }

        renderWeekCalendar();
    }

    public void loadFromSupabase() {
        String doctorId = sessionManager.getUserId();
        if (doctorId == null || doctorId.isEmpty()) {
            doctorSchedules.clear();
            renderWeekCalendar();
            return;
        }

        apiHelper.service().getSchedules(
                DoctorApiHelper.SUPABASE_ANON_KEY,
                apiHelper.authHeader(),
                "eq." + doctorId,
                "*",
                "day_of_week.asc"
        ).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<DoctorSchedule>> call, Response<List<DoctorSchedule>> response) {
                doctorSchedules.clear();
                if (response.isSuccessful() && response.body() != null) {
                    doctorSchedules.addAll(response.body());
                    resolveRoomFromSchedules();
                } else if (!response.isSuccessful()) {
                    Toast.makeText(activity, "Lỗi tải lịch trực (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
                renderWeekCalendar();
            }

            @Override
            public void onFailure(Call<List<DoctorSchedule>> call, Throwable t) {
                doctorSchedules.clear();
                renderWeekCalendar();
            }
        });
    }

    private void showRegisterShiftDialog() {
        String doctorId = sessionManager.getUserId();
        if (doctorId == null || doctorId.isEmpty()) {
            Toast.makeText(activity, "Vui lòng đăng nhập tài khoản bác sĩ trước", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(56, 36, 56, 16);

        TextView tvDayLabel = new TextView(activity);
        tvDayLabel.setText("Chọn ngày trực trong tuần:");
        tvDayLabel.setTextColor(activity.getColor(R.color.text_primary));
        tvDayLabel.setTypeface(null, Typeface.BOLD);
        container.addView(tvDayLabel);

        Spinner spDay = new Spinner(activity);
        List<String> dayOptions = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) currentWeekStart.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            dayOptions.add(getVietnameseDayOfWeek(d.get(Calendar.DAY_OF_WEEK)) + ", "
                    + d.get(Calendar.DAY_OF_MONTH) + "/" + (d.get(Calendar.MONTH) + 1) + "/" + d.get(Calendar.YEAR));
        }
        spDay.setAdapter(new ArrayAdapter<>(activity, android.R.layout.simple_spinner_dropdown_item, dayOptions));
        spDay.setSelection(selectedDayIndex);
        container.addView(spDay);

        TextView tvShiftLabel = new TextView(activity);
        tvShiftLabel.setText("Chọn khung giờ ca trực:");
        tvShiftLabel.setTextColor(activity.getColor(R.color.text_primary));
        tvShiftLabel.setTypeface(null, Typeface.BOLD);
        tvShiftLabel.setPadding(0, 28, 0, 0);
        container.addView(tvShiftLabel);

        Spinner spShift = new Spinner(activity);
        String[] shiftOptions = {
                "Ca sáng (08:00 - 16:00)",
                "Ca chiều (16:00 - 22:00)",
                "Ca tối (22:00 - 06:00)"
        };
        spShift.setAdapter(new ArrayAdapter<>(activity, android.R.layout.simple_spinner_dropdown_item, shiftOptions));
        container.addView(spShift);

        TextView tvRoomLabel = new TextView(activity);
        tvRoomLabel.setText("Phòng khám:");
        tvRoomLabel.setTextColor(activity.getColor(R.color.text_primary));
        tvRoomLabel.setTypeface(null, Typeface.BOLD);
        tvRoomLabel.setPadding(0, 28, 0, 0);
        container.addView(tvRoomLabel);

        EditText edtRoom = new EditText(activity);
        edtRoom.setHint("Ví dụ: Phòng 302");
        // Không điền sẵn chữ "Chưa xếp phòng" vào ô nhập
        if (defaultRoom != null && !defaultRoom.startsWith("Chưa")) edtRoom.setText(defaultRoom);
        container.addView(edtRoom);

        new AlertDialog.Builder(activity)
                .setTitle("Đăng ký ca trực mới")
                .setView(container)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Gửi đăng ký", (dialog, which) -> {
                    int chosenDayIdx = spDay.getSelectedItemPosition();
                    int chosenShiftIdx = spShift.getSelectedItemPosition();
                    String room = edtRoom.getText().toString().trim();
                    if (room.isEmpty()) {
                        Toast.makeText(activity, "Vui lòng nhập phòng khám", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String startTime = "08:00:00";
                    String endTime = "16:00:00";
                    if (chosenShiftIdx == 1) {
                        startTime = "16:00:00";
                        endTime = "22:00:00";
                    } else if (chosenShiftIdx == 2) {
                        startTime = "22:00:00";
                        endTime = "06:00:00";
                    }

                    int dbDayOfWeek = (chosenDayIdx == 6) ? 0 : (chosenDayIdx + 1);
                    submitScheduleToSupabase(doctorId, dbDayOfWeek, startTime, endTime, room, chosenDayIdx);
                })
                .show();
    }

    private void submitScheduleToSupabase(String doctorId, int dayOfWeek, String startTime, String endTime, String room, int dayIdxToSelect) {
        Map<String, Object> body = new HashMap<>();
        body.put("doctor_id", doctorId);
        body.put("day_of_week", dayOfWeek);
        body.put("start_time", startTime);
        body.put("end_time", endTime);
        body.put("room_number", room);
        body.put("is_available", false);

        apiHelper.service().createSchedule(DoctorApiHelper.SUPABASE_ANON_KEY, apiHelper.authHeader(), body)
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<List<DoctorSchedule>> call, Response<List<DoctorSchedule>> response) {
                        if (response.isSuccessful()) {
                            selectedDayIndex = dayIdxToSelect;
                            Toast.makeText(activity, "Đã gửi đăng ký ca trực chờ Admin xác nhận!", Toast.LENGTH_SHORT).show();
                            loadFromSupabase();
                        } else {
                            Toast.makeText(activity, "Lỗi gửi đăng ký (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<DoctorSchedule>> call, Throwable t) {
                        Toast.makeText(activity, "Lỗi kết nối máy chủ:" + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void renderWeekCalendar() {
        if (currentWeekStart == null) return;

        Calendar today = Calendar.getInstance();
        Calendar selectedCal = (Calendar) currentWeekStart.clone();
        selectedCal.add(Calendar.DAY_OF_MONTH, selectedDayIndex);

        boolean isToday = selectedCal.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && selectedCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR);

        TextView tvMonthYear = activity.findViewById(R.id.tvCurrentMonthYear);
        if (tvMonthYear != null) {
            tvMonthYear.setText("Tháng " + (selectedCal.get(Calendar.MONTH) + 1) + ", " + selectedCal.get(Calendar.YEAR));
        }

        TextView tvShiftBadge = activity.findViewById(R.id.tvWeeklyShiftBadge);
        if (tvShiftBadge != null) {
            tvShiftBadge.setText(doctorSchedules.size() + " ca tuần này");
        }

        int[] dayIds = {R.id.dayMon, R.id.dayTue, R.id.dayWed, R.id.dayThu, R.id.dayFri, R.id.daySat, R.id.daySun};
        for (int i = 0; i < dayIds.length; i++) {
            LinearLayout dayBox = activity.findViewById(dayIds[i]);
            if (dayBox == null || dayBox.getChildCount() < 2) continue;

            Calendar dayCal = (Calendar) currentWeekStart.clone();
            dayCal.add(Calendar.DAY_OF_MONTH, i);

            TextView tvDow = (TextView) dayBox.getChildAt(0);
            TextView tvDom = (TextView) dayBox.getChildAt(1);
            tvDom.setText(String.valueOf(dayCal.get(Calendar.DAY_OF_MONTH)));

            boolean isSelected = (i == selectedDayIndex);
            dayBox.setBackgroundResource(isSelected ? R.drawable.bg_button : R.drawable.bg_card);
            tvDow.setTextColor(activity.getColor(isSelected ? R.color.mint : R.color.text_muted));
            tvDom.setTextColor(activity.getColor(isSelected ? R.color.white : R.color.text_primary));
        }

        TextView tvShiftHeaderEyebrow = activity.findViewById(R.id.tvShiftHeaderEyebrow);
        if (tvShiftHeaderEyebrow != null) {
            tvShiftHeaderEyebrow.setText(isToday
                    ? "CA TRỰC HÔM NAY"
                    : "CA TRỰC NGÀY " + selectedCal.get(Calendar.DAY_OF_MONTH) + "/" + (selectedCal.get(Calendar.MONTH) + 1));
        }

        TextView tvShiftStatus = activity.findViewById(R.id.tvShiftConfirmStatus);
        TextView tvShiftTitle = activity.findViewById(R.id.tvTodayShiftTitle);
        TextView tvShiftDept = activity.findViewById(R.id.tvTodayShiftDept);

        int expectedDbDow = (selectedDayIndex == 6) ? 0 : (selectedDayIndex + 1);
        DoctorSchedule matched = null;
        for (DoctorSchedule s : doctorSchedules) {
            if (s.getDayOfWeek() == expectedDbDow) {
                matched = s;
                break;
            }
        }

        if (matched != null) {
            boolean approved = Boolean.TRUE.equals(matched.getAvailable());
            if (tvShiftStatus != null) {
                tvShiftStatus.setText(approved ? "Đã xác nhận" : "Đang chờ xác nhận");
                tvShiftStatus.setTextColor(activity.getColor(approved ? R.color.teal_dark : R.color.text_muted));
            }
            if (tvShiftTitle != null) {
                String room = !matched.getRoomNumber().isEmpty() ? matched.getRoomNumber() : defaultRoom;
                tvShiftTitle.setText("Ca trực: " + matched.getTimeRange() + " · " + room);
            }
            if (tvShiftDept != null) {
                tvShiftDept.setText(approved
                        ? "Admin đã phê duyệt lịch trực"
                        : "Đã gửi yêu cầu lên hệ thống · Chờ Admin duyệt");
            }
        } else {
            if (tvShiftStatus != null) {
                tvShiftStatus.setText("Trống lịch");
                tvShiftStatus.setTextColor(activity.getColor(R.color.text_muted));
            }
            if (tvShiftTitle != null) tvShiftTitle.setText("Chưa có ca trực ngày này");
            if (tvShiftDept != null) tvShiftDept.setText("Bấm nút bên dưới để đăng ký ca trực");
        }
    }

    public static String getVietnameseDayOfWeek(int calendarDay) {
        switch (calendarDay) {
            case Calendar.MONDAY: return "Thứ Hai";
            case Calendar.TUESDAY: return "Thứ Ba";
            case Calendar.WEDNESDAY: return "Thứ Tư";
            case Calendar.THURSDAY: return "Thứ Năm";
            case Calendar.FRIDAY: return "Thứ Sáu";
            case Calendar.SATURDAY: return "Thứ Bảy";
            default: return "Chủ Nhật";
        }
    }
}