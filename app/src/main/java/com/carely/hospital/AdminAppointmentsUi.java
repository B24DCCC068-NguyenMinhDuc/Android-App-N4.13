package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.Normalizer;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminAppointmentsUi {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF81918E;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int WHITE = Color.WHITE;
    private static final int LIGHT = 0xFFF4FAF7;

    private static final TimeZone VN =
            TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private final Activity activity;
    private final View root;
    private final LinearLayout list;

    private final Gson gson = new Gson();

    private final List<JsonObject> appointments =
            new ArrayList<>();

    private final Map<String, JsonObject> patients =
            new HashMap<>();

    private final Map<String, JsonObject> doctors =
            new HashMap<>();

    private TextView dateButton;
    private TextView doctorButton;
    private TextView departmentButton;

    private TextView allChip;
    private TextView pendingChip;
    private TextView confirmedChip;
    private TextView doneChip;
    private TextView cancelledChip;

    private TextView total;
    private TextView footer;
    private TextView emptyView;
    private TextView pageView;

    private String statusFilter = "all";
    private String dateFilter = "";
    private String doctorFilter = "";
    private String departmentFilter = "";

    private boolean loaded = false;

    private AdminAppointmentsUi(
            Activity activity,
            View root,
            LinearLayout list
    ) {
        this.activity = activity;
        this.root = root;
        this.list = list;
    }

    // =========================================
    // 1. KHOI TAO GIAO DIEN
    // =========================================

    public static void bind(Activity activity, View root) {

        View first = root.findViewById(
                R.id.appointmentCardMinhAnh
        );

        View second = root.findViewById(
                R.id.appointmentCardQuocHuy
        );

        if (first == null
                || !(first.getParent() instanceof LinearLayout)) {

            Toast.makeText(
                    activity,
                    "Không tìm thấy vùng lịch hẹn",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        LinearLayout parent =
                (LinearLayout) first.getParent();

        LinearLayout dynamicList =
                new LinearLayout(activity);

        dynamicList.setOrientation(
                LinearLayout.VERTICAL
        );

        parent.addView(
                dynamicList,
                parent.indexOfChild(first),
                new LinearLayout.LayoutParams(-1, -2)
        );

        first.setVisibility(View.GONE);

        if (second != null) {
            second.setVisibility(View.GONE);
        }

        AdminAppointmentsUi ui =
                new AdminAppointmentsUi(
                        activity,
                        root,
                        dynamicList
                );

        ui.setup();
        ui.loadData();
    }

    private void setup() {

        dateButton = root.findViewById(
                R.id.apptFilterDate
        );

        doctorButton = root.findViewById(
                R.id.apptFilterDoctor
        );

        departmentButton = root.findViewById(
                R.id.apptFilterDepartment
        );

        allChip = root.findViewById(
                R.id.apptChipAll
        );

        pendingChip = root.findViewById(
                R.id.apptChipPending
        );

        confirmedChip = root.findViewById(
                R.id.apptChipConfirmed
        );

        doneChip = root.findViewById(
                R.id.apptChipDone
        );

        cancelledChip = root.findViewById(
                R.id.apptChipCancelled
        );

        total = root.findViewById(R.id.apptTotal);

        footer = root.findViewById(
                R.id.apptFooterCount
        );

        emptyView = root.findViewById(
                R.id.apptEmpty
        );

        pageView = findTextStartingWith(
                root,
                "Trang "
        );

        setClick(allChip, () -> setStatus("all"));

        setClick(
                pendingChip,
                () -> setStatus("pending")
        );

        setClick(
                confirmedChip,
                () -> setStatus("confirmed")
        );

        setClick(
                doneChip,
                () -> setStatus("completed")
        );

        setClick(
                cancelledChip,
                () -> setStatus("cancelled")
        );

        setClick(dateButton, this::chooseDate);
        setClick(doctorButton, this::chooseDoctor);
        setClick(departmentButton, this::chooseDepartment);

        updateChips();
    }

    // =========================================
    // 2. TAI DU LIEU TU SUPABASE
    // =========================================

    private void loadData() {

        loaded = false;

        showMessage("Đang tải lịch hẹn...");

        SupabaseClient.getInstance()
                .getApi()
                .getAllAppointments(
                        "id,patient_id,doctor_id,appointment_date,"
                                + "queue_number,status,reason,created_at",
                        "appointment_date.desc"
                )
                .enqueue(new Callback<List<Appointment>>() {

                    @Override
                    public void onResponse(
                            Call<List<Appointment>> call,
                            Response<List<Appointment>> response
                    ) {

                        if (!isActive()) return;

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            showMessage(
                                    "Không tải được lịch hẹn (HTTP "
                                            + response.code() + ")"
                            );

                            return;
                        }

                        appointments.clear();

                        for (Appointment item : response.body()) {

                            if (item != null) {
                                appointments.add(toJson(item));
                            }
                        }

                        loaded = true;

                        renderList();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Appointment>> call,
                            Throwable error
                    ) {

                        if (isActive()) {
                            showMessage(
                                    "Không kết nối được Supabase"
                            );
                        }
                    }
                });

        loadPatients();
        loadDoctors();
    }

    // =========================================
    // 3. TAI DANH SACH BENH NHAN
    // =========================================

    private void loadPatients() {

        SupabaseClient.getInstance()
                .getApi()
                .getAllPatients(
                        "id,profile_id,full_name,date_of_birth,gender,phone",
                        "full_name.asc"
                )
                .enqueue(new Callback<List<Patient>>() {

                    @Override
                    public void onResponse(
                            Call<List<Patient>> call,
                            Response<List<Patient>> response
                    ) {

                        if (!isActive()
                                || !response.isSuccessful()
                                || response.body() == null) {

                            return;
                        }

                        patients.clear();

                        for (Patient model : response.body()) {

                            if (model == null) continue;

                            JsonObject item = toJson(model);

                            String id = get(item, "id");

                            String profileId = get(
                                    item,
                                    "profile_id",
                                    "profileId"
                            );

                            if (!id.isEmpty()) {
                                patients.put(id, item);
                            }

                            if (!profileId.isEmpty()) {
                                patients.put(profileId, item);
                            }
                        }

                        if (loaded) renderList();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Patient>> call,
                            Throwable error
                    ) {
                    }
                });
    }

    // =========================================
    // 4. TAI TOAN BO BAC SI
    // =========================================

    private void loadDoctors() {

        if (doctorButton != null) {
            doctorButton.setEnabled(false);
        }

        if (departmentButton != null) {
            departmentButton.setEnabled(false);
        }

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(
                        "id,full_name,role,specialty,department"
                )
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (!isActive()) return;

                        enableDoctorFilters();

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    activity,
                                    "Không tải được danh sách bác sĩ",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        doctors.clear();

                        for (Profile model : response.body()) {

                            if (model == null) continue;

                            JsonObject item = toJson(model);

                            if ("doctor".equalsIgnoreCase(
                                    get(item, "role")
                            )) {

                                String id = get(item, "id");

                                if (!id.isEmpty()) {
                                    doctors.put(id, item);
                                }
                            }
                        }

                        if (loaded) renderList();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        enableDoctorFilters();

                        Toast.makeText(
                                activity,
                                "Không tải được danh sách bác sĩ",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void enableDoctorFilters() {

        if (doctorButton != null) {
            doctorButton.setEnabled(true);
        }

        if (departmentButton != null) {
            departmentButton.setEnabled(true);
        }
    }

    // =========================================
    // 5. BO LOC TRANG THAI
    // =========================================

    private void setStatus(String value) {

        statusFilter = value;

        updateChips();

        renderList();
    }

    private void updateChips() {

        styleChip(
                allChip,
                "all".equals(statusFilter),
                TEAL,
                0xFFDDF8EF
        );

        styleChip(
                pendingChip,
                "pending".equals(statusFilter),
                0xFFC49120,
                0xFFFFF5E3
        );

        styleChip(
                confirmedChip,
                "confirmed".equals(statusFilter),
                TEAL,
                0xFFE5F8F2
        );

        styleChip(
                doneChip,
                "completed".equals(statusFilter),
                0xFF2563B9,
                0xFFEAF1FF
        );

        styleChip(
                cancelledChip,
                "cancelled".equals(statusFilter),
                0xFFD16D78,
                0xFFFFEBEB
        );
    }

    private void styleChip(
            TextView chip,
            boolean selected,
            int foreground,
            int selection
    ) {

        if (chip == null) return;

        chip.setBackground(
                rounded(
                        selected ? selection : WHITE,
                        selected ? foreground : BORDER,
                        20
                )
        );

        chip.setTextColor(foreground);

        chip.setGravity(Gravity.CENTER);

        chip.setTypeface(
                null,
                selected
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );
    }

    // =========================================
    // 6. LOC THEO NGAY
    // =========================================

    private void chooseDate() {

        showOptions(
                "Lọc theo ngày",
                new String[]{
                        "Tất cả ngày",
                        "Chọn một ngày"
                },
                dateFilter.isEmpty() ? 0 : 1,
                index -> {

                    if (index == 0) {

                        dateFilter = "";

                        if (dateButton != null) {
                            dateButton.setText("Ngày  ⌄");
                        }

                        renderList();

                        return;
                    }

                    Calendar now =
                            Calendar.getInstance(VN);

                    new DatePickerDialog(
                            activity,
                            (picker, year, month, day) -> {

                                dateFilter = String.format(
                                        Locale.ROOT,
                                        "%04d-%02d-%02d",
                                        year,
                                        month + 1,
                                        day
                                );

                                if (dateButton != null) {

                                    dateButton.setText(
                                            String.format(
                                                    Locale.ROOT,
                                                    "%02d/%02d ⌄",
                                                    day,
                                                    month + 1
                                            )
                                    );
                                }

                                renderList();
                            },
                            now.get(Calendar.YEAR),
                            now.get(Calendar.MONTH),
                            now.get(Calendar.DAY_OF_MONTH)
                    ).show();
                }
        );
    }

    // =========================================
    // 7. LOC TOAN BO BAC SI
    // =========================================

    private void chooseDoctor() {

        LinkedHashMap<String, String> choices =
                new LinkedHashMap<>();

        choices.put("", "Tất cả bác sĩ");

        List<String> doctorIds =
                new ArrayList<>(doctors.keySet());

        // Sap xep theo ten bac si
        Collections.sort(
                doctorIds,
                (a, b) -> normalizeSearch(doctorName(a))
                        .compareTo(
                                normalizeSearch(doctorName(b))
                        )
        );

        for (String id : doctorIds) {

            if (!id.isEmpty()) {
                choices.put(id, doctorName(id));
            }
        }

        String[] ids =
                choices.keySet().toArray(new String[0]);

        String[] labels =
                choices.values().toArray(new String[0]);

        showOptions(
                "Lọc theo bác sĩ",
                labels,
                indexOf(ids, doctorFilter),
                index -> {

                    doctorFilter = ids[index];

                    if (doctorButton != null) {

                        doctorButton.setText(
                                index == 0
                                        ? "Bác sĩ  ⌄"
                                        : labels[index] + "  ⌄"
                        );

                        doctorButton.setSingleLine(true);

                        doctorButton.setEllipsize(
                                TextUtils.TruncateAt.END
                        );
                    }

                    renderList();
                }
        );
    }

    // =========================================
    // 8. LOC THEO KHOA
    // =========================================

    private void chooseDepartment() {

        LinkedHashMap<String, String> choices =
                new LinkedHashMap<>();

        choices.put("", "Tất cả khoa");

        List<String> departments =
                new ArrayList<>();

        // Lay khoa tu toan bo danh sach bac si
        for (JsonObject doctor : doctors.values()) {

            String value = get(doctor, "department");

            if (!value.isEmpty()
                    && !departments.contains(value)) {

                departments.add(value);
            }
        }

        Collections.sort(
                departments,
                (a, b) -> normalizeSearch(a)
                        .compareTo(normalizeSearch(b))
        );

        for (String department : departments) {

            choices.put(department, department);
        }

        String[] ids =
                choices.keySet().toArray(new String[0]);

        String[] labels =
                choices.values().toArray(new String[0]);

        showOptions(
                "Lọc theo khoa",
                labels,
                indexOf(ids, departmentFilter),
                index -> {

                    departmentFilter = ids[index];

                    if (departmentButton != null) {

                        departmentButton.setText(
                                index == 0
                                        ? "Khoa  ⌄"
                                        : labels[index] + "  ⌄"
                        );

                        departmentButton.setSingleLine(true);

                        departmentButton.setEllipsize(
                                TextUtils.TruncateAt.END
                        );
                    }

                    renderList();
                }
        );
    }

    private interface OnOptionSelected {

        void onSelected(int index);
    }

    private int indexOf(String[] ids, String value) {

        for (int i = 0; i < ids.length; i++) {

            if (ids[i].equals(value)) {
                return i;
            }
        }

        return 0;
    }

    // =========================================
    // 9. POPUP LUA CHON CO TIM KIEM
    // =========================================

    private void showOptions(
            String title,
            String[] options,
            int selected,
            OnOptionSelected callback
    ) {

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        boolean searchable =
                title.equals("Lọc theo bác sĩ")
                        || title.equals("Lọc theo khoa");

        LinearLayout panel = column();

        panel.setPadding(
                dp(18),
                dp(18),
                dp(18),
                dp(14)
        );

        panel.setBackground(
                rounded(WHITE, WHITE, 20)
        );

        panel.setClipToOutline(true);
        panel.setFocusable(true);
        panel.setFocusableInTouchMode(true);

        // -------------------------------------
        // TIEU DE POPUP
        // -------------------------------------

        LinearLayout head = row();

        TextView heading =
                text(title, 18, DARK, true);

        head.addView(
                heading,
                new LinearLayout.LayoutParams(
                        0, -2, 1f
                )
        );

        TextView close =
                text("×", 25, MUTED, false);

        close.setGravity(Gravity.CENTER);

        head.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(34),
                        dp(34)
                )
        );

        panel.addView(head);

        // -------------------------------------
        // THANH TIM KIEM
        // -------------------------------------

        LinearLayout searchBox = row();

        searchBox.setPadding(
                dp(12),
                0,
                dp(10),
                0
        );

        searchBox.setBackground(
                rounded(LIGHT, BORDER, 12)
        );

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(48)
                );

        searchParams.topMargin = dp(14);

        TextView searchIcon =
                text("⌕", 25, MUTED, false);

        searchIcon.setGravity(Gravity.CENTER);

        searchBox.addView(
                searchIcon,
                new LinearLayout.LayoutParams(
                        dp(28),
                        -1
                )
        );

        EditText searchInput =
                new EditText(activity);

        searchInput.setSingleLine(true);
        searchInput.setTextSize(14);
        searchInput.setTextColor(DARK);
        searchInput.setHintTextColor(MUTED);

        searchInput.setBackgroundColor(
                Color.TRANSPARENT
        );

        searchInput.setPadding(
                dp(7),
                0,
                dp(5),
                0
        );

        searchInput.setInputType(
                InputType.TYPE_CLASS_TEXT
        );

        searchInput.setHint(
                title.equals("Lọc theo bác sĩ")
                        ? "Tìm tên bác sĩ..."
                        : "Tìm tên khoa..."
        );

        searchBox.addView(
                searchInput,
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1f
                )
        );

        TextView clearSearch =
                text("×", 22, MUTED, false);

        clearSearch.setGravity(Gravity.CENTER);
        clearSearch.setVisibility(View.GONE);

        searchBox.addView(
                clearSearch,
                new LinearLayout.LayoutParams(
                        dp(30),
                        -1
                )
        );

        if (searchable) {

            panel.addView(
                    searchBox,
                    searchParams
            );
        }

        clearSearch.setOnClickListener(
                v -> searchInput.setText("")
        );

        // -------------------------------------
        // SO LUONG KET QUA
        // -------------------------------------

        TextView resultCount =
                text("", 11, MUTED, false);

        LinearLayout.LayoutParams countParams =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        countParams.topMargin = dp(12);
        countParams.bottomMargin = dp(4);

        if (searchable) {

            panel.addView(
                    resultCount,
                    countParams
            );
        }

        // -------------------------------------
        // DANH SACH CO THE CUON
        // -------------------------------------

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setVerticalScrollBarEnabled(true);
        scroll.setFillViewport(false);

        LinearLayout body = column();

        body.setPadding(
                0,
                dp(10),
                0,
                dp(4)
        );

        scroll.addView(body);

        panel.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1f
                )
        );

        // Chuan hoa truoc de tranh xu ly lap lai
        String[] searchLabels =
                new String[options.length];

        for (int i = 0; i < options.length; i++) {

            searchLabels[i] =
                    normalizeSearch(options[i]);
        }

        // -------------------------------------
        // HIEN THI KET QUA TIM KIEM
        // -------------------------------------

        Runnable renderOptions = () -> {

            body.removeAllViews();

            String keyword = searchable
                    ? normalizeSearch(
                    searchInput.getText().toString()
            )
                    : "";

            int count = 0;

            for (int i = 0; i < options.length; i++) {

                if (!searchLabels[i].contains(keyword)) {
                    continue;
                }

                final int index = i;

                final boolean active =
                        i == selected;

                count++;

                LinearLayout option = row();

                option.setPadding(
                        dp(13),
                        0,
                        dp(13),
                        0
                );

                option.setBackground(
                        rounded(
                                active
                                        ? 0xFFE5F7F1
                                        : WHITE,
                                active
                                        ? TEAL
                                        : BORDER,
                                11
                        )
                );

                TextView name = text(
                        options[i],
                        14,
                        active ? TEAL : DARK,
                        active
                );

                name.setMaxLines(2);

                name.setEllipsize(
                        TextUtils.TruncateAt.END
                );

                option.addView(
                        name,
                        new LinearLayout.LayoutParams(
                                0,
                                -2,
                                1f
                        )
                );

                if (active) {

                    TextView check =
                            text("✓", 18, TEAL, true);

                    option.addView(check);
                }

                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(
                                -1,
                                dp(48)
                        );

                lp.bottomMargin = dp(8);

                body.addView(option, lp);

                option.setOnClickListener(v -> {

                    dialog.dismiss();

                    callback.onSelected(index);
                });
            }

            resultCount.setText(
                    count + " lựa chọn"
            );

            // Khong tim thay ket qua
            if (count == 0) {

                TextView emptyIcon =
                        text("⌕", 38, MUTED, false);

                emptyIcon.setGravity(Gravity.CENTER);

                LinearLayout.LayoutParams iconParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                iconParams.topMargin = dp(20);

                body.addView(
                        emptyIcon,
                        iconParams
                );

                TextView emptyTitle = text(
                        "Không tìm thấy kết quả",
                        14,
                        DARK,
                        true
                );

                emptyTitle.setGravity(Gravity.CENTER);

                LinearLayout.LayoutParams emptyParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                emptyParams.topMargin = dp(8);

                body.addView(
                        emptyTitle,
                        emptyParams
                );

                TextView emptyDescription = text(
                        "Hãy thử nhập từ khóa khác",
                        12,
                        MUTED,
                        false
                );

                emptyDescription.setGravity(
                        Gravity.CENTER
                );

                LinearLayout.LayoutParams descParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                descParams.topMargin = dp(6);

                body.addView(
                        emptyDescription,
                        descParams
                );
            }

            scroll.scrollTo(0, 0);
        };

        // -------------------------------------
        // TIM KIEM NGAY KHI NHAP
        // -------------------------------------

        searchInput.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {

                        clearSearch.setVisibility(
                                s.length() > 0
                                        ? View.VISIBLE
                                        : View.GONE
                        );

                        renderOptions.run();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                }
        );

        renderOptions.run();

        // -------------------------------------
        // HIEN THI POPUP
        // -------------------------------------

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        dialog.setContentView(panel);

        panel.requestFocus();

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.setGravity(Gravity.CENTER);

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            window.setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_ALWAYS_HIDDEN
                            |
                            WindowManager.LayoutParams
                                    .SOFT_INPUT_ADJUST_RESIZE
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.5f;

            window.setAttributes(params);

            int w = activity.getResources()
                    .getDisplayMetrics().widthPixels;

            int h = activity.getResources()
                    .getDisplayMetrics().heightPixels;

            int desiredHeight;

            if (searchable) {

                desiredHeight = dp(
                        180 + 56 * Math.max(
                                3,
                                Math.min(options.length, 8)
                        )
                );

            } else {

                desiredHeight = dp(
                        90 + 56 * options.length
                );
            }

            window.setLayout(
                    Math.min(w - dp(36), dp(410)),
                    Math.min(
                            desiredHeight,
                            (int) (h * 0.72f)
                    )
            );
        }
    }

    // =========================================
    // 10. TIM KIEM TIENG VIET KHONG DAU
    // =========================================

    private String normalizeSearch(String value) {

        if (value == null) return "";

        String normalized = Normalizer.normalize(
                value.trim().toLowerCase(Locale.ROOT),
                Normalizer.Form.NFD
        );

        normalized = normalized.replaceAll(
                "\\p{M}+",
                ""
        );

        normalized = normalized.replace(
                "đ",
                "d"
        );

        normalized = normalized.replaceAll(
                "\\s+",
                " "
        );

        return normalized;
    }

    // =========================================
    // 11. KIEM TRA CAC BO LOC
    // =========================================

    private boolean matches(JsonObject appointment) {

        String status = normalizeStatus(
                get(appointment, "status")
        );

        if (!"all".equals(statusFilter)
                && !statusFilter.equals(status)) {

            return false;
        }

        String doctorId = get(
                appointment,
                "doctor_id",
                "doctorId"
        );

        if (!doctorFilter.isEmpty()
                && !doctorFilter.equals(doctorId)) {

            return false;
        }

        String date = get(
                appointment,
                "appointment_date",
                "appointmentDate"
        );

        if (!dateFilter.isEmpty()
                && !dateFilter.equals(localDate(date))) {

            return false;
        }

        if (!departmentFilter.isEmpty()) {

            JsonObject doctor =
                    doctors.get(doctorId);

            if (!departmentFilter.equals(
                    get(doctor, "department")
            )) {

                return false;
            }
        }

        return true;
    }

    // =========================================
    // 12. HIEN THI DANH SACH LICH HEN
    // =========================================

    private void renderList() {

        if (!loaded || !isActive()) return;

        list.removeAllViews();

        int count = 0;

        for (JsonObject item : appointments) {

            if (!matches(item)) continue;

            list.addView(createCard(item));

            count++;
        }

        if (emptyView != null) {

            emptyView.setVisibility(
                    count == 0
                            ? View.VISIBLE
                            : View.GONE
            );

            emptyView.setText(
                    "Không có lịch hẹn phù hợp"
            );
        }

        if (total != null) {

            total.setText(
                    count + " lịch hẹn"
            );
        }

        if (footer != null) {

            footer.setText(
                    "Hiển thị " + count
                            + " trong "
                            + appointments.size()
                            + " lịch hẹn"
            );
        }

        if (pageView != null) {

            pageView.setText("Trang 1/1");
        }
    }

    // =========================================
    // 13. TAO THE LICH HEN
    // =========================================

    private View createCard(JsonObject item) {

        String id = get(item, "id");

        String patientId = get(
                item,
                "patient_id",
                "patientId"
        );

        String doctorId = get(
                item,
                "doctor_id",
                "doctorId"
        );

        String status = get(item, "status");

        String date = get(
                item,
                "appointment_date",
                "appointmentDate"
        );

        LinearLayout card = column();

        card.setPadding(
                dp(14),
                dp(14),
                dp(14),
                dp(14)
        );

        card.setBackground(
                rounded(WHITE, BORDER, 14)
        );

        card.setElevation(dp(1));

        LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        cp.topMargin = dp(10);

        card.setLayoutParams(cp);

        LinearLayout head = row();

        head.addView(
                text(
                        "Mã LH · " + shortId(id),
                        11,
                        MUTED,
                        false
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        head.addView(statusBadge(status));

        card.addView(head);

        addText(
                card,
                "Bệnh nhân",
                11,
                MUTED,
                false,
                12
        );

        addText(
                card,
                patientName(patientId),
                16,
                DARK,
                true,
                4
        );

        addText(
                card,
                doctorName(doctorId)
                        + specialtySuffix(doctorId),
                12,
                MUTED,
                false,
                8
        );

        addText(
                card,
                "◷  " + displayDateTime(date),
                12,
                TEAL,
                false,
                9
        );

        LinearLayout detailButton = row();

        detailButton.setPadding(
                dp(12),
                0,
                dp(12),
                0
        );

        detailButton.setBackground(
                rounded(LIGHT, BORDER, 10)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(42)
                );

        buttonParams.topMargin = dp(14);

        card.addView(
                detailButton,
                buttonParams
        );

        TextView detailText = text(
                "Xem chi tiết",
                12,
                TEAL,
                true
        );

        detailText.setGravity(Gravity.CENTER);

        detailButton.addView(
                detailText,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        detailButton.addView(
                text("›", 22, TEAL, true)
        );

        View.OnClickListener open =
                v -> showDetails(item);

        detailButton.setOnClickListener(open);
        card.setOnClickListener(open);

        return card;
    }

    private TextView statusBadge(String status) {

        TextView badge = text(
                "",
                11,
                MUTED,
                true
        );

        badge.setGravity(Gravity.CENTER);

        badge.setPadding(
                dp(10),
                dp(6),
                dp(10),
                dp(6)
        );

        applyStatusBadge(badge, status);

        return badge;
    }

    private void applyStatusBadge(
            TextView badge,
            String status
    ) {

        int bg = statusBackground(status);

        badge.setText(statusLabel(status));

        badge.setTextColor(statusColor(status));

        badge.setBackground(
                rounded(bg, bg, 12)
        );
    }

    // =========================================
    // 14. CHI TIET LICH HEN
    // =========================================

    private void showDetails(JsonObject appointment) {

        if (!isActive()) return;

        String id = get(appointment, "id");

        String patientId = get(
                appointment,
                "patient_id",
                "patientId"
        );

        String doctorId = get(
                appointment,
                "doctor_id",
                "doctorId"
        );

        String status = get(
                appointment,
                "status"
        );

        String queue = get(
                appointment,
                "queue_number",
                "queueNumber"
        );

        String reason = get(
                appointment,
                "reason"
        );

        String dateTime = displayDateTime(
                get(
                        appointment,
                        "appointment_date",
                        "appointmentDate"
                )
        );

        JsonObject patient =
                patients.get(patientId);

        LinearLayout modal = column();

        modal.setBackground(
                rounded(WHITE, WHITE, 22)
        );

        modal.setClipToOutline(true);

        // -------------------------------------
        // TIEU DE
        // -------------------------------------

        LinearLayout header = row();

        header.setPadding(
                dp(20),
                dp(16),
                dp(20),
                dp(12)
        );

        header.addView(
                text(
                        "Chi tiết lịch hẹn",
                        20,
                        DARK,
                        true
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        TextView close =
                text("×", 25, MUTED, false);

        close.setGravity(Gravity.CENTER);

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(32),
                        dp(32)
                )
        );

        modal.addView(header);

        // Duong phan cach co dinh duoi header
        View headerDivider = new View(activity);
        headerDivider.setBackgroundColor(BORDER);
        LinearLayout.LayoutParams hdParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                );
        hdParams.leftMargin = dp(20);
        hdParams.rightMargin = dp(20);
        modal.addView(headerDivider, hdParams);

        // -------------------------------------
        // NOI DUNG CO THE CUON
        // -------------------------------------

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        LinearLayout content = column();

        content.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(18)
        );

        final String[] currentStatus = { status };

        LinearLayout meta = row();

        meta.addView(
                text(
                        "Mã LH · " + shortId(id),
                        11,
                        MUTED,
                        false
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        TextView modalStatusBadge =
                statusBadge(currentStatus[0]);

        meta.addView(modalStatusBadge);

        content.addView(meta);

        divider(content, 14, 14);

        // -------------------------------------
        // THONG TIN BENH NHAN
        // -------------------------------------

        section(
                content,
                "THÔNG TIN BỆNH NHÂN"
        );

        addPatientLine(
                content,
                patientName(patientId),
                17,
                DARK,
                true,
                10
        );

        String dob = get(
                patient,
                "date_of_birth",
                "dateOfBirth"
        );

        String gender = genderLabel(
                get(patient, "gender")
        );

        int age = calculateAge(dob);

        String bio = dob.isEmpty()
                ? "Ngày sinh: Chưa cập nhật"
                : formatBirthDate(dob);

        bio += " · " + gender;

        if (age >= 0) {

            bio += " · " + age + " tuổi";
        }

        addPatientLine(
                content,
                bio,
                13,
                MUTED,
                false,
                8
        );

        String phone = get(
                patient,
                "phone"
        );

        addPatientLine(
                content,
                "Điện thoại: "
                        + (
                        phone.isEmpty()
                                ? "Chưa cập nhật"
                                : formatPhone(phone)
                ),
                14,
                DARK,
                false,
                8
        );

        addPatientLine(
                content,
                "Mã bệnh nhân: " + shortId(patientId),
                12,
                MUTED,
                false,
                8
        );

        if (!queue.isEmpty()) {

            addPatientLine(
                    content,
                    "STT khám: " + queue,
                    12,
                    MUTED,
                    false,
                    6
            );
        }

        divider(content, 16, 14);

        // -------------------------------------
        // BAC SI PHU TRACH
        // -------------------------------------

        section(
                content,
                "BÁC SĨ PHỤ TRÁCH"
        );

        addText(
                content,
                doctorName(doctorId),
                17,
                DARK,
                true,
                10
        );

        addText(
                content,
                specialty(doctorId)
                        + " · "
                        + department(doctorId),
                12,
                MUTED,
                false,
                6
        );

        // -------------------------------------
        // THOI GIAN VA DIA DIEM
        // -------------------------------------

        LinearLayout timeRow = row();

        LinearLayout.LayoutParams trp =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        trp.topMargin = dp(16);

        content.addView(timeRow, trp);

        LinearLayout timeCol = column();

        LinearLayout locationCol = column();

        timeRow.addView(
                timeCol,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        timeRow.addView(
                locationCol,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        addText(
                timeCol,
                "GIỜ KHÁM",
                10,
                MUTED,
                false,
                0
        );

        addText(
                timeCol,
                dateTime,
                12,
                TEAL,
                true,
                7
        );

        addText(
                locationCol,
                "ĐỊA ĐIỂM",
                10,
                MUTED,
                false,
                0
        );

        addText(
                locationCol,
                "Chưa cập nhật",
                12,
                DARK,
                true,
                7
        );

        divider(content, 16, 14);

        // -------------------------------------
        // TRIEU CHUNG VA LY DO KHAM
        // -------------------------------------

        section(
                content,
                "TRIỆU CHỨNG / LÝ DO KHÁM"
        );

        addText(
                content,
                reason.isEmpty()
                        ? "Chưa cập nhật"
                        : reason,
                13,
                DARK,
                false,
                8
        );

        // -------------------------------------
        // TRANG THAI LICH HEN
        // -------------------------------------

        addText(
                content,
                "Trạng thái lịch hẹn",
                14,
                DARK,
                true,
                18
        );

        LinearLayout row1 = row();

        LinearLayout row2 = row();

        LinearLayout.LayoutParams p1 =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(44)
                );

        p1.topMargin = dp(12);

        content.addView(row1, p1);

        LinearLayout.LayoutParams p2 =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(44)
                );

        p2.topMargin = dp(10);

        content.addView(row2, p2);

        TextView statusNotice = text(
                "",
                11,
                MUTED,
                false
        );

        statusNotice.setGravity(Gravity.CENTER);
        statusNotice.setVisibility(View.GONE);

        LinearLayout.LayoutParams noticeParams =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        noticeParams.topMargin = dp(10);

        content.addView(statusNotice, noticeParams);

        final String[] statusValues = {
                "pending",
                "confirmed",
                "completed",
                "cancelled"
        };

        final TextView[] statusButtons =
                new TextView[statusValues.length];

        final boolean[] updating = { false };

        final AlertDialog[] dialogHolder =
                new AlertDialog[1];

        Runnable refreshStatusButtons = () -> {

            for (int i = 0; i < statusValues.length; i++) {

                styleStatusButton(
                        statusButtons[i],
                        statusValues[i],
                        currentStatus[0]
                );
            }
        };

        for (int i = 0; i < statusValues.length; i++) {

            final String targetStatus = statusValues[i];

            LinearLayout targetRow =
                    i < 2 ? row1 : row2;

            TextView button =
                    createStatusButton(targetRow);

            statusButtons[i] = button;

            button.setOnClickListener(v -> {

                if (updating[0]) {
                    return;
                }

                if (targetStatus.equals(
                        normalizeStatus(currentStatus[0])
                )) {
                    return;
                }

                if (id.isEmpty()) {

                    Toast.makeText(
                            activity,
                            "Không tìm thấy mã lịch hẹn để cập nhật",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                updating[0] = true;

                setStatusButtonsEnabled(
                        statusButtons,
                        false
                );

                statusNotice.setText(
                        "Đang cập nhật trạng thái..."
                );
                statusNotice.setTextColor(MUTED);
                statusNotice.setVisibility(View.VISIBLE);

                scroll.post(() ->
                        scroll.fullScroll(View.FOCUS_DOWN)
                );

                JsonObject payload = new JsonObject();
                payload.addProperty("status", targetStatus);

                SupabaseClient.getInstance()
                        .getApi()
                        .updateAdminAppointmentStatus(
                                "eq." + id,
                                payload
                        )
                        .enqueue(new Callback<List<JsonObject>>() {

                            @Override
                            public void onResponse(
                                    Call<List<JsonObject>> call,
                                    Response<List<JsonObject>> response
                            ) {

                                if (!isActive()) return;

                                updating[0] = false;

                                boolean dialogOpen =
                                        dialogHolder[0] != null
                                                && dialogHolder[0].isShowing();

                                if (dialogOpen) {
                                    setStatusButtonsEnabled(
                                            statusButtons,
                                            true
                                    );
                                }

                                if (!response.isSuccessful()) {

                                    String errorText =
                                            readErrorMessage(response);

                                    if (dialogOpen) {
                                        statusNotice.setText(
                                                "Không cập nhật được: "
                                                        + errorText
                                        );
                                        statusNotice.setTextColor(0xFFD16D78);
                                        statusNotice.setVisibility(
                                                View.VISIBLE
                                        );
                                        scroll.post(() ->
                                                scroll.fullScroll(
                                                        View.FOCUS_DOWN
                                                )
                                        );
                                    }

                                    Toast.makeText(
                                            activity,
                                            "Cập nhật trạng thái thất bại ("
                                                    + errorText
                                                    + ")",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    return;
                                }

                                if (response.body() == null
                                        || response.body().isEmpty()) {

                                    if (dialogOpen) {
                                        statusNotice.setText(
                                                "Không có bản ghi được cập nhật "
                                                        + "(kiểm tra quyền Supabase/RLS)"
                                        );
                                        statusNotice.setTextColor(0xFFD16D78);
                                        statusNotice.setVisibility(
                                                View.VISIBLE
                                        );
                                        scroll.post(() ->
                                                scroll.fullScroll(
                                                        View.FOCUS_DOWN
                                                )
                                        );
                                    }

                                    Toast.makeText(
                                            activity,
                                            "Chưa lưu được thay đổi lên Supabase",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    return;
                                }

                                JsonObject updated =
                                        response.body().get(0);

                                String savedStatus = updated == null
                                        ? ""
                                        : get(updated, "status");

                                if (savedStatus.isEmpty()) {
                                    savedStatus = targetStatus;
                                }

                                currentStatus[0] = savedStatus;
                                appointment.addProperty(
                                        "status",
                                        savedStatus
                                );

                                if (dialogOpen) {
                                    applyStatusBadge(
                                            modalStatusBadge,
                                            savedStatus
                                    );
                                    refreshStatusButtons.run();
                                    statusNotice.setText(
                                            "Đã cập nhật: "
                                                    + statusLabel(savedStatus)
                                    );
                                    statusNotice.setTextColor(TEAL);
                                    statusNotice.setVisibility(View.VISIBLE);
                                    scroll.post(() ->
                                            scroll.fullScroll(
                                                    View.FOCUS_DOWN
                                            )
                                    );
                                }

                                renderList();

                                Toast.makeText(
                                        activity,
                                        "Đã cập nhật trạng thái: "
                                                + statusLabel(savedStatus),
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<JsonObject>> call,
                                    Throwable error
                            ) {

                                if (!isActive()) return;

                                updating[0] = false;

                                if (dialogHolder[0] != null
                                        && dialogHolder[0].isShowing()) {
                                    setStatusButtonsEnabled(
                                            statusButtons,
                                            true
                                    );
                                    statusNotice.setText(
                                            "Lỗi kết nối Supabase, vui lòng thử lại"
                                    );
                                    statusNotice.setTextColor(0xFFD16D78);
                                    statusNotice.setVisibility(View.VISIBLE);
                                    scroll.post(() ->
                                            scroll.fullScroll(
                                                    View.FOCUS_DOWN
                                            )
                                    );
                                }

                                Toast.makeText(
                                        activity,
                                        "Lỗi kết nối Supabase",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
            });
        }

        refreshStatusButtons.run();

        scroll.addView(content);

        modal.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1f
                )
        );

        // -------------------------------------
        // FOOTER CO DINH
        // -------------------------------------

        View footerDivider = new View(activity);
        footerDivider.setBackgroundColor(BORDER);
        modal.addView(
                footerDivider,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                )
        );

        LinearLayout footerPanel = column();

        footerPanel.setPadding(
                dp(20),
                dp(10),
                dp(20),
                dp(16)
        );

        footerPanel.setBackgroundColor(WHITE);

        TextView done = text(
                "Hoàn tất",
                14,
                WHITE,
                true
        );

        done.setGravity(Gravity.CENTER);

        done.setBackground(
                rounded(TEAL, TEAL, 11)
        );

        footerPanel.addView(
                done,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(48)
                )
        );

        modal.addView(footerPanel);

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(modal)
                        .create();

        dialogHolder[0] = dialog;

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        done.setOnClickListener(
                v -> dialog.dismiss()
        );

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.setGravity(Gravity.CENTER);

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.55f;

            window.setAttributes(params);

            int w = activity.getResources()
                    .getDisplayMetrics().widthPixels;

            int h = activity.getResources()
                    .getDisplayMetrics().heightPixels;

            window.setLayout(
                    Math.min(
                            w - dp(28),
                            dp(440)
                    ),
                    Math.min(
                            (int) (h * 0.91f),
                            dp(840)
                    )
            );
        }
    }

    // =========================================
    // 15. THONG TIN BENH NHAN
    // =========================================

    private void addPatientLine(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int top
    ) {

        TextView line = text(
                value,
                size,
                color,
                bold
        );

        line.setLineSpacing(
                dp(3),
                1f
        );

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        lp.topMargin = dp(top);

        parent.addView(line, lp);
    }

    private int calculateAge(String dob) {

        if (dob == null
                || !dob.matches("\\d{4}-\\d{2}-\\d{2}")) {

            return -1;
        }

        try {

            SimpleDateFormat parser =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.ROOT
                    );

            parser.setLenient(false);
            parser.setTimeZone(VN);

            Date birthDate = parser.parse(dob);

            if (birthDate == null) return -1;

            Calendar birth =
                    Calendar.getInstance(VN);

            birth.setTime(birthDate);

            Calendar today =
                    Calendar.getInstance(VN);

            if (birth.after(today)) return -1;

            int age = today.get(Calendar.YEAR)
                    - birth.get(Calendar.YEAR);

            if (
                    today.get(Calendar.MONTH)
                            < birth.get(Calendar.MONTH)
                            ||
                            (
                                    today.get(Calendar.MONTH)
                                            == birth.get(Calendar.MONTH)
                                            &&
                                            today.get(Calendar.DAY_OF_MONTH)
                                                    < birth.get(Calendar.DAY_OF_MONTH)
                            )
            ) {

                age--;
            }

            return age < 0 ? -1 : age;

        } catch (Exception exception) {

            return -1;
        }
    }

    private String formatPhone(String value) {

        if (value == null) return "";

        String phone = value.trim();

        if (phone.matches("0\\d{9}")) {

            return phone.substring(0, 3)
                    + " "
                    + phone.substring(3, 6)
                    + " "
                    + phone.substring(6);
        }

        return phone;
    }

    // =========================================
    // 16. NUT TRANG THAI
    // =========================================

    private TextView createStatusButton(
            LinearLayout parent
    ) {

        TextView button = text(
                "",
                12,
                MUTED,
                false
        );

        button.setGravity(Gravity.CENTER);
        button.setClickable(true);
        button.setFocusable(true);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1f
                );

        if (parent.getChildCount() > 0) {

            params.leftMargin = dp(9);
        }

        parent.addView(button, params);

        return button;
    }

    private void styleStatusButton(
            TextView button,
            String value,
            String currentStatus
    ) {

        boolean selected =
                value.equals(
                        normalizeStatus(currentStatus)
                );

        int fg = statusColor(value);
        int bg = selected ? statusBackground(value) : WHITE;
        int stroke = selected ? fg : BORDER;

        button.setText(statusLabel(value));
        button.setTextColor(fg);
        button.setTypeface(
                null,
                selected ? Typeface.BOLD : Typeface.NORMAL
        );
        button.setBackground(
                rounded(
                        bg,
                        stroke,
                        11,
                        selected ? 1.5f : 1f
                )
        );
    }

    private void setStatusButtonsEnabled(
            TextView[] buttons,
            boolean enabled
    ) {

        for (TextView button : buttons) {

            if (button == null) continue;

            button.setEnabled(enabled);
            button.setAlpha(enabled ? 1f : 0.6f);
        }
    }

    private String readErrorMessage(Response<?> response) {

        if (response == null) return "Không rõ lỗi";

        try {

            if (response.errorBody() != null) {

                String raw = response.errorBody().string();

                if (raw != null && !raw.trim().isEmpty()) {

                    JsonElement parsed = gson.fromJson(
                            raw,
                            JsonElement.class
                    );

                    if (parsed != null && parsed.isJsonObject()) {

                        String msg = get(
                                parsed.getAsJsonObject(),
                                "message",
                                "error",
                                "hint"
                        );

                        if (!msg.isEmpty()) {
                            return msg;
                        }
                    }
                }
            }

        } catch (Exception ignored) {
        }

        if (response.code() == 401 || response.code() == 403) {
            return "Không có quyền cập nhật (HTTP "
                    + response.code()
                    + ")";
        }

        return "HTTP " + response.code();
    }

    // =========================================
    // 17. LAY TEN BENH NHAN VA BAC SI
    // =========================================

    private String patientName(String id) {

        String name = get(
                patients.get(id),
                "full_name",
                "fullName"
        );

        return name.isEmpty()
                ? "Chưa tải được tên bệnh nhân"
                : name;
    }

    private String doctorName(String id) {

        String name = get(
                doctors.get(id),
                "full_name",
                "fullName"
        );

        if (name.isEmpty()) {

            return "Chưa tải được tên bác sĩ";
        }

        name = name.trim()
                .replaceFirst(
                        "(?iu)^(?:(?:BS\\.?|Bác\\s+sĩ)\\s*)+",
                        ""
                )
                .trim();

        return name.isEmpty()
                ? "Chưa tải được tên bác sĩ"
                : "BS. " + name;
    }

    private String specialtySuffix(String id) {

        String value = specialty(id);

        return value.equals("Chưa cập nhật")
                ? ""
                : " · " + value;
    }

    private String specialty(String id) {

        String value = get(
                doctors.get(id),
                "specialty"
        );

        return value.isEmpty()
                ? "Chưa cập nhật"
                : value;
    }

    private String department(String id) {

        String value = get(
                doctors.get(id),
                "department"
        );

        return value.isEmpty()
                ? "Chưa cập nhật"
                : value;
    }

    // =========================================
    // 18. CHUAN HOA TRANG THAI
    // =========================================

    private static String normalizeStatus(
            String value
    ) {

        if (value == null) return "unknown";

        String status = value.trim()
                .toLowerCase(Locale.ROOT);

        if ("done".equals(status)) {

            return "completed";
        }

        if ("canceled".equals(status)) {

            return "cancelled";
        }

        return status;
    }

    private static String statusLabel(
            String value
    ) {

        switch (normalizeStatus(value)) {

            case "pending":
                return "Chờ xác nhận";

            case "confirmed":
                return "Đã xác nhận";

            case "completed":
                return "Đã khám";

            case "cancelled":
                return "Đã hủy";

            default:
                return "Không xác định";
        }
    }

    private static int statusColor(
            String value
    ) {

        switch (normalizeStatus(value)) {

            case "pending":
                return 0xFFC49120;

            case "confirmed":
                return TEAL;

            case "completed":
                return 0xFF2563B9;

            case "cancelled":
                return 0xFFD16D78;

            default:
                return MUTED;
        }
    }

    private static int statusBackground(
            String value
    ) {

        switch (normalizeStatus(value)) {

            case "pending":
                return 0xFFFFF5E3;

            case "confirmed":
                return 0xFFE5F8F2;

            case "completed":
                return 0xFFEAF1FF;

            case "cancelled":
                return 0xFFFFEBEB;

            default:
                return LIGHT;
        }
    }

    // =========================================
    // 19. XU LY NGAY GIO
    // =========================================

    private String localDate(String value) {

        if (value == null || value.isEmpty()) {

            return "";
        }

        if (!value.contains("T")) {

            return value.length() >= 10
                    ? value.substring(0, 10)
                    : "";
        }

        Date date = parseDate(value);

        if (date == null) return "";

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.ROOT
                );

        format.setTimeZone(VN);

        return format.format(date);
    }

    private String displayDateTime(String value) {

        if (value == null || value.isEmpty()) {

            return "Chưa cập nhật";
        }

        Date date = parseDate(value);

        if (date == null) return value;

        SimpleDateFormat format =
                new SimpleDateFormat(
                        value.contains("T")
                                ? "HH:mm · dd/MM/yyyy"
                                : "dd/MM/yyyy",
                        new Locale("vi", "VN")
                );

        format.setTimeZone(VN);

        return format.format(date);
    }

    private String formatBirthDate(String value) {

        if (value != null
                && value.length() >= 10
                && value.charAt(4) == '-') {

            return value.substring(8, 10)
                    + "/"
                    + value.substring(5, 7)
                    + "/"
                    + value.substring(0, 4);
        }

        return value == null
                ? "Chưa cập nhật"
                : value;
    }

    private String genderLabel(String value) {

        if (value == null) {

            return "Chưa cập nhật";
        }

        switch (value.toLowerCase(Locale.ROOT)) {

            case "male":
            case "nam":
                return "Nam";

            case "female":
            case "nữ":
            case "nu":
                return "Nữ";

            case "other":
            case "khác":
            case "khac":
                return "Khác";

            default:
                return "Chưa cập nhật";
        }
    }

    private Date parseDate(String value) {

        if (value == null
                || value.trim().isEmpty()) {

            return null;
        }

        String normalized = value.trim()
                .replaceAll(
                        "\\.(\\d{3})\\d+",
                        ".$1"
                );

        String[] patterns = {

                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
        };

        for (String pattern : patterns) {

            SimpleDateFormat formatter =
                    new SimpleDateFormat(
                            pattern,
                            Locale.ROOT
                    );

            formatter.setTimeZone(VN);
            formatter.setLenient(false);

            ParsePosition position =
                    new ParsePosition(0);

            Date date = formatter.parse(
                    normalized,
                    position
            );

            if (date != null
                    && position.getIndex()
                    == normalized.length()) {

                return date;
            }
        }

        return null;
    }

    // =========================================
    // 20. XU LY JSON
    // =========================================

    private JsonObject toJson(Object model) {

        JsonElement element =
                gson.toJsonTree(model);

        return element != null
                && element.isJsonObject()
                ? element.getAsJsonObject()
                : new JsonObject();
    }

    private static String get(
            JsonObject object,
            String... keys
    ) {

        if (object == null) return "";

        for (String key : keys) {

            JsonElement element =
                    object.get(key);

            if (element != null
                    && !element.isJsonNull()
                    && element.isJsonPrimitive()) {

                return element.getAsString().trim();
            }
        }

        return "";
    }

    // =========================================
    // 21. CAC HAM TAO GIAO DIEN
    // =========================================

    private LinearLayout column() {

        LinearLayout view =
                new LinearLayout(activity);

        view.setOrientation(
                LinearLayout.VERTICAL
        );

        return view;
    }

    private LinearLayout row() {

        LinearLayout view =
                new LinearLayout(activity);

        view.setOrientation(
                LinearLayout.HORIZONTAL
        );

        view.setGravity(
                Gravity.CENTER_VERTICAL
        );

        return view;
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view =
                new TextView(activity);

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

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int top
    ) {

        TextView view = text(
                value,
                size,
                color,
                bold
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        params.topMargin = dp(top);

        parent.addView(view, params);
    }

    private void section(
            LinearLayout parent,
            String title
    ) {

        addText(
                parent,
                title,
                10,
                MUTED,
                true,
                2
        );
    }

    private void divider(
            LinearLayout parent,
            int top
    ) {

        divider(parent, top, 18);
    }

    private void divider(
            LinearLayout parent,
            int top,
            int bottom
    ) {

        View line = new View(activity);

        line.setBackgroundColor(BORDER);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                );

        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);

        parent.addView(line, params);
    }

    private GradientDrawable rounded(
            int fill,
            int stroke,
            int radius
    ) {

        return rounded(fill, stroke, radius, 1f);
    }

    private GradientDrawable rounded(
            int fill,
            int stroke,
            int radius,
            float strokeDp
    ) {

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(fill);

        shape.setCornerRadius(
                dp(radius)
        );

        shape.setStroke(
                dp(strokeDp),
                stroke
        );

        return shape;
    }

    private static void setClick(
            View view,
            Runnable action
    ) {

        if (view != null) {

            view.setOnClickListener(
                    v -> action.run()
            );
        }
    }

    private static TextView findTextStartingWith(
            View root,
            String prefix
    ) {

        if (root instanceof TextView) {

            TextView value =
                    (TextView) root;

            if (value.getText() != null
                    && value.getText()
                    .toString()
                    .startsWith(prefix)) {

                return value;
            }
        }

        if (root instanceof ViewGroup) {

            ViewGroup group =
                    (ViewGroup) root;

            for (int i = 0;
                 i < group.getChildCount();
                 i++) {

                TextView result =
                        findTextStartingWith(
                                group.getChildAt(i),
                                prefix
                        );

                if (result != null) {

                    return result;
                }
            }
        }

        return null;
    }

    private void showMessage(String message) {

        list.removeAllViews();

        if (emptyView != null) {

            emptyView.setVisibility(
                    View.VISIBLE
            );

            emptyView.setText(message);
        }

        if (total != null) {

            total.setText("—");
        }

        if (footer != null) {

            footer.setText(message);
        }
    }

    private static String shortId(String value) {

        if (value == null || value.isEmpty()) {

            return "—";
        }

        return value.length() <= 8
                ? value.toUpperCase(Locale.ROOT)
                : value.substring(0, 8)
                .toUpperCase(Locale.ROOT);
    }

    private int dp(float value) {

        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private boolean isActive() {

        return !activity.isFinishing()
                && !activity.isDestroyed()
                && list.getParent() != null;
    }
}package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.Normalizer;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminAppointmentsUi {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF81918E;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int WHITE = Color.WHITE;
    private static final int LIGHT = 0xFFF4FAF7;

    private static final TimeZone VN =
            TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private final Activity activity;
    private final View root;
    private final LinearLayout list;

    private final Gson gson = new Gson();

    private final List<JsonObject> appointments =
            new ArrayList<>();

    private final Map<String, JsonObject> patients =
            new HashMap<>();

    private final Map<String, JsonObject> doctors =
            new HashMap<>();

    private TextView dateButton;
    private TextView doctorButton;
    private TextView departmentButton;

    private TextView allChip;
    private TextView pendingChip;
    private TextView confirmedChip;
    private TextView doneChip;
    private TextView cancelledChip;

    private TextView total;
    private TextView footer;
    private TextView emptyView;
    private TextView pageView;

    private String statusFilter = "all";
    private String dateFilter = "";
    private String doctorFilter = "";
    private String departmentFilter = "";

    private boolean loaded = false;

    private AdminAppointmentsUi(
            Activity activity,
            View root,
            LinearLayout list
    ) {
        this.activity = activity;
        this.root = root;
        this.list = list;
    }

    // =========================================
    // 1. KHOI TAO GIAO DIEN
    // =========================================

    public static void bind(Activity activity, View root) {

        View first = root.findViewById(
                R.id.appointmentCardMinhAnh
        );

        View second = root.findViewById(
                R.id.appointmentCardQuocHuy
        );

        if (first == null
                || !(first.getParent() instanceof LinearLayout)) {

            Toast.makeText(
                    activity,
                    "Không tìm thấy vùng lịch hẹn",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        LinearLayout parent =
                (LinearLayout) first.getParent();

        LinearLayout dynamicList =
                new LinearLayout(activity);

        dynamicList.setOrientation(
                LinearLayout.VERTICAL
        );

        parent.addView(
                dynamicList,
                parent.indexOfChild(first),
                new LinearLayout.LayoutParams(-1, -2)
        );

        first.setVisibility(View.GONE);

        if (second != null) {
            second.setVisibility(View.GONE);
        }

        AdminAppointmentsUi ui =
                new AdminAppointmentsUi(
                        activity,
                        root,
                        dynamicList
                );

        ui.setup();
        ui.loadData();
    }

    private void setup() {

        dateButton = root.findViewById(
                R.id.apptFilterDate
        );

        doctorButton = root.findViewById(
                R.id.apptFilterDoctor
        );

        departmentButton = root.findViewById(
                R.id.apptFilterDepartment
        );

        allChip = root.findViewById(
                R.id.apptChipAll
        );

        pendingChip = root.findViewById(
                R.id.apptChipPending
        );

        confirmedChip = root.findViewById(
                R.id.apptChipConfirmed
        );

        doneChip = root.findViewById(
                R.id.apptChipDone
        );

        cancelledChip = root.findViewById(
                R.id.apptChipCancelled
        );

        total = root.findViewById(R.id.apptTotal);

        footer = root.findViewById(
                R.id.apptFooterCount
        );

        emptyView = root.findViewById(
                R.id.apptEmpty
        );

        pageView = findTextStartingWith(
                root,
                "Trang "
        );

        setClick(allChip, () -> setStatus("all"));

        setClick(
                pendingChip,
                () -> setStatus("pending")
        );

        setClick(
                confirmedChip,
                () -> setStatus("confirmed")
        );

        setClick(
                doneChip,
                () -> setStatus("completed")
        );

        setClick(
                cancelledChip,
                () -> setStatus("cancelled")
        );

        setClick(dateButton, this::chooseDate);
        setClick(doctorButton, this::chooseDoctor);
        setClick(departmentButton, this::chooseDepartment);

        updateChips();
    }

    // =========================================
    // 2. TAI DU LIEU TU SUPABASE
    // =========================================

    private void loadData() {

        loaded = false;

        showMessage("Đang tải lịch hẹn...");

        SupabaseClient.getInstance()
                .getApi()
                .getAllAppointments(
                        "id,patient_id,doctor_id,appointment_date,"
                                + "queue_number,status,reason,created_at",
                        "appointment_date.desc"
                )
                .enqueue(new Callback<List<Appointment>>() {

                    @Override
                    public void onResponse(
                            Call<List<Appointment>> call,
                            Response<List<Appointment>> response
                    ) {

                        if (!isActive()) return;

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            showMessage(
                                    "Không tải được lịch hẹn (HTTP "
                                            + response.code() + ")"
                            );

                            return;
                        }

                        appointments.clear();

                        for (Appointment item : response.body()) {

                            if (item != null) {
                                appointments.add(toJson(item));
                            }
                        }

                        loaded = true;

                        renderList();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Appointment>> call,
                            Throwable error
                    ) {

                        if (isActive()) {
                            showMessage(
                                    "Không kết nối được Supabase"
                            );
                        }
                    }
                });

        loadPatients();
        loadDoctors();
    }

    // =========================================
    // 3. TAI DANH SACH BENH NHAN
    // =========================================

    private void loadPatients() {

        SupabaseClient.getInstance()
                .getApi()
                .getAllPatients(
                        "id,profile_id,full_name,date_of_birth,gender,phone",
                        "full_name.asc"
                )
                .enqueue(new Callback<List<Patient>>() {

                    @Override
                    public void onResponse(
                            Call<List<Patient>> call,
                            Response<List<Patient>> response
                    ) {

                        if (!isActive()
                                || !response.isSuccessful()
                                || response.body() == null) {

                            return;
                        }

                        patients.clear();

                        for (Patient model : response.body()) {

                            if (model == null) continue;

                            JsonObject item = toJson(model);

                            String id = get(item, "id");

                            String profileId = get(
                                    item,
                                    "profile_id",
                                    "profileId"
                            );

                            if (!id.isEmpty()) {
                                patients.put(id, item);
                            }

                            if (!profileId.isEmpty()) {
                                patients.put(profileId, item);
                            }
                        }

                        if (loaded) renderList();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Patient>> call,
                            Throwable error
                    ) {
                    }
                });
    }

    // =========================================
    // 4. TAI TOAN BO BAC SI
    // =========================================

    private void loadDoctors() {

        if (doctorButton != null) {
            doctorButton.setEnabled(false);
        }

        if (departmentButton != null) {
            departmentButton.setEnabled(false);
        }

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(
                        "id,full_name,role,specialty,department"
                )
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (!isActive()) return;

                        enableDoctorFilters();

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    activity,
                                    "Không tải được danh sách bác sĩ",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        doctors.clear();

                        for (Profile model : response.body()) {

                            if (model == null) continue;

                            JsonObject item = toJson(model);

                            if ("doctor".equalsIgnoreCase(
                                    get(item, "role")
                            )) {

                                String id = get(item, "id");

                                if (!id.isEmpty()) {
                                    doctors.put(id, item);
                                }
                            }
                        }

                        if (loaded) renderList();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        enableDoctorFilters();

                        Toast.makeText(
                                activity,
                                "Không tải được danh sách bác sĩ",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void enableDoctorFilters() {

        if (doctorButton != null) {
            doctorButton.setEnabled(true);
        }

        if (departmentButton != null) {
            departmentButton.setEnabled(true);
        }
    }

    // =========================================
    // 5. BO LOC TRANG THAI
    // =========================================

    private void setStatus(String value) {

        statusFilter = value;

        updateChips();

        renderList();
    }

    private void updateChips() {

        styleChip(
                allChip,
                "all".equals(statusFilter),
                TEAL,
                0xFFDDF8EF
        );

        styleChip(
                pendingChip,
                "pending".equals(statusFilter),
                0xFFC49120,
                0xFFFFF5E3
        );

        styleChip(
                confirmedChip,
                "confirmed".equals(statusFilter),
                TEAL,
                0xFFE5F8F2
        );

        styleChip(
                doneChip,
                "completed".equals(statusFilter),
                0xFF2563B9,
                0xFFEAF1FF
        );

        styleChip(
                cancelledChip,
                "cancelled".equals(statusFilter),
                0xFFD16D78,
                0xFFFFEBEB
        );
    }

    private void styleChip(
            TextView chip,
            boolean selected,
            int foreground,
            int selection
    ) {

        if (chip == null) return;

        chip.setBackground(
                rounded(
                        selected ? selection : WHITE,
                        selected ? foreground : BORDER,
                        20
                )
        );

        chip.setTextColor(foreground);

        chip.setGravity(Gravity.CENTER);

        chip.setTypeface(
                null,
                selected
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );
    }

    // =========================================
    // 6. LOC THEO NGAY
    // =========================================

    private void chooseDate() {

        showOptions(
                "Lọc theo ngày",
                new String[]{
                        "Tất cả ngày",
                        "Chọn một ngày"
                },
                dateFilter.isEmpty() ? 0 : 1,
                index -> {

                    if (index == 0) {

                        dateFilter = "";

                        if (dateButton != null) {
                            dateButton.setText("Ngày  ⌄");
                        }

                        renderList();

                        return;
                    }

                    Calendar now =
                            Calendar.getInstance(VN);

                    new DatePickerDialog(
                            activity,
                            (picker, year, month, day) -> {

                                dateFilter = String.format(
                                        Locale.ROOT,
                                        "%04d-%02d-%02d",
                                        year,
                                        month + 1,
                                        day
                                );

                                if (dateButton != null) {

                                    dateButton.setText(
                                            String.format(
                                                    Locale.ROOT,
                                                    "%02d/%02d ⌄",
                                                    day,
                                                    month + 1
                                            )
                                    );
                                }

                                renderList();
                            },
                            now.get(Calendar.YEAR),
                            now.get(Calendar.MONTH),
                            now.get(Calendar.DAY_OF_MONTH)
                    ).show();
                }
        );
    }

    // =========================================
    // 7. LOC TOAN BO BAC SI
    // =========================================

    private void chooseDoctor() {

        LinkedHashMap<String, String> choices =
                new LinkedHashMap<>();

        choices.put("", "Tất cả bác sĩ");

        List<String> doctorIds =
                new ArrayList<>(doctors.keySet());

        // Sap xep theo ten bac si
        Collections.sort(
                doctorIds,
                (a, b) -> normalizeSearch(doctorName(a))
                        .compareTo(
                                normalizeSearch(doctorName(b))
                        )
        );

        for (String id : doctorIds) {

            if (!id.isEmpty()) {
                choices.put(id, doctorName(id));
            }
        }

        String[] ids =
                choices.keySet().toArray(new String[0]);

        String[] labels =
                choices.values().toArray(new String[0]);

        showOptions(
                "Lọc theo bác sĩ",
                labels,
                indexOf(ids, doctorFilter),
                index -> {

                    doctorFilter = ids[index];

                    if (doctorButton != null) {

                        doctorButton.setText(
                                index == 0
                                        ? "Bác sĩ  ⌄"
                                        : labels[index] + "  ⌄"
                        );

                        doctorButton.setSingleLine(true);

                        doctorButton.setEllipsize(
                                TextUtils.TruncateAt.END
                        );
                    }

                    renderList();
                }
        );
    }

    // =========================================
    // 8. LOC THEO KHOA
    // =========================================

    private void chooseDepartment() {

        LinkedHashMap<String, String> choices =
                new LinkedHashMap<>();

        choices.put("", "Tất cả khoa");

        List<String> departments =
                new ArrayList<>();

        // Lay khoa tu toan bo danh sach bac si
        for (JsonObject doctor : doctors.values()) {

            String value = get(doctor, "department");

            if (!value.isEmpty()
                    && !departments.contains(value)) {

                departments.add(value);
            }
        }

        Collections.sort(
                departments,
                (a, b) -> normalizeSearch(a)
                        .compareTo(normalizeSearch(b))
        );

        for (String department : departments) {

            choices.put(department, department);
        }

        String[] ids =
                choices.keySet().toArray(new String[0]);

        String[] labels =
                choices.values().toArray(new String[0]);

        showOptions(
                "Lọc theo khoa",
                labels,
                indexOf(ids, departmentFilter),
                index -> {

                    departmentFilter = ids[index];

                    if (departmentButton != null) {

                        departmentButton.setText(
                                index == 0
                                        ? "Khoa  ⌄"
                                        : labels[index] + "  ⌄"
                        );

                        departmentButton.setSingleLine(true);

                        departmentButton.setEllipsize(
                                TextUtils.TruncateAt.END
                        );
                    }

                    renderList();
                }
        );
    }

    private interface OnOptionSelected {

        void onSelected(int index);
    }

    private int indexOf(String[] ids, String value) {

        for (int i = 0; i < ids.length; i++) {

            if (ids[i].equals(value)) {
                return i;
            }
        }

        return 0;
    }

    // =========================================
    // 9. POPUP LUA CHON CO TIM KIEM
    // =========================================

    private void showOptions(
            String title,
            String[] options,
            int selected,
            OnOptionSelected callback
    ) {

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        boolean searchable =
                title.equals("Lọc theo bác sĩ")
                        || title.equals("Lọc theo khoa");

        LinearLayout panel = column();

        panel.setPadding(
                dp(18),
                dp(18),
                dp(18),
                dp(14)
        );

        panel.setBackground(
                rounded(WHITE, WHITE, 20)
        );

        panel.setClipToOutline(true);
        panel.setFocusable(true);
        panel.setFocusableInTouchMode(true);

        // -------------------------------------
        // TIEU DE POPUP
        // -------------------------------------

        LinearLayout head = row();

        TextView heading =
                text(title, 18, DARK, true);

        head.addView(
                heading,
                new LinearLayout.LayoutParams(
                        0, -2, 1f
                )
        );

        TextView close =
                text("×", 25, MUTED, false);

        close.setGravity(Gravity.CENTER);

        head.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(34),
                        dp(34)
                )
        );

        panel.addView(head);

        // -------------------------------------
        // THANH TIM KIEM
        // -------------------------------------

        LinearLayout searchBox = row();

        searchBox.setPadding(
                dp(12),
                0,
                dp(10),
                0
        );

        searchBox.setBackground(
                rounded(LIGHT, BORDER, 12)
        );

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(48)
                );

        searchParams.topMargin = dp(14);

        TextView searchIcon =
                text("⌕", 25, MUTED, false);

        searchIcon.setGravity(Gravity.CENTER);

        searchBox.addView(
                searchIcon,
                new LinearLayout.LayoutParams(
                        dp(28),
                        -1
                )
        );

        EditText searchInput =
                new EditText(activity);

        searchInput.setSingleLine(true);
        searchInput.setTextSize(14);
        searchInput.setTextColor(DARK);
        searchInput.setHintTextColor(MUTED);

        searchInput.setBackgroundColor(
                Color.TRANSPARENT
        );

        searchInput.setPadding(
                dp(7),
                0,
                dp(5),
                0
        );

        searchInput.setInputType(
                InputType.TYPE_CLASS_TEXT
        );

        searchInput.setHint(
                title.equals("Lọc theo bác sĩ")
                        ? "Tìm tên bác sĩ..."
                        : "Tìm tên khoa..."
        );

        searchBox.addView(
                searchInput,
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1f
                )
        );

        TextView clearSearch =
                text("×", 22, MUTED, false);

        clearSearch.setGravity(Gravity.CENTER);
        clearSearch.setVisibility(View.GONE);

        searchBox.addView(
                clearSearch,
                new LinearLayout.LayoutParams(
                        dp(30),
                        -1
                )
        );

        if (searchable) {

            panel.addView(
                    searchBox,
                    searchParams
            );
        }

        clearSearch.setOnClickListener(
                v -> searchInput.setText("")
        );

        // -------------------------------------
        // SO LUONG KET QUA
        // -------------------------------------

        TextView resultCount =
                text("", 11, MUTED, false);

        LinearLayout.LayoutParams countParams =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        countParams.topMargin = dp(12);
        countParams.bottomMargin = dp(4);

        if (searchable) {

            panel.addView(
                    resultCount,
                    countParams
            );
        }

        // -------------------------------------
        // DANH SACH CO THE CUON
        // -------------------------------------

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setVerticalScrollBarEnabled(true);
        scroll.setFillViewport(false);

        LinearLayout body = column();

        body.setPadding(
                0,
                dp(10),
                0,
                dp(4)
        );

        scroll.addView(body);

        panel.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1f
                )
        );

        // Chuan hoa truoc de tranh xu ly lap lai
        String[] searchLabels =
                new String[options.length];

        for (int i = 0; i < options.length; i++) {

            searchLabels[i] =
                    normalizeSearch(options[i]);
        }

        // -------------------------------------
        // HIEN THI KET QUA TIM KIEM
        // -------------------------------------

        Runnable renderOptions = () -> {

            body.removeAllViews();

            String keyword = searchable
                    ? normalizeSearch(
                    searchInput.getText().toString()
            )
                    : "";

            int count = 0;

            for (int i = 0; i < options.length; i++) {

                if (!searchLabels[i].contains(keyword)) {
                    continue;
                }

                final int index = i;

                final boolean active =
                        i == selected;

                count++;

                LinearLayout option = row();

                option.setPadding(
                        dp(13),
                        0,
                        dp(13),
                        0
                );

                option.setBackground(
                        rounded(
                                active
                                        ? 0xFFE5F7F1
                                        : WHITE,
                                active
                                        ? TEAL
                                        : BORDER,
                                11
                        )
                );

                TextView name = text(
                        options[i],
                        14,
                        active ? TEAL : DARK,
                        active
                );

                name.setMaxLines(2);

                name.setEllipsize(
                        TextUtils.TruncateAt.END
                );

                option.addView(
                        name,
                        new LinearLayout.LayoutParams(
                                0,
                                -2,
                                1f
                        )
                );

                if (active) {

                    TextView check =
                            text("✓", 18, TEAL, true);

                    option.addView(check);
                }

                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(
                                -1,
                                dp(48)
                        );

                lp.bottomMargin = dp(8);

                body.addView(option, lp);

                option.setOnClickListener(v -> {

                    dialog.dismiss();

                    callback.onSelected(index);
                });
            }

            resultCount.setText(
                    count + " lựa chọn"
            );

            // Khong tim thay ket qua
            if (count == 0) {

                TextView emptyIcon =
                        text("⌕", 38, MUTED, false);

                emptyIcon.setGravity(Gravity.CENTER);

                LinearLayout.LayoutParams iconParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                iconParams.topMargin = dp(20);

                body.addView(
                        emptyIcon,
                        iconParams
                );

                TextView emptyTitle = text(
                        "Không tìm thấy kết quả",
                        14,
                        DARK,
                        true
                );

                emptyTitle.setGravity(Gravity.CENTER);

                LinearLayout.LayoutParams emptyParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                emptyParams.topMargin = dp(8);

                body.addView(
                        emptyTitle,
                        emptyParams
                );

                TextView emptyDescription = text(
                        "Hãy thử nhập từ khóa khác",
                        12,
                        MUTED,
                        false
                );

                emptyDescription.setGravity(
                        Gravity.CENTER
                );

                LinearLayout.LayoutParams descParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                descParams.topMargin = dp(6);

                body.addView(
                        emptyDescription,
                        descParams
                );
            }

            scroll.scrollTo(0, 0);
        };

        // -------------------------------------
        // TIM KIEM NGAY KHI NHAP
        // -------------------------------------

        searchInput.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {

                        clearSearch.setVisibility(
                                s.length() > 0
                                        ? View.VISIBLE
                                        : View.GONE
                        );

                        renderOptions.run();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                }
        );

        renderOptions.run();

        // -------------------------------------
        // HIEN THI POPUP
        // -------------------------------------

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        dialog.setContentView(panel);

        panel.requestFocus();

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.setGravity(Gravity.CENTER);

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            window.setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_ALWAYS_HIDDEN
                            |
                            WindowManager.LayoutParams
                                    .SOFT_INPUT_ADJUST_RESIZE
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.5f;

            window.setAttributes(params);

            int w = activity.getResources()
                    .getDisplayMetrics().widthPixels;

            int h = activity.getResources()
                    .getDisplayMetrics().heightPixels;

            int desiredHeight;

            if (searchable) {

                desiredHeight = dp(
                        180 + 56 * Math.max(
                                3,
                                Math.min(options.length, 8)
                        )
                );

            } else {

                desiredHeight = dp(
                        90 + 56 * options.length
                );
            }

            window.setLayout(
                    Math.min(w - dp(36), dp(410)),
                    Math.min(
                            desiredHeight,
                            (int) (h * 0.72f)
                    )
            );
        }
    }

    // =========================================
    // 10. TIM KIEM TIENG VIET KHONG DAU
    // =========================================

    private String normalizeSearch(String value) {

        if (value == null) return "";

        String normalized = Normalizer.normalize(
                value.trim().toLowerCase(Locale.ROOT),
                Normalizer.Form.NFD
        );

        normalized = normalized.replaceAll(
                "\\p{M}+",
                ""
        );

        normalized = normalized.replace(
                "đ",
                "d"
        );

        normalized = normalized.replaceAll(
                "\\s+",
                " "
        );

        return normalized;
    }

    // =========================================
    // 11. KIEM TRA CAC BO LOC
    // =========================================

    private boolean matches(JsonObject appointment) {

        String status = normalizeStatus(
                get(appointment, "status")
        );

        if (!"all".equals(statusFilter)
                && !statusFilter.equals(status)) {

            return false;
        }

        String doctorId = get(
                appointment,
                "doctor_id",
                "doctorId"
        );

        if (!doctorFilter.isEmpty()
                && !doctorFilter.equals(doctorId)) {

            return false;
        }

        String date = get(
                appointment,
                "appointment_date",
                "appointmentDate"
        );

        if (!dateFilter.isEmpty()
                && !dateFilter.equals(localDate(date))) {

            return false;
        }

        if (!departmentFilter.isEmpty()) {

            JsonObject doctor =
                    doctors.get(doctorId);

            if (!departmentFilter.equals(
                    get(doctor, "department")
            )) {

                return false;
            }
        }

        return true;
    }

    // =========================================
    // 12. HIEN THI DANH SACH LICH HEN
    // =========================================

    private void renderList() {

        if (!loaded || !isActive()) return;

        list.removeAllViews();

        int count = 0;

        for (JsonObject item : appointments) {

            if (!matches(item)) continue;

            list.addView(createCard(item));

            count++;
        }

        if (emptyView != null) {

            emptyView.setVisibility(
                    count == 0
                            ? View.VISIBLE
                            : View.GONE
            );

            emptyView.setText(
                    "Không có lịch hẹn phù hợp"
            );
        }

        if (total != null) {

            total.setText(
                    count + " lịch hẹn"
            );
        }

        if (footer != null) {

            footer.setText(
                    "Hiển thị " + count
                            + " trong "
                            + appointments.size()
                            + " lịch hẹn"
            );
        }

        if (pageView != null) {

            pageView.setText("Trang 1/1");
        }
    }

    // =========================================
    // 13. TAO THE LICH HEN
    // =========================================

    private View createCard(JsonObject item) {

        String id = get(item, "id");

        String patientId = get(
                item,
                "patient_id",
                "patientId"
        );

        String doctorId = get(
                item,
                "doctor_id",
                "doctorId"
        );

        String status = get(item, "status");

        String date = get(
                item,
                "appointment_date",
                "appointmentDate"
        );

        LinearLayout card = column();

        card.setPadding(
                dp(14),
                dp(14),
                dp(14),
                dp(14)
        );

        card.setBackground(
                rounded(WHITE, BORDER, 14)
        );

        card.setElevation(dp(1));

        LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        cp.topMargin = dp(10);

        card.setLayoutParams(cp);

        LinearLayout head = row();

        head.addView(
                text(
                        "Mã LH · " + shortId(id),
                        11,
                        MUTED,
                        false
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        head.addView(statusBadge(status));

        card.addView(head);

        addText(
                card,
                "Bệnh nhân",
                11,
                MUTED,
                false,
                12
        );

        addText(
                card,
                patientName(patientId),
                16,
                DARK,
                true,
                4
        );

        addText(
                card,
                doctorName(doctorId)
                        + specialtySuffix(doctorId),
                12,
                MUTED,
                false,
                8
        );

        addText(
                card,
                "◷  " + displayDateTime(date),
                12,
                TEAL,
                false,
                9
        );

        LinearLayout detailButton = row();

        detailButton.setPadding(
                dp(12),
                0,
                dp(12),
                0
        );

        detailButton.setBackground(
                rounded(LIGHT, BORDER, 10)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(42)
                );

        buttonParams.topMargin = dp(14);

        card.addView(
                detailButton,
                buttonParams
        );

        TextView detailText = text(
                "Xem chi tiết",
                12,
                TEAL,
                true
        );

        detailText.setGravity(Gravity.CENTER);

        detailButton.addView(
                detailText,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        detailButton.addView(
                text("›", 22, TEAL, true)
        );

        View.OnClickListener open =
                v -> showDetails(item);

        detailButton.setOnClickListener(open);
        card.setOnClickListener(open);

        return card;
    }

    private TextView statusBadge(String status) {

        TextView badge = text(
                "",
                11,
                MUTED,
                true
        );

        badge.setGravity(Gravity.CENTER);

        badge.setPadding(
                dp(10),
                dp(6),
                dp(10),
                dp(6)
        );

        applyStatusBadge(badge, status);

        return badge;
    }

    private void applyStatusBadge(
            TextView badge,
            String status
    ) {

        int bg = statusBackground(status);

        badge.setText(statusLabel(status));

        badge.setTextColor(statusColor(status));

        badge.setBackground(
                rounded(bg, bg, 12)
        );
    }

    // =========================================
    // 14. CHI TIET LICH HEN
    // =========================================

    private void showDetails(JsonObject appointment) {

        if (!isActive()) return;

        String id = get(appointment, "id");

        String patientId = get(
                appointment,
                "patient_id",
                "patientId"
        );

        String doctorId = get(
                appointment,
                "doctor_id",
                "doctorId"
        );

        String status = get(
                appointment,
                "status"
        );

        String queue = get(
                appointment,
                "queue_number",
                "queueNumber"
        );

        String reason = get(
                appointment,
                "reason"
        );

        String dateTime = displayDateTime(
                get(
                        appointment,
                        "appointment_date",
                        "appointmentDate"
                )
        );

        JsonObject patient =
                patients.get(patientId);

        LinearLayout modal = column();

        modal.setBackground(
                rounded(WHITE, WHITE, 22)
        );

        modal.setClipToOutline(true);

        // -------------------------------------
        // TIEU DE
        // -------------------------------------

        LinearLayout header = row();

        header.setPadding(
                dp(20),
                dp(16),
                dp(20),
                dp(12)
        );

        header.addView(
                text(
                        "Chi tiết lịch hẹn",
                        20,
                        DARK,
                        true
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        TextView close =
                text("×", 25, MUTED, false);

        close.setGravity(Gravity.CENTER);

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(32),
                        dp(32)
                )
        );

        modal.addView(header);

        // Duong phan cach co dinh duoi header
        View headerDivider = new View(activity);
        headerDivider.setBackgroundColor(BORDER);
        LinearLayout.LayoutParams hdParams =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                );
        hdParams.leftMargin = dp(20);
        hdParams.rightMargin = dp(20);
        modal.addView(headerDivider, hdParams);

        // -------------------------------------
        // NOI DUNG CO THE CUON
        // -------------------------------------

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        LinearLayout content = column();

        content.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(18)
        );

        final String[] currentStatus = { status };

        LinearLayout meta = row();

        meta.addView(
                text(
                        "Mã LH · " + shortId(id),
                        11,
                        MUTED,
                        false
                ),
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        TextView modalStatusBadge =
                statusBadge(currentStatus[0]);

        meta.addView(modalStatusBadge);

        content.addView(meta);

        divider(content, 14, 14);

        // -------------------------------------
        // THONG TIN BENH NHAN
        // -------------------------------------

        section(
                content,
                "THÔNG TIN BỆNH NHÂN"
        );

        addPatientLine(
                content,
                patientName(patientId),
                17,
                DARK,
                true,
                10
        );

        String dob = get(
                patient,
                "date_of_birth",
                "dateOfBirth"
        );

        String gender = genderLabel(
                get(patient, "gender")
        );

        int age = calculateAge(dob);

        String bio = dob.isEmpty()
                ? "Ngày sinh: Chưa cập nhật"
                : formatBirthDate(dob);

        bio += " · " + gender;

        if (age >= 0) {

            bio += " · " + age + " tuổi";
        }

        addPatientLine(
                content,
                bio,
                13,
                MUTED,
                false,
                8
        );

        String phone = get(
                patient,
                "phone"
        );

        addPatientLine(
                content,
                "Điện thoại: "
                        + (
                        phone.isEmpty()
                                ? "Chưa cập nhật"
                                : formatPhone(phone)
                ),
                14,
                DARK,
                false,
                8
        );

        addPatientLine(
                content,
                "Mã bệnh nhân: " + shortId(patientId),
                12,
                MUTED,
                false,
                8
        );

        if (!queue.isEmpty()) {

            addPatientLine(
                    content,
                    "STT khám: " + queue,
                    12,
                    MUTED,
                    false,
                    6
            );
        }

        divider(content, 16, 14);

        // -------------------------------------
        // BAC SI PHU TRACH
        // -------------------------------------

        section(
                content,
                "BÁC SĨ PHỤ TRÁCH"
        );

        addText(
                content,
                doctorName(doctorId),
                17,
                DARK,
                true,
                10
        );

        addText(
                content,
                specialty(doctorId)
                        + " · "
                        + department(doctorId),
                12,
                MUTED,
                false,
                6
        );

        // -------------------------------------
        // THOI GIAN VA DIA DIEM
        // -------------------------------------

        LinearLayout timeRow = row();

        LinearLayout.LayoutParams trp =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        trp.topMargin = dp(16);

        content.addView(timeRow, trp);

        LinearLayout timeCol = column();

        LinearLayout locationCol = column();

        timeRow.addView(
                timeCol,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        timeRow.addView(
                locationCol,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1f
                )
        );

        addText(
                timeCol,
                "GIỜ KHÁM",
                10,
                MUTED,
                false,
                0
        );

        addText(
                timeCol,
                dateTime,
                12,
                TEAL,
                true,
                7
        );

        addText(
                locationCol,
                "ĐỊA ĐIỂM",
                10,
                MUTED,
                false,
                0
        );

        addText(
                locationCol,
                "Chưa cập nhật",
                12,
                DARK,
                true,
                7
        );

        divider(content, 16, 14);

        // -------------------------------------
        // TRIEU CHUNG VA LY DO KHAM
        // -------------------------------------

        section(
                content,
                "TRIỆU CHỨNG / LÝ DO KHÁM"
        );

        addText(
                content,
                reason.isEmpty()
                        ? "Chưa cập nhật"
                        : reason,
                13,
                DARK,
                false,
                8
        );

        // -------------------------------------
        // TRANG THAI LICH HEN
        // -------------------------------------

        addText(
                content,
                "Trạng thái lịch hẹn",
                14,
                DARK,
                true,
                18
        );

        LinearLayout row1 = row();

        LinearLayout row2 = row();

        LinearLayout.LayoutParams p1 =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(44)
                );

        p1.topMargin = dp(12);

        content.addView(row1, p1);

        LinearLayout.LayoutParams p2 =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(44)
                );

        p2.topMargin = dp(10);

        content.addView(row2, p2);

        TextView statusNotice = text(
                "",
                11,
                MUTED,
                false
        );

        statusNotice.setGravity(Gravity.CENTER);
        statusNotice.setVisibility(View.GONE);

        LinearLayout.LayoutParams noticeParams =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        noticeParams.topMargin = dp(10);

        content.addView(statusNotice, noticeParams);

        final String[] statusValues = {
                "pending",
                "confirmed",
                "completed",
                "cancelled"
        };

        final TextView[] statusButtons =
                new TextView[statusValues.length];

        final boolean[] updating = { false };

        final AlertDialog[] dialogHolder =
                new AlertDialog[1];

        Runnable refreshStatusButtons = () -> {

            for (int i = 0; i < statusValues.length; i++) {

                styleStatusButton(
                        statusButtons[i],
                        statusValues[i],
                        currentStatus[0]
                );
            }
        };

        for (int i = 0; i < statusValues.length; i++) {

            final String targetStatus = statusValues[i];

            LinearLayout targetRow =
                    i < 2 ? row1 : row2;

            TextView button =
                    createStatusButton(targetRow);

            statusButtons[i] = button;

            button.setOnClickListener(v -> {

                if (updating[0]) {
                    return;
                }

                if (targetStatus.equals(
                        normalizeStatus(currentStatus[0])
                )) {
                    return;
                }

                if (id.isEmpty()) {

                    Toast.makeText(
                            activity,
                            "Không tìm thấy mã lịch hẹn để cập nhật",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                updating[0] = true;

                setStatusButtonsEnabled(
                        statusButtons,
                        false
                );

                statusNotice.setText(
                        "Đang cập nhật trạng thái..."
                );
                statusNotice.setTextColor(MUTED);
                statusNotice.setVisibility(View.VISIBLE);

                scroll.post(() ->
                        scroll.fullScroll(View.FOCUS_DOWN)
                );

                JsonObject payload = new JsonObject();
                payload.addProperty("status", targetStatus);

                SupabaseClient.getInstance()
                        .getApi()
                        .updateAdminAppointmentStatus(
                                "eq." + id,
                                payload
                        )
                        .enqueue(new Callback<List<JsonObject>>() {

                            @Override
                            public void onResponse(
                                    Call<List<JsonObject>> call,
                                    Response<List<JsonObject>> response
                            ) {

                                if (!isActive()) return;

                                updating[0] = false;

                                boolean dialogOpen =
                                        dialogHolder[0] != null
                                                && dialogHolder[0].isShowing();

                                if (dialogOpen) {
                                    setStatusButtonsEnabled(
                                            statusButtons,
                                            true
                                    );
                                }

                                if (!response.isSuccessful()) {

                                    String errorText =
                                            readErrorMessage(response);

                                    if (dialogOpen) {
                                        statusNotice.setText(
                                                "Không cập nhật được: "
                                                        + errorText
                                        );
                                        statusNotice.setTextColor(0xFFD16D78);
                                        statusNotice.setVisibility(
                                                View.VISIBLE
                                        );
                                        scroll.post(() ->
                                                scroll.fullScroll(
                                                        View.FOCUS_DOWN
                                                )
                                        );
                                    }

                                    Toast.makeText(
                                            activity,
                                            "Cập nhật trạng thái thất bại ("
                                                    + errorText
                                                    + ")",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    return;
                                }

                                if (response.body() == null
                                        || response.body().isEmpty()) {

                                    if (dialogOpen) {
                                        statusNotice.setText(
                                                "Không có bản ghi được cập nhật "
                                                        + "(kiểm tra quyền Supabase/RLS)"
                                        );
                                        statusNotice.setTextColor(0xFFD16D78);
                                        statusNotice.setVisibility(
                                                View.VISIBLE
                                        );
                                        scroll.post(() ->
                                                scroll.fullScroll(
                                                        View.FOCUS_DOWN
                                                )
                                        );
                                    }

                                    Toast.makeText(
                                            activity,
                                            "Chưa lưu được thay đổi lên Supabase",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    return;
                                }

                                JsonObject updated =
                                        response.body().get(0);

                                String savedStatus = updated == null
                                        ? ""
                                        : get(updated, "status");

                                if (savedStatus.isEmpty()) {
                                    savedStatus = targetStatus;
                                }

                                currentStatus[0] = savedStatus;
                                appointment.addProperty(
                                        "status",
                                        savedStatus
                                );

                                if (dialogOpen) {
                                    applyStatusBadge(
                                            modalStatusBadge,
                                            savedStatus
                                    );
                                    refreshStatusButtons.run();
                                    statusNotice.setText(
                                            "Đã cập nhật: "
                                                    + statusLabel(savedStatus)
                                    );
                                    statusNotice.setTextColor(TEAL);
                                    statusNotice.setVisibility(View.VISIBLE);
                                    scroll.post(() ->
                                            scroll.fullScroll(
                                                    View.FOCUS_DOWN
                                            )
                                    );
                                }

                                renderList();

                                Toast.makeText(
                                        activity,
                                        "Đã cập nhật trạng thái: "
                                                + statusLabel(savedStatus),
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<JsonObject>> call,
                                    Throwable error
                            ) {

                                if (!isActive()) return;

                                updating[0] = false;

                                if (dialogHolder[0] != null
                                        && dialogHolder[0].isShowing()) {
                                    setStatusButtonsEnabled(
                                            statusButtons,
                                            true
                                    );
                                    statusNotice.setText(
                                            "Lỗi kết nối Supabase, vui lòng thử lại"
                                    );
                                    statusNotice.setTextColor(0xFFD16D78);
                                    statusNotice.setVisibility(View.VISIBLE);
                                    scroll.post(() ->
                                            scroll.fullScroll(
                                                    View.FOCUS_DOWN
                                            )
                                    );
                                }

                                Toast.makeText(
                                        activity,
                                        "Lỗi kết nối Supabase",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
            });
        }

        refreshStatusButtons.run();

        scroll.addView(content);

        modal.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1f
                )
        );

        // -------------------------------------
        // FOOTER CO DINH
        // -------------------------------------

        View footerDivider = new View(activity);
        footerDivider.setBackgroundColor(BORDER);
        modal.addView(
                footerDivider,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                )
        );

        LinearLayout footerPanel = column();

        footerPanel.setPadding(
                dp(20),
                dp(10),
                dp(20),
                dp(16)
        );

        footerPanel.setBackgroundColor(WHITE);

        TextView done = text(
                "Hoàn tất",
                14,
                WHITE,
                true
        );

        done.setGravity(Gravity.CENTER);

        done.setBackground(
                rounded(TEAL, TEAL, 11)
        );

        footerPanel.addView(
                done,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(48)
                )
        );

        modal.addView(footerPanel);

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(modal)
                        .create();

        dialogHolder[0] = dialog;

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        done.setOnClickListener(
                v -> dialog.dismiss()
        );

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.setGravity(Gravity.CENTER);

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.55f;

            window.setAttributes(params);

            int w = activity.getResources()
                    .getDisplayMetrics().widthPixels;

            int h = activity.getResources()
                    .getDisplayMetrics().heightPixels;

            window.setLayout(
                    Math.min(
                            w - dp(28),
                            dp(440)
                    ),
                    Math.min(
                            (int) (h * 0.91f),
                            dp(840)
                    )
            );
        }
    }

    // =========================================
    // 15. THONG TIN BENH NHAN
    // =========================================

    private void addPatientLine(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int top
    ) {

        TextView line = text(
                value,
                size,
                color,
                bold
        );

        line.setLineSpacing(
                dp(3),
                1f
        );

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        lp.topMargin = dp(top);

        parent.addView(line, lp);
    }

    private int calculateAge(String dob) {

        if (dob == null
                || !dob.matches("\\d{4}-\\d{2}-\\d{2}")) {

            return -1;
        }

        try {

            SimpleDateFormat parser =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.ROOT
                    );

            parser.setLenient(false);
            parser.setTimeZone(VN);

            Date birthDate = parser.parse(dob);

            if (birthDate == null) return -1;

            Calendar birth =
                    Calendar.getInstance(VN);

            birth.setTime(birthDate);

            Calendar today =
                    Calendar.getInstance(VN);

            if (birth.after(today)) return -1;

            int age = today.get(Calendar.YEAR)
                    - birth.get(Calendar.YEAR);

            if (
                    today.get(Calendar.MONTH)
                            < birth.get(Calendar.MONTH)
                            ||
                            (
                                    today.get(Calendar.MONTH)
                                            == birth.get(Calendar.MONTH)
                                            &&
                                            today.get(Calendar.DAY_OF_MONTH)
                                                    < birth.get(Calendar.DAY_OF_MONTH)
                            )
            ) {

                age--;
            }

            return age < 0 ? -1 : age;

        } catch (Exception exception) {

            return -1;
        }
    }

    private String formatPhone(String value) {

        if (value == null) return "";

        String phone = value.trim();

        if (phone.matches("0\\d{9}")) {

            return phone.substring(0, 3)
                    + " "
                    + phone.substring(3, 6)
                    + " "
                    + phone.substring(6);
        }

        return phone;
    }

    // =========================================
    // 16. NUT TRANG THAI
    // =========================================

    private TextView createStatusButton(
            LinearLayout parent
    ) {

        TextView button = text(
                "",
                12,
                MUTED,
                false
        );

        button.setGravity(Gravity.CENTER);
        button.setClickable(true);
        button.setFocusable(true);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0,
                        -1,
                        1f
                );

        if (parent.getChildCount() > 0) {

            params.leftMargin = dp(9);
        }

        parent.addView(button, params);

        return button;
    }

    private void styleStatusButton(
            TextView button,
            String value,
            String currentStatus
    ) {

        boolean selected =
                value.equals(
                        normalizeStatus(currentStatus)
                );

        int fg = statusColor(value);
        int bg = selected ? statusBackground(value) : WHITE;
        int stroke = selected ? fg : BORDER;

        button.setText(statusLabel(value));
        button.setTextColor(fg);
        button.setTypeface(
                null,
                selected ? Typeface.BOLD : Typeface.NORMAL
        );
        button.setBackground(
                rounded(
                        bg,
                        stroke,
                        11,
                        selected ? 1.5f : 1f
                )
        );
    }

    private void setStatusButtonsEnabled(
            TextView[] buttons,
            boolean enabled
    ) {

        for (TextView button : buttons) {

            if (button == null) continue;

            button.setEnabled(enabled);
            button.setAlpha(enabled ? 1f : 0.6f);
        }
    }

    private String readErrorMessage(Response<?> response) {

        if (response == null) return "Không rõ lỗi";

        try {

            if (response.errorBody() != null) {

                String raw = response.errorBody().string();

                if (raw != null && !raw.trim().isEmpty()) {

                    JsonElement parsed = gson.fromJson(
                            raw,
                            JsonElement.class
                    );

                    if (parsed != null && parsed.isJsonObject()) {

                        String msg = get(
                                parsed.getAsJsonObject(),
                                "message",
                                "error",
                                "hint"
                        );

                        if (!msg.isEmpty()) {
                            return msg;
                        }
                    }
                }
            }

        } catch (Exception ignored) {
        }

        if (response.code() == 401 || response.code() == 403) {
            return "Không có quyền cập nhật (HTTP "
                    + response.code()
                    + ")";
        }

        return "HTTP " + response.code();
    }

    // =========================================
    // 17. LAY TEN BENH NHAN VA BAC SI
    // =========================================

    private String patientName(String id) {

        String name = get(
                patients.get(id),
                "full_name",
                "fullName"
        );

        return name.isEmpty()
                ? "Chưa tải được tên bệnh nhân"
                : name;
    }

    private String doctorName(String id) {

        String name = get(
                doctors.get(id),
                "full_name",
                "fullName"
        );

        if (name.isEmpty()) {

            return "Chưa tải được tên bác sĩ";
        }

        name = name.trim()
                .replaceFirst(
                        "(?iu)^(?:(?:BS\\.?|Bác\\s+sĩ)\\s*)+",
                        ""
                )
                .trim();

        return name.isEmpty()
                ? "Chưa tải được tên bác sĩ"
                : "BS. " + name;
    }

    private String specialtySuffix(String id) {

        String value = specialty(id);

        return value.equals("Chưa cập nhật")
                ? ""
                : " · " + value;
    }

    private String specialty(String id) {

        String value = get(
                doctors.get(id),
                "specialty"
        );

        return value.isEmpty()
                ? "Chưa cập nhật"
                : value;
    }

    private String department(String id) {

        String value = get(
                doctors.get(id),
                "department"
        );

        return value.isEmpty()
                ? "Chưa cập nhật"
                : value;
    }

    // =========================================
    // 18. CHUAN HOA TRANG THAI
    // =========================================

    private static String normalizeStatus(
            String value
    ) {

        if (value == null) return "unknown";

        String status = value.trim()
                .toLowerCase(Locale.ROOT);

        if ("done".equals(status)) {

            return "completed";
        }

        if ("canceled".equals(status)) {

            return "cancelled";
        }

        return status;
    }

    private static String statusLabel(
            String value
    ) {

        switch (normalizeStatus(value)) {

            case "pending":
                return "Chờ xác nhận";

            case "confirmed":
                return "Đã xác nhận";

            case "completed":
                return "Đã khám";

            case "cancelled":
                return "Đã hủy";

            default:
                return "Không xác định";
        }
    }

    private static int statusColor(
            String value
    ) {

        switch (normalizeStatus(value)) {

            case "pending":
                return 0xFFC49120;

            case "confirmed":
                return TEAL;

            case "completed":
                return 0xFF2563B9;

            case "cancelled":
                return 0xFFD16D78;

            default:
                return MUTED;
        }
    }

    private static int statusBackground(
            String value
    ) {

        switch (normalizeStatus(value)) {

            case "pending":
                return 0xFFFFF5E3;

            case "confirmed":
                return 0xFFE5F8F2;

            case "completed":
                return 0xFFEAF1FF;

            case "cancelled":
                return 0xFFFFEBEB;

            default:
                return LIGHT;
        }
    }

    // =========================================
    // 19. XU LY NGAY GIO
    // =========================================

    private String localDate(String value) {

        if (value == null || value.isEmpty()) {

            return "";
        }

        if (!value.contains("T")) {

            return value.length() >= 10
                    ? value.substring(0, 10)
                    : "";
        }

        Date date = parseDate(value);

        if (date == null) return "";

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.ROOT
                );

        format.setTimeZone(VN);

        return format.format(date);
    }

    private String displayDateTime(String value) {

        if (value == null || value.isEmpty()) {

            return "Chưa cập nhật";
        }

        Date date = parseDate(value);

        if (date == null) return value;

        SimpleDateFormat format =
                new SimpleDateFormat(
                        value.contains("T")
                                ? "HH:mm · dd/MM/yyyy"
                                : "dd/MM/yyyy",
                        new Locale("vi", "VN")
                );

        format.setTimeZone(VN);

        return format.format(date);
    }

    private String formatBirthDate(String value) {

        if (value != null
                && value.length() >= 10
                && value.charAt(4) == '-') {

            return value.substring(8, 10)
                    + "/"
                    + value.substring(5, 7)
                    + "/"
                    + value.substring(0, 4);
        }

        return value == null
                ? "Chưa cập nhật"
                : value;
    }

    private String genderLabel(String value) {

        if (value == null) {

            return "Chưa cập nhật";
        }

        switch (value.toLowerCase(Locale.ROOT)) {

            case "male":
            case "nam":
                return "Nam";

            case "female":
            case "nữ":
            case "nu":
                return "Nữ";

            case "other":
            case "khác":
            case "khac":
                return "Khác";

            default:
                return "Chưa cập nhật";
        }
    }

    private Date parseDate(String value) {

        if (value == null
                || value.trim().isEmpty()) {

            return null;
        }

        String normalized = value.trim()
                .replaceAll(
                        "\\.(\\d{3})\\d+",
                        ".$1"
                );

        String[] patterns = {

                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
        };

        for (String pattern : patterns) {

            SimpleDateFormat formatter =
                    new SimpleDateFormat(
                            pattern,
                            Locale.ROOT
                    );

            formatter.setTimeZone(VN);
            formatter.setLenient(false);

            ParsePosition position =
                    new ParsePosition(0);

            Date date = formatter.parse(
                    normalized,
                    position
            );

            if (date != null
                    && position.getIndex()
                    == normalized.length()) {

                return date;
            }
        }

        return null;
    }

    // =========================================
    // 20. XU LY JSON
    // =========================================

    private JsonObject toJson(Object model) {

        JsonElement element =
                gson.toJsonTree(model);

        return element != null
                && element.isJsonObject()
                ? element.getAsJsonObject()
                : new JsonObject();
    }

    private static String get(
            JsonObject object,
            String... keys
    ) {

        if (object == null) return "";

        for (String key : keys) {

            JsonElement element =
                    object.get(key);

            if (element != null
                    && !element.isJsonNull()
                    && element.isJsonPrimitive()) {

                return element.getAsString().trim();
            }
        }

        return "";
    }

    // =========================================
    // 21. CAC HAM TAO GIAO DIEN
    // =========================================

    private LinearLayout column() {

        LinearLayout view =
                new LinearLayout(activity);

        view.setOrientation(
                LinearLayout.VERTICAL
        );

        return view;
    }

    private LinearLayout row() {

        LinearLayout view =
                new LinearLayout(activity);

        view.setOrientation(
                LinearLayout.HORIZONTAL
        );

        view.setGravity(
                Gravity.CENTER_VERTICAL
        );

        return view;
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view =
                new TextView(activity);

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

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int top
    ) {

        TextView view = text(
                value,
                size,
                color,
                bold
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                );

        params.topMargin = dp(top);

        parent.addView(view, params);
    }

    private void section(
            LinearLayout parent,
            String title
    ) {

        addText(
                parent,
                title,
                10,
                MUTED,
                true,
                2
        );
    }

    private void divider(
            LinearLayout parent,
            int top
    ) {

        divider(parent, top, 18);
    }

    private void divider(
            LinearLayout parent,
            int top,
            int bottom
    ) {

        View line = new View(activity);

        line.setBackgroundColor(BORDER);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(1)
                );

        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);

        parent.addView(line, params);
    }

    private GradientDrawable rounded(
            int fill,
            int stroke,
            int radius
    ) {

        return rounded(fill, stroke, radius, 1f);
    }

    private GradientDrawable rounded(
            int fill,
            int stroke,
            int radius,
            float strokeDp
    ) {

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(fill);

        shape.setCornerRadius(
                dp(radius)
        );

        shape.setStroke(
                dp(strokeDp),
                stroke
        );

        return shape;
    }

    private static void setClick(
            View view,
            Runnable action
    ) {

        if (view != null) {

            view.setOnClickListener(
                    v -> action.run()
            );
        }
    }

    private static TextView findTextStartingWith(
            View root,
            String prefix
    ) {

        if (root instanceof TextView) {

            TextView value =
                    (TextView) root;

            if (value.getText() != null
                    && value.getText()
                    .toString()
                    .startsWith(prefix)) {

                return value;
            }
        }

        if (root instanceof ViewGroup) {

            ViewGroup group =
                    (ViewGroup) root;

            for (int i = 0;
                 i < group.getChildCount();
                 i++) {

                TextView result =
                        findTextStartingWith(
                                group.getChildAt(i),
                                prefix
                        );

                if (result != null) {

                    return result;
                }
            }
        }

        return null;
    }

    private void showMessage(String message) {

        list.removeAllViews();

        if (emptyView != null) {

            emptyView.setVisibility(
                    View.VISIBLE
            );

            emptyView.setText(message);
        }

        if (total != null) {

            total.setText("—");
        }

        if (footer != null) {

            footer.setText(message);
        }
    }

    private static String shortId(String value) {

        if (value == null || value.isEmpty()) {

            return "—";
        }

        return value.length() <= 8
                ? value.toUpperCase(Locale.ROOT)
                : value.substring(0, 8)
                .toUpperCase(Locale.ROOT);
    }

    private int dp(float value) {

        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private boolean isActive() {

        return !activity.isFinishing()
                && !activity.isDestroyed()
                && list.getParent() != null;
    }
}