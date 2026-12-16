
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Profile;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminStaffUi {

    private final Activity activity;
    private final View root;
    private final LinearLayout list;
    private final View firstTemplateCard;
    private final Runnable openDepartments;

    private final List<Profile> allProfiles =
            new ArrayList<>();

    private final List<View> generatedViews =
            new ArrayList<>();

    private EditText search;
    private TextView footer;

    // 0 = Tat ca, 1 = Bac si, 2 = Benh nhan
    private int selectedFilter = 0;

    private boolean loaded = false;

    private AdminStaffUi(
            Activity activity,
            View root,
            LinearLayout list,
            View firstTemplateCard,
            Runnable openDepartments
    ) {
        this.activity = activity;
        this.root = root;
        this.list = list;
        this.firstTemplateCard = firstTemplateCard;
        this.openDepartments = openDepartments;
    }

    // ===================================
    // 1. KHOI TAO
    // ===================================

    public static void bind(
            Activity activity,
            View root,
            Runnable openDepartments
    ) {

        View firstCard = root.findViewById(
                R.id.staffCardMaya
        );

        if (firstCard == null ||
                !(firstCard.getParent()
                        instanceof LinearLayout)) {

            Toast.makeText(
                    activity,
                    "Không tìm thấy danh sách nhân sự",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        LinearLayout parent =
                (LinearLayout) firstCard.getParent();

        AdminStaffUi ui = new AdminStaffUi(
                activity,
                root,
                parent,
                firstCard,
                openDepartments
        );

        ui.setup();
        ui.loadProfiles();
    }

    // ===================================
    // 2. GAN CAC NUT VA BO LOC
    // ===================================

    private void setup() {

        search = root.findViewById(
                R.id.adminStaffSearch
        );

        footer = root.findViewById(
                R.id.adminStaffFooter
        );

        // An 4 tai khoan demo trong XML
        int[] templateIds = {
                R.id.staffCardMaya,
                R.id.staffCardAlex,
                R.id.staffCardMinhAnh,
                R.id.staffCardQuocHuy
        };

        for (int id : templateIds) {

            View card = root.findViewById(id);

            if (card != null) {
                card.setVisibility(View.GONE);
            }
        }

        // Bo loc Tat ca
        View all = root.findViewById(
                R.id.adminStaffFilterAll
        );

        if (all != null) {
            all.setOnClickListener(v -> {
                selectedFilter = 0;
                updateFilters();
                renderList();
            });
        }

        // Bo loc Bac si
        View doctors = root.findViewById(
                R.id.adminStaffFilterDoctor
        );

        if (doctors != null) {
            doctors.setOnClickListener(v -> {
                selectedFilter = 1;
                updateFilters();
                renderList();
            });
        }

        // Bo loc Benh nhan
        View patients = root.findViewById(
                R.id.adminStaffFilterPatient
        );

        if (patients != null) {
            patients.setOnClickListener(v -> {
                selectedFilter = 2;
                updateFilters();
                renderList();
            });
        }

        // Tim kiem
        if (search != null) {

            search.setHint(
                    "Tìm theo tên, chuyên khoa hoặc mã"
            );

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
                            renderList();
                        }

                        @Override
                        public void afterTextChanged(
                                Editable s
                        ) {
                        }
                    });
        }

        // Mo Khoa / Phong ban
        View departments = root.findViewById(
                R.id.adminStaffTabDepartments
        );

        if (departments != null) {

            departments.setOnClickListener(v -> {

                if (openDepartments != null) {
                    openDepartments.run();
                }
            });
        }

        // Nut them tai khoan
        View add = root.findViewById(
                R.id.adminStaffAdd
        );

        if (add != null) {

            add.setOnClickListener(v ->
                    new AlertDialog.Builder(activity)
                            .setTitle("Thêm bác sĩ")
                            .setMessage(
                                    "Chức năng thêm bác sĩ " +
                                            "sẽ được làm trong UC21."
                            )
                            .setPositiveButton(
                                    "Đóng", null
                            )
                            .show()
            );
        }

        updateFilters();
        showMessage("Đang tải tài khoản...");
    }

    // ===================================
    // 3. LAY DU LIEU SUPABASE
    // ===================================

    private void loadProfiles() {

        loaded = false;
        showMessage(
                "Đang lấy danh sách từ Supabase..."
        );

        String columns =
                "id,full_name,role,phone," +
                        "specialty,department," +
                        "consultation_fee,is_active";

        SupabaseClient.getInstance()
                .getApi()
                .getProfiles(columns)
                .enqueue(
                        new Callback<List<Profile>>() {

                            @Override
                            public void onResponse(
                                    Call<List<Profile>> call,
                                    Response<List<Profile>> response
                            ) {

                                if (!isCurrentPage()) {
                                    return;
                                }

                                if (!response.isSuccessful()) {

                                    showMessage(
                                            "Lỗi tải tài khoản: HTTP " +
                                                    response.code()
                                    );

                                    return;
                                }

                                if (response.body() == null) {

                                    showMessage(
                                            "Supabase không trả về dữ liệu"
                                    );

                                    return;
                                }

                                allProfiles.clear();

                                for (Profile profile :
                                        response.body()) {

                                    if (profile == null) {
                                        continue;
                                    }

                                    String role =
                                            profile.getRole();

                                    if ("doctor".equalsIgnoreCase(role)
                                            || "patient".equalsIgnoreCase(role)) {

                                        allProfiles.add(profile);
                                    }
                                }

                                loaded = true;
                                renderList();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<Profile>> call,
                                    Throwable error
                            ) {

                                if (isCurrentPage()) {

                                    showMessage(
                                            "Không kết nối được Supabase"
                                    );
                                }
                            }
                        });
    }

    // ===================================
    // 4. BO LOC
    // ===================================

    private void updateFilters() {

        setFilter(
                R.id.adminStaffFilterAll,
                selectedFilter == 0
        );

        setFilter(
                R.id.adminStaffFilterDoctor,
                selectedFilter == 1
        );

        setFilter(
                R.id.adminStaffFilterPatient,
                selectedFilter == 2
        );
    }

    private void setFilter(
            int id,
            boolean active
    ) {

        TextView chip = root.findViewById(id);

        if (chip == null) return;

        chip.setBackgroundResource(
                active
                        ? R.drawable.bg_mint_card
                        : R.drawable.bg_chip_unselected
        );

        chip.setTextColor(
                activity.getColor(
                        active
                                ? R.color.teal
                                : R.color.text_muted
                )
        );
    }

    // ===================================
    // 5. TIM KIEM VA HIEN THI
    // ===================================

    private void renderList() {

        if (!loaded || !isCurrentPage()) {
            return;
        }

        removeGeneratedViews();

        String keyword = "";

        if (search != null) {

            keyword = normalize(
                    search.getText().toString()
            );
        }

        List<Profile> results =
                new ArrayList<>();

        for (Profile profile : allProfiles) {

            boolean matchesRole;

            if (selectedFilter == 1) {

                matchesRole = "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

            } else if (selectedFilter == 2) {

                matchesRole = "patient".equalsIgnoreCase(
                        profile.getRole()
                );

            } else {

                matchesRole = true;
            }

            String searchable = normalize(
                    profile.getFullName() + " " +
                            safe(profile.getSpecialty()) + " " +
                            safe(profile.getDepartment()) + " " +
                            safe(profile.getId())
            );

            boolean matchesSearch =
                    searchable.contains(keyword);

            if (matchesRole && matchesSearch) {
                results.add(profile);
            }
        }

        updateFooter(results.size());

        if (results.isEmpty()) {

            addMessage(
                    "Không tìm thấy tài khoản phù hợp"
            );

            return;
        }

        int position = list.indexOfChild(
                firstTemplateCard
        );

        if (position < 0) {
            return;
        }

        for (Profile profile : results) {

            View card = createProfileCard(profile);

            list.addView(
                    card,
                    position++,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

            generatedViews.add(card);

            View spacer = new View(activity);

            list.addView(
                    spacer,
                    position++,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(8)
                    )
            );

            generatedViews.add(spacer);
        }
    }

    // ===================================
    // 6. TAO THE TAI KHOAN
    // ===================================

    private View createProfileCard(
            Profile profile
    ) {

        LinearLayout card =
                new LinearLayout(activity);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setBackgroundResource(
                R.drawable.bg_card
        );

        card.setPadding(
                dp(14), dp(13),
                dp(14), dp(13)
        );

        boolean doctor =
                "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

        String name = profile.getFullName();

        if (name == null ||
                name.trim().isEmpty()) {

            name = "Chưa cập nhật tên";
        }

        if (doctor &&
                !name.startsWith("BS.") &&
                !name.startsWith("Bác sĩ")) {

            name = "BS. " + name;
        }

        // Dong 1 - Ten va chi tiet
        LinearLayout top =
                new LinearLayout(activity);

        top.setOrientation(
                LinearLayout.HORIZONTAL
        );

        top.setGravity(
                Gravity.CENTER_VERTICAL
        );

        card.addView(top);

        TextView nameView = createText(
                name,
                14,
                R.color.text_primary,
                true
        );

        nameView.setSingleLine(true);

        nameView.setEllipsize(
                TextUtils.TruncateAt.END
        );

        top.addView(
                nameView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView details = createText(
                "Chi tiết ›",
                11,
                R.color.teal,
                true
        );

        top.addView(details);

        // Dong 2 - Chuyen khoa / Tai khoan
        String subtitle = doctor
                ? profile.getDisplaySpecialty()
                : "Tài khoản bệnh nhân";

        TextView subtitleView = createText(
                subtitle,
                11,
                R.color.text_muted,
                false
        );

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subtitleParams.topMargin = dp(6);

        card.addView(
                subtitleView,
                subtitleParams
        );

        // Duong phan cach
        View divider = new View(activity);

        divider.setBackgroundColor(
                activity.getColor(R.color.line)
        );

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        dividerParams.topMargin = dp(12);
        dividerParams.bottomMargin = dp(10);

        card.addView(
                divider,
                dividerParams
        );

        // Dong 3 - Vai tro va trang thai
        LinearLayout bottom =
                new LinearLayout(activity);

        bottom.setOrientation(
                LinearLayout.HORIZONTAL
        );

        bottom.setGravity(
                Gravity.CENTER_VERTICAL
        );

        card.addView(bottom);

        TextView roleView = createText(
                doctor ? "Bác sĩ" : "Bệnh nhân",
                11,
                R.color.teal,
                false
        );

        bottom.addView(
                roleView,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        boolean active =
                Boolean.TRUE.equals(
                        profile.getActive()
                );

        TextView status = createText(
                active ? "Hoạt động ●" : "Tạm ngưng ●",
                11,
                active
                        ? R.color.teal
                        : R.color.text_muted,
                false
        );

        bottom.addView(status);

        // Xem thong tin
        card.setOnClickListener(
                v -> showDetail(profile)
        );

        card.setClickable(true);
        card.setFocusable(true);

        details.setOnClickListener(
                v -> showDetail(profile)
        );

        return card;
    }

    // ===================================
    // 7. XEM CHI TIET TAI KHOAN
    // ===================================

    private void showDetail(Profile profile) {

        boolean doctor =
                "doctor".equalsIgnoreCase(
                        profile.getRole()
                );

        StringBuilder message =
                new StringBuilder();

        message.append("Họ và tên: ")
                .append(profile.getFullName())
                .append("\n\n");

        message.append("Vai trò: ")
                .append(
                        doctor ? "Bác sĩ" : "Bệnh nhân"
                )
                .append("\n\n");

        message.append("Số điện thoại: ")
                .append(emptyText(profile.getPhone()))
                .append("\n\n");

        if (doctor) {

            message.append("Chuyên khoa: ")
                    .append(
                            emptyText(
                                    profile.getSpecialty()
                            )
                    )
                    .append("\n\n");

            message.append("Khoa / phòng ban: ")
                    .append(
                            emptyText(
                                    profile.getDepartment()
                            )
                    )
                    .append("\n\n");

            double fee =
                    profile.getConsultationFee();

            message.append("Phí khám: ")
                    .append(
                            fee > 0
                                    ? money(fee)
                                    : "Chưa cập nhật"
                    )
                    .append("\n\n");
        }

        message.append("Trạng thái: ")
                .append(
                        Boolean.TRUE.equals(
                                profile.getActive()
                        )
                                ? "Hoạt động"
                                : "Tạm ngưng"
                );

        new AlertDialog.Builder(activity)
                .setTitle(
                        doctor
                                ? "Thông tin bác sĩ"
                                : "Thông tin bệnh nhân"
                )
                .setMessage(message.toString())
                .setPositiveButton("Đóng", null)
                .show();
    }

    // ===================================
    // 8. HAM HO TRO
    // ===================================

    private void removeGeneratedViews() {

        for (View view : generatedViews) {

            if (view.getParent() == list) {
                list.removeView(view);
            }
        }

        generatedViews.clear();
    }

    private void showMessage(String text) {

        removeGeneratedViews();
        addMessage(text);
    }

    private void addMessage(String message) {

        TextView notice = createText(
                message,
                12,
                R.color.text_muted,
                false
        );

        notice.setGravity(
                Gravity.CENTER_VERTICAL
        );

        int position = list.indexOfChild(
                firstTemplateCard
        );

        if (position < 0) return;

        list.addView(
                notice,
                position,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(60)
                )
        );

        generatedViews.add(notice);
    }

    private void updateFooter(int count) {

        if (footer != null) {

            footer.setText(
                    "Hiển thị " + count +
                            " trong " + allProfiles.size() +
                            " tài khoản"
            );
        }
    }

    private TextView createText(
            String value,
            int size,
            int colorId,
            boolean bold
    ) {

        TextView textView =
                new TextView(activity);

        textView.setText(value);
        textView.setTextSize(size);

        textView.setTextColor(
                activity.getColor(colorId)
        );

        if (bold) {
            textView.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return textView;
    }

    private String normalize(String input) {

        if (input == null) return "";

        String result = Normalizer.normalize(
                input.toLowerCase(
                        new Locale("vi", "VN")
                ),
                Normalizer.Form.NFD
        );

        return result.replaceAll(
                "\\p{M}+",
                ""
        ).replace("đ", "d").trim();
    }

    private String emptyText(String value) {

        return value == null ||
                value.trim().isEmpty()
                ? "Chưa cập nhật"
                : value;
    }

    private String safe(String value) {

        return value == null ? "" : value;
    }

    private String money(double amount) {

        NumberFormat format =
                NumberFormat.getNumberInstance(
                        new Locale("vi", "VN")
                );

        format.setMaximumFractionDigits(0);

        return format.format(amount) + " đ";
    }

    private int dp(float value) {

        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private boolean isCurrentPage() {

        return root.getParent() != null &&
                !activity.isFinishing() &&
                !activity.isDestroyed() &&
                root.isAttachedToWindow();
    }
}
