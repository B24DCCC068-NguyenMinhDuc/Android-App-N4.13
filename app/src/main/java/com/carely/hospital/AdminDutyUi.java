
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Profile;
import com.google.gson.JsonObject;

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

public final class AdminDutyUi {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF172033;
    private static final int MUTED = 0xFF718096;
    private static final int WHITE = Color.WHITE;
    private static final int SOFT = 0xFFF1F8F6;
    private static final int BORDER = 0xFFE3ECE9;
    private static final int RED = 0xFFE45D65;

    private final Activity activity;
    private final View root;

    private final List<DoctorSchedule> schedules =
            new ArrayList<>();

    private final Map<String, Profile> doctors =
            new HashMap<>();

    private final TextView[] dayViews =
            new TextView[7];

    private final Calendar monday =
            Calendar.getInstance();

    private TextView dayTab;
    private TextView weekTab;
    private TextView selectedDate;
    private TextView monthTitle;
    private TextView assignedCount;

    private LinearLayout scheduleContainer;

    private int selectedIndex = 0;
    private int requestVersion = 0;

    private boolean weekMode = false;
    private boolean loaded = false;
    private boolean saving = false;

    private AdminDutyUi(
            Activity activity,
            View root
    ) {
        this.activity = activity;
        this.root = root;
    }

    // ==========================================
    // 1. KHOI TAO MAN HINH
    // ==========================================

    public static void bind(
            Activity activity,
            View root
    ) {

        AdminDutyUi ui =
                new AdminDutyUi(activity, root);

        ui.setup();
        ui.loadSchedules();
        ui.loadDoctors();
    }

    private void setup() {

        int[] dayIds = {
                R.id.dutyDay24,
                R.id.dutyDay25,
                R.id.dutyDay26,
                R.id.dutyDay27,
                R.id.dutyDay28,
                R.id.dutyDay29,
                R.id.dutyDay30
        };

        for (int i = 0; i < 7; i++) {
            dayViews[i] = root.findViewById(dayIds[i]);
        }

        dayTab = root.findViewById(
                R.id.dutyTabDay
        );

        weekTab = root.findViewById(
                R.id.dutyTabWeek
        );

        selectedDate = root.findViewById(
                R.id.dutySelectedDate
        );

        assignedCount = root.findViewById(
                R.id.dutyAssignedCount
        );

        monthTitle = findText(
                root,
                "Tháng 6, 2024"
        );

        TextView subtitle = findText(
                root,
                "Duyệt yêu cầu và điều phối ca trực"
        );

        if (subtitle != null) {
            subtitle.setText(
                    "Theo dõi và điều phối ca trực bác sĩ"
            );
        }

        // Khoi tao tuan hien tai
        Calendar today = Calendar.getInstance();

        int offset =
                (today.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        monday.setTimeInMillis(
                today.getTimeInMillis()
        );

        monday.add(
                Calendar.DAY_OF_MONTH,
                -offset
        );

        selectedIndex = offset;

        // An cac card mau Figma
        hide(R.id.dutyPendingMaya);
        hide(R.id.dutyPendingAlex);
        hide(R.id.dutyAssignedAlex);
        hide(R.id.dutyAssignedEmma);
        hide(R.id.dutyEmptyMessage);

        TextView pendingTitle = findText(
                root,
                "Yêu cầu đăng ký trực (Chờ duyệt)"
        );

        if (pendingTitle != null) {
            pendingTitle.setVisibility(View.GONE);
        }

        // Tao container hien thi lich Supabase
        View oldCard = root.findViewById(
                R.id.dutyAssignedAlex
        );

        if (oldCard != null
                && oldCard.getParent()
                instanceof LinearLayout) {

            LinearLayout parent =
                    (LinearLayout) oldCard.getParent();

            scheduleContainer =
                    new LinearLayout(activity);

            scheduleContainer.setOrientation(
                    LinearLayout.VERTICAL
            );

            int position = parent.indexOfChild(oldCard);

            parent.addView(
                    scheduleContainer,
                    position,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );
        }

        // Chon thu trong tuan
        for (int i = 0; i < dayViews.length; i++) {

            final int index = i;

            if (dayViews[i] != null) {

                dayViews[i].setOnClickListener(v -> {

                    selectedIndex = index;
                    weekMode = false;

                    refresh();
                });
            }
        }

        // Che do theo ngay
        if (dayTab != null) {

            dayTab.setOnClickListener(v -> {

                weekMode = false;
                refresh();
            });
        }

        // Che do theo tuan
        if (weekTab != null) {

            weekTab.setOnClickListener(v -> {

                weekMode = true;
                refresh();
            });
        }

        // Chon ngay / tuan khac
        if (monthTitle != null) {

            monthTitle.setOnClickListener(
                    v -> chooseCalendarDate()
            );
        }

        if (selectedDate != null) {

            selectedDate.setOnClickListener(
                    v -> chooseCalendarDate()
            );
        }

        refresh();
    }

    // ==========================================
    // 2. CHON NGAY HOAC TUAN
    // ==========================================

    private void chooseCalendarDate() {

        Calendar current = calendarAt(selectedIndex);

        new DatePickerDialog(
                activity,
                (picker, year, month, day) -> {

                    Calendar selected =
                            Calendar.getInstance();

                    selected.set(
                            year,
                            month,
                            day
                    );

                    int offset =
                            (selected.get(Calendar.DAY_OF_WEEK)
                                    + 5) % 7;

                    monday.setTimeInMillis(
                            selected.getTimeInMillis()
                    );

                    monday.add(
                            Calendar.DAY_OF_MONTH,
                            -offset
                    );

                    selectedIndex = offset;

                    refresh();
                },
                current.get(Calendar.YEAR),
                current.get(Calendar.MONTH),
                current.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    // ==========================================
    // 3. TAI LICH TRUC TU SUPABASE
    // ==========================================

    private void loadSchedules() {

        final int request = ++requestVersion;

        loaded = false;

        showMessage(
                "Đang tải lịch trực từ Supabase..."
        );

        if (assignedCount != null) {
            assignedCount.setText("Đang tải...");
        }

        SupabaseClient.getInstance()
                .getApi()
                .getAdminSchedulesForDay(
                        "gte.0",
                        "*",
                        "day_of_week.asc,start_time.asc"
                )
                .enqueue(
                        new Callback<List<DoctorSchedule>>() {

                            @Override
                            public void onResponse(
                                    Call<List<DoctorSchedule>> call,
                                    Response<List<DoctorSchedule>> response
                            ) {

                                if (!isActive(request)) {
                                    return;
                                }

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    showMessage(
                                            "Không tải được lịch trực. HTTP "
                                                    + response.code()
                                    );

                                    if (assignedCount != null) {
                                        assignedCount.setText("—");
                                    }

                                    return;
                                }

                                schedules.clear();

                                for (DoctorSchedule item : response.body()) {

                                    if (item != null) {
                                        schedules.add(item);
                                    }
                                }

                                loaded = true;
                                refresh();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<DoctorSchedule>> call,
                                    Throwable error
                            ) {

                                if (!isActive(request)) {
                                    return;
                                }

                                showMessage(
                                        "Không kết nối được Supabase. "
                                                + "Kiểm tra Internet và mở lại trang."
                                );

                                if (assignedCount != null) {
                                    assignedCount.setText("—");
                                }
                            }
                        });
    }

    // ==========================================
    // 4. TAI THONG TIN BAC SI
    // ==========================================

    private void loadDoctors() {

        final int request = requestVersion;

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(
                        "id,full_name,specialty,department"
                )
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (!isActive(request)
                                || !response.isSuccessful()
                                || response.body() == null) {
                            return;
                        }

                        doctors.clear();

                        for (Profile profile : response.body()) {

                            if (profile != null
                                    && profile.getId() != null) {

                                doctors.put(
                                        profile.getId(),
                                        profile
                                );
                            }
                        }

                        if (loaded) {
                            renderSchedules();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {
                        // Van hien thi lich neu chua lay duoc ten
                    }
                });
    }

    // ==========================================
    // 5. CAP NHAT THANH NGAY / TUAN
    // ==========================================

    private void refresh() {

        Calendar current = calendarAt(selectedIndex);

        if (monthTitle != null) {

            SimpleDateFormat formatter =
                    new SimpleDateFormat(
                            "'Tháng' M, yyyy",
                            new Locale("vi", "VN")
                    );

            monthTitle.setText(
                    formatter.format(current.getTime()) + " ▾"
            );
        }

        for (int i = 0; i < 7; i++) {

            TextView view = dayViews[i];

            if (view == null) {
                continue;
            }

            Calendar date = calendarAt(i);

            String dayLabel =
                    i == 6 ? "CN" : "T" + (i + 2);

            view.setText(
                    dayLabel + "\n"
                            + date.get(Calendar.DAY_OF_MONTH)
            );

            boolean selected =
                    !weekMode && selectedIndex == i;

            view.setBackgroundResource(
                    selected
                            ? R.drawable.bg_button
                            : R.drawable.bg_chip_unselected
            );

            view.setTextColor(
                    selected ? WHITE : DARK
            );

            view.setTypeface(
                    null,
                    selected
                            ? Typeface.BOLD
                            : Typeface.NORMAL
            );
        }

        updateTab(dayTab, !weekMode);
        updateTab(weekTab, weekMode);

        if (selectedDate != null) {

            if (weekMode) {

                SimpleDateFormat shortFormat =
                        new SimpleDateFormat(
                                "dd/MM",
                                Locale.ROOT
                        );

                selectedDate.setText(
                        shortFormat.format(
                                calendarAt(0).getTime()
                        )
                                + " – "
                                + shortFormat.format(
                                calendarAt(6).getTime()
                        )
                                + " ▾"
                );

            } else {

                SimpleDateFormat formatter =
                        new SimpleDateFormat(
                                "dd/MM/yyyy",
                                Locale.ROOT
                        );

                selectedDate.setText(
                        formatter.format(current.getTime())
                                + " ▾"
                );
            }
        }

        renderSchedules();
    }

    private Calendar calendarAt(int index) {

        Calendar date =
                (Calendar) monday.clone();

        date.add(
                Calendar.DAY_OF_MONTH,
                index
        );

        return date;
    }

    private void updateTab(
            TextView tab,
            boolean selected
    ) {

        if (tab == null) {
            return;
        }

        if (selected) {

            tab.setBackgroundResource(
                    R.drawable.bg_admin_tab_white
            );

        } else {

            tab.setBackgroundColor(
                    Color.TRANSPARENT
            );
        }

        tab.setTextColor(
                selected ? TEAL : MUTED
        );

        tab.setTypeface(
                null,
                selected
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );
    }

    // ==========================================
    // 6. HIEN THI LICH THEO NGAY / TUAN
    // ==========================================

    private void renderSchedules() {

        if (!loaded || scheduleContainer == null) {
            return;
        }

        scheduleContainer.removeAllViews();

        int total = 0;

        if (weekMode) {

            // Nhom cac ca truc theo tung ngay
            for (int index = 0; index < 7; index++) {

                Calendar date = calendarAt(index);

                int dayOfWeek =
                        date.get(Calendar.DAY_OF_WEEK) - 1;

                List<DoctorSchedule> group =
                        schedulesForDay(dayOfWeek);

                if (group.isEmpty()) {
                    continue;
                }

                addDayHeader(
                        index,
                        group.size()
                );

                for (DoctorSchedule schedule : group) {

                    scheduleContainer.addView(
                            createCard(schedule)
                    );

                    total++;
                }
            }

        } else {

            int dayOfWeek =
                    calendarAt(selectedIndex)
                            .get(Calendar.DAY_OF_WEEK) - 1;

            List<DoctorSchedule> group =
                    schedulesForDay(dayOfWeek);

            for (DoctorSchedule schedule : group) {

                scheduleContainer.addView(
                        createCard(schedule)
                );

                total++;
            }
        }

        if (assignedCount != null) {

            assignedCount.setText(
                    total + " ca"
            );
        }

        if (total == 0) {

            showMessage(
                    weekMode
                            ? "Tuần này chưa có ca trực."
                            : "Ngày này chưa có ca trực."
            );
        }
    }

    private List<DoctorSchedule> schedulesForDay(
            int dayOfWeek
    ) {

        List<DoctorSchedule> result =
                new ArrayList<>();

        for (DoctorSchedule schedule : schedules) {

            if (schedule.getDayOfWeek() == dayOfWeek) {
                result.add(schedule);
            }
        }

        result.sort((a, b) -> {

            String first = a.getStartTime() == null
                    ? ""
                    : a.getStartTime();

            String second = b.getStartTime() == null
                    ? ""
                    : b.getStartTime();

            return first.compareTo(second);
        });

        return result;
    }

    // ==========================================
    // 7. TIEU DE NGAY TRONG CHE DO THEO TUAN
    // ==========================================

    private void addDayHeader(
            int index,
            int count
    ) {

        Calendar date = calendarAt(index);

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "dd/MM",
                        Locale.ROOT
                );

        String title = weekdayLabel(
                date.get(Calendar.DAY_OF_WEEK) - 1
        );

        LinearLayout header =
                new LinearLayout(activity);

        header.setOrientation(
                LinearLayout.HORIZONTAL
        );

        header.setGravity(
                Gravity.CENTER_VERTICAL
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(36)
                );

        params.topMargin = dp(12);

        scheduleContainer.addView(header, params);

        TextView name = text(
                title + " · "
                        + formatter.format(date.getTime()),
                14,
                DARK,
                true
        );

        header.addView(
                name,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        header.addView(
                text(count + " ca", 12, TEAL, true)
        );

        // Nhan vao ten ngay de xem rieng ngay do
        header.setOnClickListener(v -> {

            selectedIndex = index;
            weekMode = false;

            refresh();
        });
    }

    // ==========================================
    // 8. CARD CA TRUC
    // ==========================================

    private View createCard(
            DoctorSchedule schedule
    ) {

        LinearLayout card =
                new LinearLayout(activity);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                dp(14),
                dp(14),
                dp(14),
                dp(14)
        );

        card.setBackground(
                rounded(WHITE, BORDER, 14)
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.topMargin = dp(9);

        card.setLayoutParams(cardParams);

        // ======================================
        // 8.1. LAY TEN BAC SI
        // ======================================

        Profile doctor =
                doctors.get(schedule.getDoctorId());

        if (doctor == null) {
            doctor = schedule.getDoctor();
        }

        String rawName = doctor != null
                ? doctor.getFullName()
                : shortId(schedule.getDoctorId());

        // SUA LOI BS. BS.
        String doctorName =
                formatDoctorName(rawName);

        boolean available =
                !Boolean.FALSE.equals(
                        schedule.getAvailable()
                );

        LinearLayout top =
                new LinearLayout(activity);

        top.setOrientation(
                LinearLayout.HORIZONTAL
        );

        top.setGravity(
                Gravity.CENTER_VERTICAL
        );

        top.addView(
                text(
                        doctorName,
                        14,
                        DARK,
                        true
                ),
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        // ======================================
        // 8.2. TRANG THAI CA TRUC
        // ======================================

        TextView status = text(
                available
                        ? "Đang hoạt động"
                        : "Đã khóa",
                11,
                available ? TEAL : RED,
                true
        );

        status.setPadding(
                dp(8),
                dp(5),
                dp(8),
                dp(5)
        );

        status.setBackground(
                rounded(
                        available
                                ? 0xFFE0F7EF
                                : 0xFFFFEEEE,
                        available
                                ? 0xFFE0F7EF
                                : 0xFFFFEEEE,
                        10
                )
        );

        top.addView(status);

        card.addView(top);

        // ======================================
        // 8.3. CHUYEN KHOA BAC SI
        // ======================================

        if (doctor != null) {

            String specialty =
                    doctor.getDisplaySpecialty();

            if (specialty != null
                    && !specialty.trim().isEmpty()) {

                addText(
                        card,
                        specialty,
                        12,
                        MUTED,
                        false,
                        7
                );
            }
        }

        // ======================================
        // 8.4. GIO VA PHONG TRUC
        // ======================================

        String room =
                formatRoom(schedule.getRoomNumber());

        addText(
                card,
                "◷  " + schedule.getTimeRange()
                        + "  ·  " + room,
                12,
                MUTED,
                false,
                9
        );

        // ======================================
        // 8.5. NUT THAO TAC
        // ======================================

        LinearLayout actions =
                new LinearLayout(activity);

        actions.setOrientation(
                LinearLayout.HORIZONTAL
        );

        LinearLayout.LayoutParams actionsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(42)
                );

        actionsParams.topMargin = dp(14);

        card.addView(actions, actionsParams);

        TextView edit = text(
                "Sửa ca trực",
                13,
                TEAL,
                true
        );

        edit.setGravity(Gravity.CENTER);

        edit.setBackground(
                rounded(SOFT, SOFT, 10)
        );

        LinearLayout.LayoutParams editParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1f
                );

        editParams.rightMargin = dp(8);

        actions.addView(edit, editParams);

        TextView toggle = text(
                available
                        ? "Ngừng nhận lịch"
                        : "Mở lại ca",
                12,
                available ? RED : TEAL,
                true
        );

        toggle.setGravity(Gravity.CENTER);

        toggle.setBackground(
                rounded(
                        available
                                ? 0xFFFFEEEE
                                : SOFT,
                        available
                                ? 0xFFFFEEEE
                                : SOFT,
                        10
                )
        );

        actions.addView(
                toggle,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1f
                )
        );

        edit.setOnClickListener(
                v -> showEditDialog(schedule)
        );

        toggle.setOnClickListener(
                v -> confirmToggle(schedule)
        );

        return card;
    }

    // ==========================================
    // 9. CHUAN HOA TEN BAC SI
    // ==========================================

    private String formatDoctorName(
            String rawName
    ) {

        if (rawName == null
                || rawName.trim().isEmpty()) {

            return "Chưa cập nhật bác sĩ";
        }

        String name = rawName.trim();

        // Xoa tat ca tien to BS. va Bac si bi lap
        // VD: BS. BS. Alex Rivera
        name = name.replaceFirst(
                "(?iu)^(?:(?:BS\\.?|Bác\\s+sĩ)\\s*)+",
                ""
        ).trim();

        if (name.isEmpty()) {
            return "Chưa cập nhật bác sĩ";
        }

        return "BS. " + name;
    }

    // ==========================================
    // 10. CHUAN HOA TEN PHONG
    // ==========================================

    private String cleanRoom(
            String rawRoom
    ) {

        if (rawRoom == null) {
            return "";
        }

        String room = rawRoom.trim();

        // Xoa cac tien to Phong / P. bi lap
        // VD: Phong Phong 105
        room = room.replaceFirst(
                "(?iu)^(?:(?:Phòng|P\\.)\\s*)+",
                ""
        ).trim();

        return room;
    }

    private String formatRoom(
            String rawRoom
    ) {

        String room = cleanRoom(rawRoom);

        if (room.isEmpty()) {
            return "Chưa phân phòng";
        }

        return "Phòng " + room;
    }

    // ==========================================
    // 11. POPUP SUA CA TRUC
    // ==========================================

    private void showEditDialog(
            DoctorSchedule schedule
    ) {

        if (saving) {

            toast("Đang lưu thay đổi khác.");
            return;
        }

        LinearLayout form =
                new LinearLayout(activity);

        form.setOrientation(
                LinearLayout.VERTICAL
        );

        form.setPadding(
                dp(20),
                dp(10),
                dp(20),
                dp(12)
        );

        addText(
                form,
                "Chỉnh sửa giờ và phòng trực",
                13,
                MUTED,
                false,
                0
        );

        // Gio bat dau
        addText(
                form,
                "Giờ bắt đầu",
                14,
                DARK,
                true,
                18
        );

        TextView startButton = timeField(
                displayTime(schedule.getStartTime())
        );

        addField(form, startButton);

        // Gio ket thuc
        addText(
                form,
                "Giờ kết thúc",
                14,
                DARK,
                true,
                15
        );

        TextView endButton = timeField(
                displayTime(schedule.getEndTime())
        );

        addField(form, endButton);

        // Phong truc
        addText(
                form,
                "Phòng trực",
                14,
                DARK,
                true,
                15
        );

        EditText roomInput =
                new EditText(activity);

        // Chi hien thi ma phong, khong lap chu Phong
        roomInput.setText(
                cleanRoom(schedule.getRoomNumber())
        );

        roomInput.setHint("Ví dụ: 302");

        roomInput.setSingleLine(true);
        roomInput.setTextSize(14);
        roomInput.setTextColor(DARK);

        roomInput.setInputType(
                InputType.TYPE_CLASS_TEXT
        );

        roomInput.setPadding(
                dp(12),
                0,
                dp(12),
                0
        );

        roomInput.setBackground(
                rounded(SOFT, BORDER, 10)
        );

        addField(form, roomInput);

        addText(
                form,
                "Lịch trực lặp lại theo thứ trong tuần. "
                        + "Thay đổi sẽ áp dụng cho các tuần sau.",
                12,
                MUTED,
                false,
                16
        );

        startButton.setOnClickListener(
                v -> chooseTime(startButton)
        );

        endButton.setOnClickListener(
                v -> chooseTime(endButton)
        );

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setTitle("Sửa ca trực")
                        .setView(form)
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Lưu", null)
                        .create();

        dialog.setOnShowListener(ignored -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String start = startButton
                        .getText()
                        .toString()
                        .trim();

                String end = endButton
                        .getText()
                        .toString()
                        .trim();

                String room = cleanRoom(
                        roomInput.getText().toString()
                );

                String error = validateSchedule(
                        schedule,
                        start,
                        end,
                        room
                );

                if (error != null) {

                    toast(error);
                    return;
                }

                JsonObject body = new JsonObject();

                body.addProperty(
                        "start_time",
                        start + ":00"
                );

                body.addProperty(
                        "end_time",
                        end + ":00"
                );

                // Luu so phong chuan hoa
                body.addProperty(
                        "room_number",
                        room
                );

                saveSchedule(
                        schedule.getId(),
                        body,
                        dialog
                );
            });
        });

        dialog.show();
    }

    private void chooseTime(
            TextView field
    ) {

        int minutes = toMinutes(
                field.getText().toString()
        );

        if (minutes < 0) {
            minutes = 8 * 60;
        }

        new TimePickerDialog(
                activity,
                (picker, hour, minute) -> {

                    field.setText(
                            String.format(
                                    Locale.ROOT,
                                    "%02d:%02d",
                                    hour,
                                    minute
                            )
                    );
                },
                minutes / 60,
                minutes % 60,
                true
        ).show();
    }

    // ==========================================
    // 12. KIEM TRA TRUNG CA TRUC
    // ==========================================

    private String validateSchedule(
            DoctorSchedule current,
            String start,
            String end,
            String room
    ) {

        int from = toMinutes(start);
        int to = toMinutes(end);

        if (from < 0 || to < 0) {
            return "Thời gian không hợp lệ.";
        }

        if (from >= to) {

            return "Giờ kết thúc phải sau giờ bắt đầu.";
        }

        if (room.isEmpty()) {

            return "Vui lòng nhập phòng trực.";
        }

        if (room.length() > 30
                || !room.matches(
                "[\\p{L}\\p{N} ._/-]+"
        )) {

            return "Tên phòng không hợp lệ "
                    + "(tối đa 30 ký tự).";
        }

        // Kiem tra trung lich trong du lieu da tai
        for (DoctorSchedule other : schedules) {

            if (other.getId() == null
                    || other.getId().equals(current.getId())) {
                continue;
            }

            if (other.getDayOfWeek()
                    != current.getDayOfWeek()) {
                continue;
            }

            if (Boolean.FALSE.equals(
                    other.getAvailable()
            )) {
                continue;
            }

            int otherStart =
                    toMinutes(other.getStartTime());

            int otherEnd =
                    toMinutes(other.getEndTime());

            if (otherStart < 0 || otherEnd < 0) {
                continue;
            }

            boolean overlap =
                    from < otherEnd
                            && otherStart < to;

            if (!overlap) {
                continue;
            }

            if (current.getDoctorId() != null
                    && current.getDoctorId().equals(
                    other.getDoctorId()
            )) {

                return "Bác sĩ đã có ca trực trùng giờ.";
            }

            // So sanh ma phong da chuan hoa
            String otherRoom =
                    cleanRoom(other.getRoomNumber());

            if (room.equalsIgnoreCase(otherRoom)) {

                return "Phòng này đang có ca trực "
                        + "trong khoảng thời gian đã chọn.";
            }
        }

        return null;
    }

    // ==========================================
    // 13. NGUNG NHAN LICH / MO LAI CA
    // ==========================================

    private void confirmToggle(
            DoctorSchedule schedule
    ) {

        if (saving) {

            toast("Đang lưu thay đổi khác.");
            return;
        }

        boolean available =
                !Boolean.FALSE.equals(
                        schedule.getAvailable()
                );

        new AlertDialog.Builder(activity)
                .setTitle(
                        available
                                ? "Ngừng nhận lịch?"
                                : "Mở lại ca trực?"
                )
                .setMessage(
                        available
                                ? "Ca trực sẽ không còn khả dụng "
                                  + "để nhận lịch mới. "
                                  + "Các lịch hẹn đã đặt không tự bị hủy."
                                : "Cho phép ca trực hoạt động trở lại?"
                )
                .setNegativeButton(
                        "Quay lại",
                        null
                )
                .setPositiveButton(
                        "Xác nhận",
                        (dialog, which) -> {

                            JsonObject body = new JsonObject();

                            body.addProperty(
                                    "is_available",
                                    !available
                            );

                            saveSchedule(
                                    schedule.getId(),
                                    body,
                                    null
                            );
                        }
                )
                .show();
    }

    // ==========================================
    // 14. LUU THAY DOI LEN SUPABASE
    // ==========================================

    private void saveSchedule(
            String id,
            JsonObject body,
            AlertDialog editDialog
    ) {

        if (saving) {
            return;
        }

        if (id == null || id.trim().isEmpty()) {

            toast("Không tìm thấy mã ca trực.");
            return;
        }

        saving = true;

        if (editDialog != null) {

            editDialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setEnabled(false);
        }

        SupabaseClient.getInstance()
                .getApi()
                .updateAdminDutySchedule(
                        "eq." + id,
                        body
                )
                .enqueue(
                        new Callback<List<DoctorSchedule>>() {

                            @Override
                            public void onResponse(
                                    Call<List<DoctorSchedule>> call,
                                    Response<List<DoctorSchedule>> response
                            ) {

                                if (!isActiveScreen()) {
                                    return;
                                }

                                saving = false;

                                if (editDialog != null
                                        && editDialog.isShowing()) {

                                    editDialog.getButton(
                                            AlertDialog.BUTTON_POSITIVE
                                    ).setEnabled(true);
                                }

                                if (!response.isSuccessful()) {

                                    toast(
                                            "Không lưu được lịch trực. HTTP "
                                                    + response.code()
                                                    + ". Kiểm tra quyền Admin."
                                    );

                                    return;
                                }

                                if (response.body() == null
                                        || response.body().size() != 1) {

                                    toast(
                                            "Không xác minh được cập nhật. "
                                                    + "Hãy kiểm tra Supabase."
                                    );

                                    loadSchedules();
                                    return;
                                }

                                if (editDialog != null
                                        && editDialog.isShowing()) {

                                    editDialog.dismiss();
                                }

                                toast(
                                        "Cập nhật lịch trực thành công."
                                );

                                loadSchedules();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<DoctorSchedule>> call,
                                    Throwable error
                            ) {

                                if (!isActiveScreen()) {
                                    return;
                                }

                                saving = false;

                                if (editDialog != null
                                        && editDialog.isShowing()) {

                                    editDialog.getButton(
                                            AlertDialog.BUTTON_POSITIVE
                                    ).setEnabled(true);
                                }

                                toast(
                                        "Lỗi kết nối khi lưu. "
                                                + "Kiểm tra lại dữ liệu trước khi thử."
                                );

                                loadSchedules();
                            }
                        });
    }

    // ==========================================
    // 15. DINH DANG THOI GIAN
    // ==========================================

    private String displayTime(
            String value
    ) {

        if (value == null || value.length() < 5) {

            return "08:00";
        }

        return value.substring(0, 5);
    }

    private int toMinutes(
            String value
    ) {

        if (value == null
                || !value.matches(
                "\\d{2}:\\d{2}(:\\d{2})?"
        )) {

            return -1;
        }

        String[] parts = value.split(":");

        try {

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            if (hour > 23 || minute > 59) {
                return -1;
            }

            return hour * 60 + minute;

        } catch (NumberFormatException error) {

            return -1;
        }
    }

    private String weekdayLabel(
            int value
    ) {

        switch (value) {

            case 0:
                return "Chủ nhật";

            case 1:
                return "Thứ Hai";

            case 2:
                return "Thứ Ba";

            case 3:
                return "Thứ Tư";

            case 4:
                return "Thứ Năm";

            case 5:
                return "Thứ Sáu";

            case 6:
                return "Thứ Bảy";

            default:
                return "Không rõ ngày";
        }
    }

    // ==========================================
    // 16. CAC HAM GIAO DIEN
    // ==========================================

    private TextView timeField(
            String value
    ) {

        TextView field = text(
                value,
                16,
                TEAL,
                true
        );

        field.setGravity(Gravity.CENTER_VERTICAL);

        field.setPadding(
                dp(12),
                0,
                dp(12),
                0
        );

        field.setHeight(dp(48));

        field.setBackground(
                rounded(SOFT, BORDER, 10)
        );

        return field;
    }

    private void addField(
            LinearLayout parent,
            View view
    ) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(8);

        parent.addView(view, params);
    }

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int topMargin
    ) {

        TextView view = text(
                value,
                size,
                color,
                bold
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(topMargin);

        parent.addView(view, params);
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(activity);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {

            view.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private GradientDrawable rounded(
            int background,
            int border,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(background);

        drawable.setCornerRadius(
                dp(radius)
        );

        drawable.setStroke(
                dp(1),
                border
        );

        return drawable;
    }

    // ==========================================
    // 17. THONG BAO / TIM TEXT
    // ==========================================

    private void showMessage(
            String message
    ) {

        if (scheduleContainer == null) {
            return;
        }

        scheduleContainer.removeAllViews();

        TextView view = text(
                message,
                13,
                MUTED,
                false
        );

        view.setGravity(Gravity.CENTER);

        view.setPadding(
                dp(12),
                dp(24),
                dp(12),
                dp(24)
        );

        scheduleContainer.addView(view);
    }

    private static TextView findText(
            View view,
            String exactText
    ) {

        if (view instanceof TextView) {

            TextView textView = (TextView) view;

            if (textView.getText() != null
                    && exactText.equals(
                    textView.getText().toString()
            )) {

                return textView;
            }
        }

        if (view instanceof ViewGroup) {

            ViewGroup parent = (ViewGroup) view;

            for (int i = 0; i < parent.getChildCount(); i++) {

                TextView result = findText(
                        parent.getChildAt(i),
                        exactText
                );

                if (result != null) {
                    return result;
                }
            }
        }

        return null;
    }

    private void hide(int id) {

        View view = root.findViewById(id);

        if (view != null) {
            view.setVisibility(View.GONE);
        }
    }

    // ==========================================
    // 18. HAM HO TRO
    // ==========================================

    private String shortId(
            String value
    ) {

        if (value == null || value.isEmpty()) {
            return "—";
        }

        return value.length() <= 8
                ? value
                : value.substring(0, 8);
    }

    private boolean isActive(
            int request
    ) {

        return request == requestVersion
                && isActiveScreen();
    }

    private boolean isActiveScreen() {

        return !activity.isFinishing()
                && !activity.isDestroyed()
                && root.isAttachedToWindow();
    }

    private int dp(
            int value
    ) {

        return Math.round(
                value
                        * activity.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    private void toast(
            String message
    ) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
