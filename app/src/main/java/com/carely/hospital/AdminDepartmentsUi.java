package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Profile;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminDepartmentsUi {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF81918E;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int WHITE = Color.WHITE;
    private static final int LIGHT = 0xFFF6FAF9;
    private static final int RED = 0xFFDA6571;
    private static final int MINT = 0xFFE2F6EE;

    private final Activity activity;
    private final View root;

    private final List<JsonObject> departments =
            new ArrayList<>();

    // Dem so bac si theo ten khoa
    private final Map<String, Integer> doctorCounts =
            new HashMap<>();

    private LinearLayout list;
    private TextView counter;
    private EditText search;

    private boolean loaded = false;
    private boolean doctorsLoaded = false;
    private boolean doctorsError = false;
    private boolean saving = false;

    private AdminDepartmentsUi(
            Activity activity,
            View root
    ) {
        this.activity = activity;
        this.root = root;
    }

    // ====================================
    // 1. KHOI TAO
    // ====================================

    public static void bind(
            Activity activity,
            View root,
            Runnable openAccounts
    ) {

        AdminDepartmentsUi ui =
                new AdminDepartmentsUi(
                        activity,
                        root
                );

        ui.setup(openAccounts);
    }

    private void setup(Runnable openAccounts) {

        counter = asText(find("adminDeptCount"));

        View searchView = find("adminDeptSearch");

        if (searchView instanceof EditText) {
            search = (EditText) searchView;
        } else {
            search = findEditText(searchView);
        }

        // Cac card mau Figma
        String[] sampleIds = {
                "deptCardHeart",
                "deptCardNeuro",
                "deptCardPediatric",
                "deptCardGeneral"
        };

        View first = null;

        for (String id : sampleIds) {

            View sample = find(id);

            if (sample != null) {

                if (first == null) {
                    first = sample;
                }

                sample.setVisibility(View.GONE);
            }
        }

        if (first == null
                || !(first.getParent() instanceof LinearLayout)) {

            toast(
                    "Không tìm thấy vùng danh sách khoa"
            );

            return;
        }

        LinearLayout parent =
                (LinearLayout) first.getParent();

        list = column();

        parent.addView(
                list,
                parent.indexOfChild(first),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        // Tim kiem khoa
        if (search != null) {

            search.addTextChangedListener(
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

                            if (loaded) {
                                render();
                            }
                        }

                        @Override
                        public void afterTextChanged(
                                Editable s
                        ) {
                        }
                    });
        }

        // Them khoa
        View add = find("adminDeptAdd");

        if (add != null) {
            add.setOnClickListener(
                    v -> showNameDialog(null)
            );
        }

        // Chuyen ve tai khoan nhan su
        View accounts = find("adminDeptAccounts");

        if (accounts != null) {

            accounts.setOnClickListener(v -> {

                if (openAccounts != null) {
                    openAccounts.run();
                }
            });
        }

        refreshData();
    }

    // ====================================
    // 2. TAI LAI TOAN BO DU LIEU
    // ====================================

    private void refreshData() {

        loadDepartments();
        loadDoctorCounts();
    }

    // ====================================
    // 3. LAY DANH SACH KHOA
    // ====================================

    private void loadDepartments() {

        loaded = false;

        showMessage(
                "Đang tải danh sách khoa..."
        );

        SupabaseClient.getInstance()
                .getApi()
                .getAdminDepartments(
                        "id,name,created_at",
                        "name.asc"
                )
                .enqueue(new Callback<List<JsonObject>>() {

                    @Override
                    public void onResponse(
                            Call<List<JsonObject>> call,
                            Response<List<JsonObject>> response
                    ) {

                        if (!isActive()) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            showMessage(
                                    "Không tải được khoa (HTTP "
                                            + response.code() + ")"
                            );

                            return;
                        }

                        departments.clear();

                        for (JsonObject item : response.body()) {

                            if (item != null) {
                                departments.add(item);
                            }
                        }

                        loaded = true;

                        render();
                    }

                    @Override
                    public void onFailure(
                            Call<List<JsonObject>> call,
                            Throwable error
                    ) {

                        if (!isActive()) {
                            return;
                        }

                        showMessage(
                                "Không kết nối được Supabase"
                        );
                    }
                });
    }

    // ====================================
    // 4. LAY SO BAC SI THEO KHOA
    // ====================================

    private void loadDoctorCounts() {

        doctorsLoaded = false;
        doctorsError = false;
        doctorCounts.clear();

        if (loaded) {
            render();
        }

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(
                        "id,role,department"
                )
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (!isActive()) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            doctorsError = true;
                            doctorsLoaded = false;

                            if (loaded) {
                                render();
                            }

                            return;
                        }

                        doctorCounts.clear();

                        for (Profile profile : response.body()) {

                            if (profile == null) {
                                continue;
                            }

                            // Chi dem tai khoan bac si
                            if (!"doctor".equalsIgnoreCase(
                                    profile.getRole()
                            )) {
                                continue;
                            }

                            String department =
                                    profile.getDepartment();

                            String key = normalizeName(
                                    department
                            );

                            if (key.isEmpty()) {
                                continue;
                            }

                            int current = doctorCounts.containsKey(key)
                                    ? doctorCounts.get(key)
                                    : 0;

                            doctorCounts.put(
                                    key,
                                    current + 1
                            );
                        }

                        doctorsLoaded = true;
                        doctorsError = false;

                        if (loaded) {
                            render();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {

                        if (!isActive()) {
                            return;
                        }

                        doctorsError = true;
                        doctorsLoaded = false;

                        if (loaded) {
                            render();
                        }
                    }
                });
    }

    // ====================================
    // 5. DEM BAC SI CUA MOT KHOA
    // ====================================

    private int countDoctors(String departmentName) {

        String key = normalizeName(
                departmentName
        );

        Integer count = doctorCounts.get(key);

        return count == null ? 0 : count;
    }

    private String normalizeName(String value) {

        if (value == null) {
            return "";
        }

        return value.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    // ====================================
    // 6. HIEN THI DANH SACH
    // ====================================

    private void render() {

        if (!loaded || list == null) {
            return;
        }

        list.removeAllViews();

        String keyword = search == null
                ? ""
                : search.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        int displayed = 0;

        for (JsonObject department : departments) {

            String name = get(
                    department,
                    "name"
            );

            if (!name.toLowerCase(Locale.ROOT)
                    .contains(keyword)) {
                continue;
            }

            list.addView(
                    createCard(department)
            );

            displayed++;
        }

        if (counter != null) {

            counter.setText(
                    displayed + " khoa"
            );
        }

        if (displayed == 0) {

            showMessage(
                    departments.isEmpty()
                            ? "Chưa có khoa trong hệ thống"
                            : "Không tìm thấy khoa phù hợp"
            );
        }
    }

    // ====================================
    // 7. CARD KHOA THEO FIGMA
    // ====================================

    private View createCard(JsonObject department) {

        String name = get(
                department,
                "name"
        );

        LinearLayout card = column();

        card.setPadding(
                dp(16),
                dp(15),
                dp(16),
                dp(15)
        );

        card.setBackground(
                rounded(
                        WHITE,
                        BORDER,
                        15
                )
        );

        card.setElevation(dp(1));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.topMargin = dp(10);

        card.setLayoutParams(cardParams);

        // Hang tieu de
        LinearLayout header = row();

        TextView nameView = text(
                name,
                15,
                DARK,
                true
        );

        nameView.setSingleLine(false);

        header.addView(
                nameView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        // Nut sua
        TextView edit = text(
                "✎",
                22,
                TEAL,
                false
        );

        edit.setGravity(Gravity.CENTER);

        header.addView(
                edit,
                new LinearLayout.LayoutParams(
                        dp(40),
                        dp(40)
                )
        );

        // Nut xoa
        TextView delete = text(
                "×",
                26,
                RED,
                false
        );

        delete.setGravity(Gravity.CENTER);

        header.addView(
                delete,
                new LinearLayout.LayoutParams(
                        dp(36),
                        dp(40)
                )
        );

        card.addView(header);

        // Dong mo ta
        addText(
                card,
                "Khoa / Phòng ban",
                12,
                MUTED,
                false,
                3
        );

        // ====================================
        // SO BAC SI THUC TE - MOI
        // ====================================

        LinearLayout bottom = row();

        LinearLayout.LayoutParams bottomParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        bottomParams.topMargin = dp(14);

        card.addView(bottom, bottomParams);

        String countLabel;

        if (doctorsError) {

            countLabel = "Chưa tải được số bác sĩ";

        } else if (!doctorsLoaded) {

            countLabel = "Đang tải số bác sĩ...";

        } else {

            int count = countDoctors(name);

            countLabel = count + " bác sĩ";
        }

        TextView doctorCount = text(
                countLabel,
                11,
                doctorsLoaded ? TEAL : MUTED,
                true
        );

        doctorCount.setPadding(
                dp(11),
                dp(6),
                dp(11),
                dp(6)
        );

        doctorCount.setBackground(
                rounded(
                        doctorsLoaded ? MINT : LIGHT,
                        doctorsLoaded ? MINT : BORDER,
                        10
                )
        );

        bottom.addView(doctorCount);

        // Khong co dong "Da luu tren Supabase"

        edit.setOnClickListener(
                v -> showNameDialog(department)
        );

        delete.setOnClickListener(
                v -> confirmDelete(department)
        );

        return card;
    }

    // ====================================
    // 8. POPUP THEM / SUA KHOA
    // ====================================

    private void showNameDialog(
            JsonObject existing
    ) {

        if (saving) {
            toast("Đang lưu thay đổi...");
            return;
        }

        boolean editing = existing != null;

        String currentName = editing
                ? get(existing, "name")
                : "";

        LinearLayout panel = column();

        panel.setPadding(
                dp(22),
                dp(22),
                dp(22),
                dp(20)
        );

        panel.setBackground(
                rounded(WHITE, WHITE, 20)
        );

        panel.setClipToOutline(true);

        panel.addView(
                text(
                        editing
                                ? "Sửa tên khoa"
                                : "Thêm khoa mới",
                        20,
                        DARK,
                        true
                )
        );

        addText(
                panel,
                editing
                        ? "Cập nhật tên khoa / phòng ban"
                        : "Nhập thông tin khoa / phòng ban",
                12,
                MUTED,
                false,
                7
        );

        addText(
                panel,
                "Tên khoa",
                13,
                DARK,
                true,
                20
        );

        EditText input =
                new EditText(activity);

        input.setText(currentName);
        input.setHint("Ví dụ: Khoa Tim mạch");

        input.setSingleLine(true);
        input.setTextSize(15);

        input.setTextColor(DARK);
        input.setHintTextColor(MUTED);

        input.setSelectAllOnFocus(true);

        input.setPadding(
                dp(12),
                0,
                dp(12),
                0
        );

        input.setBackground(
                rounded(LIGHT, BORDER, 11)
        );

        LinearLayout.LayoutParams inputParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                );

        inputParams.topMargin = dp(10);

        panel.addView(input, inputParams);

        // Nut huy / luu
        LinearLayout actions = row();

        LinearLayout.LayoutParams actionsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                );

        actionsParams.topMargin = dp(23);

        panel.addView(actions, actionsParams);

        TextView cancel = actionButton(
                "Hủy",
                LIGHT,
                MUTED,
                BORDER
        );

        LinearLayout.LayoutParams cancelParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(46),
                        1f
                );

        cancelParams.rightMargin = dp(9);

        actions.addView(cancel, cancelParams);

        TextView save = actionButton(
                editing ? "Lưu thay đổi" : "Thêm khoa",
                TEAL,
                WHITE,
                TEAL
        );

        actions.addView(
                save,
                new LinearLayout.LayoutParams(
                        0,
                        dp(46),
                        1f
                )
        );

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(panel)
                        .create();

        cancel.setOnClickListener(
                v -> dialog.dismiss()
        );

        save.setOnClickListener(v -> {

            if (saving) {
                return;
            }

            String newName = input.getText()
                    .toString()
                    .trim();

            if (newName.length() < 2
                    || newName.length() > 70) {

                input.setError(
                        "Tên khoa phải có từ 2 đến 70 ký tự"
                );

                return;
            }

            // Kiem tra trung ten
            for (JsonObject department : departments) {

                String oldId = get(
                        department,
                        "id"
                );

                if (editing
                        && oldId.equals(
                        get(existing, "id")
                )) {
                    continue;
                }

                if (newName.equalsIgnoreCase(
                        get(department, "name")
                )) {

                    input.setError(
                            "Tên khoa đã tồn tại"
                    );

                    return;
                }
            }

            if (editing
                    && newName.equals(currentName)) {

                dialog.dismiss();
                return;
            }

            saveDepartment(
                    existing,
                    newName,
                    dialog,
                    save
            );
        });

        dialog.show();
        styleDialog(dialog);
    }

    // ====================================
    // 9. LUU KHOA VAO SUPABASE
    // ====================================

    private void saveDepartment(
            JsonObject existing,
            String name,
            AlertDialog dialog,
            TextView saveButton
    ) {

        if (saving) return;

        saving = true;

        saveButton.setEnabled(false);
        saveButton.setText("Đang lưu...");

        JsonObject body = new JsonObject();
        body.addProperty("name", name);

        boolean editing = existing != null;

        Call<List<JsonObject>> request;

        if (editing) {

            String id = get(existing, "id");

            if (id.isEmpty()) {

                resetSaveButton(
                        saveButton,
                        true
                );

                toast("Không tìm thấy mã khoa");
                return;
            }

            // Trigger Supabase se dong bo bac si
            request = SupabaseClient.getInstance()
                    .getApi()
                    .updateAdminDepartment(
                            "eq." + id,
                            body
                    );

        } else {

            request = SupabaseClient.getInstance()
                    .getApi()
                    .createAdminDepartment(body);
        }

        request.enqueue(
                new Callback<List<JsonObject>>() {

                    @Override
                    public void onResponse(
                            Call<List<JsonObject>> call,
                            Response<List<JsonObject>> response
                    ) {

                        if (!isActive()) return;

                        resetSaveButton(
                                saveButton,
                                editing
                        );

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().size() == 1) {

                            dialog.dismiss();

                            toast(
                                    editing
                                            ? "Đã cập nhật tên khoa"
                                            : "Đã thêm khoa mới"
                            );

                            refreshData();
                            return;
                        }

                        if (response.code() == 409) {

                            toast("Tên khoa đã tồn tại");
                            return;
                        }

                        toast(
                                "Không lưu được khoa. HTTP "
                                        + response.code()
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<List<JsonObject>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        resetSaveButton(
                                saveButton,
                                editing
                        );

                        toast(
                                "Lỗi kết nối khi lưu khoa. "
                                        + "Hãy kiểm tra dữ liệu trước "
                                        + "khi thử lại."
                        );
                    }
                });
    }

    private void resetSaveButton(
            TextView button,
            boolean editing
    ) {

        saving = false;

        button.setEnabled(true);

        button.setText(
                editing
                        ? "Lưu thay đổi"
                        : "Thêm khoa"
        );
    }

    // ====================================
    // 10. XAC NHAN XOA KHOA
    // ====================================

    private void confirmDelete(
            JsonObject department
    ) {

        if (saving) {
            toast("Đang lưu thay đổi...");
            return;
        }

        String id = get(department, "id");
        String name = get(department, "name");

        if (id.isEmpty()) {
            toast("Không tìm thấy mã khoa");
            return;
        }

        // Chan xoa tren giao dien neu da co bac si
        if (doctorsLoaded && countDoctors(name) > 0) {

            new AlertDialog.Builder(activity)
                    .setTitle("Không thể xóa khoa")
                    .setMessage(
                            "Khoa " + name
                                    + " đang có "
                                    + countDoctors(name)
                                    + " bác sĩ.\n\n"
                                    + "Hãy chuyển các bác sĩ "
                                    + "sang khoa khác trước "
                                    + "khi xóa khoa."
                    )
                    .setPositiveButton("Đóng", null)
                    .show();

            return;
        }

        new AlertDialog.Builder(activity)
                .setTitle("Xóa khoa")
                .setMessage(
                        "Bạn muốn xóa \""
                                + name
                                + "\" khỏi hệ thống?\n\n"
                                + "Không thể xóa khoa "
                                + "đang có bác sĩ."
                )
                .setNegativeButton("Hủy", null)
                .setPositiveButton(
                        "Xóa",
                        (dialog, which) ->
                                deleteDepartment(id)
                )
                .show();
    }

    // ====================================
    // 11. XOA KHOA TREN SUPABASE
    // ====================================

    private void deleteDepartment(String id) {

        if (saving) return;

        saving = true;

        SupabaseClient.getInstance()
                .getApi()
                .deleteAdminDepartment("eq." + id)
                .enqueue(new Callback<List<JsonObject>>() {

                    @Override
                    public void onResponse(
                            Call<List<JsonObject>> call,
                            Response<List<JsonObject>> response
                    ) {

                        if (!isActive()) return;

                        saving = false;

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().size() == 1) {

                            toast("Đã xóa khoa");
                            refreshData();
                            return;
                        }

                        if (response.code() == 409) {

                            toast(
                                    "Không thể xóa khoa đang có bác sĩ"
                            );

                            return;
                        }

                        toast(
                                "Không xóa được khoa. HTTP "
                                        + response.code()
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<List<JsonObject>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        saving = false;

                        toast(
                                "Lỗi kết nối khi xóa khoa"
                        );
                    }
                });
    }

    // ====================================
    // 12. CAC HAM TAO GIAO DIEN
    // ====================================

    private LinearLayout column() {

        LinearLayout layout =
                new LinearLayout(activity);

        layout.setOrientation(
                LinearLayout.VERTICAL
        );

        return layout;
    }

    private LinearLayout row() {

        LinearLayout layout =
                new LinearLayout(activity);

        layout.setOrientation(
                LinearLayout.HORIZONTAL
        );

        layout.setGravity(
                Gravity.CENTER_VERTICAL
        );

        return layout;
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

    private TextView actionButton(
            String value,
            int background,
            int color,
            int stroke
    ) {

        TextView button = text(
                value,
                13,
                color,
                true
        );

        button.setGravity(Gravity.CENTER);

        button.setBackground(
                rounded(
                        background,
                        stroke,
                        11
                )
        );

        return button;
    }

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int top
    ) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(top);

        parent.addView(
                text(value, size, color, bold),
                params
        );
    }

    private GradientDrawable rounded(
            int fill,
            int stroke,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(fill);

        drawable.setCornerRadius(
                dp(radius)
        );

        drawable.setStroke(
                dp(1),
                stroke
        );

        return drawable;
    }

    // ====================================
    // 13. THONG BAO KHI TAI DU LIEU
    // ====================================

    private void showMessage(String message) {

        if (list == null) return;

        list.removeAllViews();

        TextView view = text(
                message,
                13,
                MUTED,
                false
        );

        view.setGravity(Gravity.CENTER);

        view.setPadding(
                dp(12),
                dp(25),
                dp(12),
                dp(25)
        );

        list.addView(view);
    }

    // ====================================
    // 14. BO GOC POPUP
    // ====================================

    private void styleDialog(AlertDialog dialog) {

        Window window = dialog.getWindow();

        if (window == null) return;

        window.setBackgroundDrawable(
                new ColorDrawable(
                        Color.TRANSPARENT
                )
        );

        int width =
                activity.getResources()
                        .getDisplayMetrics()
                        .widthPixels;

        window.setLayout(
                Math.min(
                        width - dp(36),
                        dp(420)
                ),
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    // ====================================
    // 15. TIM VIEW
    // ====================================

    private View find(String name) {

        int id = activity.getResources()
                .getIdentifier(
                        name,
                        "id",
                        activity.getPackageName()
                );

        return id == 0
                ? null
                : root.findViewById(id);
    }

    private TextView asText(View view) {

        return view instanceof TextView
                ? (TextView) view
                : null;
    }

    private EditText findEditText(View view) {

        if (view instanceof EditText) {
            return (EditText) view;
        }

        if (view instanceof ViewGroup) {

            ViewGroup parent = (ViewGroup) view;

            for (int i = 0;
                 i < parent.getChildCount();
                 i++) {

                EditText found =
                        findEditText(
                                parent.getChildAt(i)
                        );

                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    // ====================================
    // 16. LAY GIA TRI JSON
    // ====================================

    private String get(
            JsonObject object,
            String key
    ) {

        if (object == null) return "";

        JsonElement value = object.get(key);

        if (value == null
                || value.isJsonNull()
                || !value.isJsonPrimitive()) {
            return "";
        }

        return value.getAsString().trim();
    }

    // ====================================
    // 17. CHUYEN DP
    // ====================================

    private int dp(float size) {

        return Math.round(
                size
                        * activity.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // ====================================
    // 18. KIEM TRA ACTIVITY
    // ====================================

    private boolean isActive() {

        return !activity.isFinishing()
                && !activity.isDestroyed()
                && root.getParent() != null;
    }

    // ====================================
    // 19. THONG BAO
    // ====================================

    private void toast(String message) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}