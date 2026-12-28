package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminProfileUi {

    // Bang mau Carely
    private static final int TEAL          = 0xFF0D9488;
    private static final int TEAL_SOFT     = 0xFFCCFBF1;
    private static final int TEAL_TINT     = 0xFFF0FDFA;
    private static final int TEAL_BORDER   = 0xFF99F6E4;
    private static final int TEAL_DARK     = 0xFF0F766E;
    private static final int RED           = 0xFFE11D48;
    private static final int RED_TINT      = 0xFFFFF1F2;
    private static final int RED_BORDER    = 0xFFFECDD3;
    private static final int AMBER         = 0xFFD97706;
    private static final int BLUE          = 0xFF2563EB;
    private static final int BLUE_SOFT     = 0xFFDBEAFE;
    private static final int BLUE_TINT     = 0xFFEFF6FF;
    private static final int BLUE_BORDER   = 0xFFBFDBFE;
    private static final int SLATE_DARK    = 0xFF475569;
    private static final int TEXT_PRIMARY  = 0xFF0F172A;
    private static final int TEXT_BODY     = 0xFF334155;
    private static final int TEXT_MUTED    = 0xFF64748B;
    private static final int SURFACE_SOFT  = 0xFFF8FAFC;
    private static final int SURFACE_MUTED = 0xFFF1F5F9;
    private static final int BORDER        = 0xFFE2E8F0;
    private static final int BORDER_LIGHT  = 0xFFEEF2F6;
    private static final int WHITE         = 0xFFFFFFFF;

    private static final String PREF_NAME = "carely_admin_settings";

    // Keys ngon ngu & thong bao
    public static final String KEY_LANGUAGE = "app_language";
    public static final String LANG_VI = "vi";
    public static final String LANG_EN = "en";

    public static final String KEY_NOTIFY_NEW_APPOINTMENT    = "notify_new_appointment";
    public static final String KEY_NOTIFY_APPOINTMENT_UPDATE = "notify_appointment_update";
    public static final String KEY_NOTIFY_INVOICE            = "notify_invoice";
    public static final String KEY_NOTIFY_SYSTEM             = "notify_system";
    public static final String KEY_NOTIFY_SOUND              = "notify_sound";
    public static final String KEY_NOTIFY_BADGE              = "notify_badge";

    // Keys thiet lap benh vien
    private static final String KEY_HOSPITAL_NAME    = "hospital_name";
    private static final String KEY_HOSPITAL_ADDRESS = "hospital_address";
    private static final String KEY_HOSPITAL_PHONE   = "hospital_phone";
    private static final String KEY_HOSPITAL_EMAIL   = "hospital_email";
    private static final String KEY_HOSPITAL_HOURS   = "hospital_hours";
    private static final String KEY_SLOT_MINUTES     = "default_slot_minutes";
    private static final String KEY_CANCEL_HOURS     = "min_cancel_lead_hours";

    private static final String DEFAULT_HOSPITAL_NAME    = "Carely Hospital";
    private static final String DEFAULT_HOSPITAL_ADDRESS = "Chưa cập nhật địa chỉ";
    private static final String DEFAULT_HOSPITAL_PHONE   = "1900 0000";
    private static final String DEFAULT_HOSPITAL_EMAIL   = "support@carely.com";
    private static final String DEFAULT_HOSPITAL_HOURS   = "07:30 - 17:00 (Thứ 2 - Thứ 7)";
    private static final int DEFAULT_SLOT_MINUTES        = 30;
    private static final int DEFAULT_CANCEL_HOURS        = 6;

    private static final ExecutorService AUTH_EXECUTOR =
            Executors.newSingleThreadExecutor();

    // =========================================
    // 1. KHOI TAO TRANG CA NHAN
    // =========================================

    public static void bind(
            Activity activity,
            View root,
            Runnable onLogout
    ) {
        bind(activity, root, "", "", onLogout);
    }

    public static void bind(
            Activity activity,
            View root,
            String fullName,
            String email,
            Runnable onLogout
    ) {
        if (root == null) return;

        updateProfile(root, fullName, email);
        translateProfileTexts(root, isEnglish(activity));

        // 1. Bao mat tai khoan
        setClick(
                root,
                R.id.profileSecurity,
                () -> showSecurity(activity, root, onLogout)
        );

        // 2. Thong bao (doc email dong moi nhat, khong giu co dinh email cu)
        setClick(
                root,
                R.id.profileNotifications,
                () -> showNotifications(activity, root)
        );

        // 3. Ngon ngu
        setClick(
                root,
                R.id.profileLanguage,
                () -> showLanguage(activity, root)
        );

        // 4. Thiet lap benh vien
        setClick(
                root,
                R.id.profileHospitalSettings,
                () -> showHospitalSettings(activity)
        );

        // 5. Tro giup va ho tro
        setClick(
                root,
                R.id.profileHelp,
                () -> showHelp(activity, root)
        );

        // 6. Dang xuat
        setClick(
                root,
                R.id.profileLogout,
                () -> showLogout(activity, root, onLogout)
        );
    }

    // =========================================
    // 2. HIEN THI THONG TIN ADMIN
    // =========================================

    public static void updateProfile(
            View root,
            String fullName,
            String email
    ) {
        if (root == null) return;

        Context ctx = root.getContext();
        boolean en = isEnglish(ctx);

        String name = fullName == null ? "" : fullName.trim();
        String mail = email == null ? "" : email.trim();

        TextView avatar = root.findViewById(R.id.profileAvatar);
        TextView nameView = root.findViewById(R.id.profileName);
        TextView emailView = root.findViewById(R.id.profileEmail);

        if (nameView != null) {
            String roleText = en ? "Administrator" : "Quản trị viên";
            nameView.setText(name.isEmpty() ? roleText : name + " · " + roleText);
        }

        if (emailView != null) {
            emailView.setText(
                    mail.isEmpty()
                            ? (en ? "Email not loaded" : "Chưa tải được email")
                            : mail
            );
        }

        if (avatar != null) {
            avatar.setText(getInitials(name));
        }
    }

    // =========================================
    // 3. CAC HAM TIEN ICH CONG KHAI (CHO ADMINACTIVITY)
    // =========================================

    public static void openNotificationSettings(Activity activity, View root) {
        showNotifications(activity, root);
    }

    public static String getLanguage(Context context) {
        if (context == null) return LANG_VI;
        String code = getPrefs(context).getString(KEY_LANGUAGE, LANG_VI);
        return LANG_EN.equals(code) ? LANG_EN : LANG_VI;
    }

    public static boolean isEnglish(Context context) {
        return LANG_EN.equals(getLanguage(context));
    }

    public static boolean isNotificationEnabled(
            Context context,
            String email,
            String notificationKey
    ) {
        if (context == null || isBlank(email) || isBlank(notificationKey)) {
            return true;
        }
        return getPrefs(context).getBoolean(
                emailPrefix(email) + notificationKey,
                true
        );
    }

    public static boolean isSoundEnabled(Context context, String email) {
        return isNotificationEnabled(context, email, KEY_NOTIFY_SOUND);
    }

    public static boolean isBadgeEnabled(Context context, String email) {
        return isNotificationEnabled(context, email, KEY_NOTIFY_BADGE);
    }

    public static String getNotificationSummary(Context context, String email) {
        boolean en = isEnglish(context);
        if (isBlank(email)) {
            return en
                    ? "Account email unavailable."
                    : "Chưa xác định được email tài khoản.";
        }

        String[] keys = {
                KEY_NOTIFY_NEW_APPOINTMENT,
                KEY_NOTIFY_APPOINTMENT_UPDATE,
                KEY_NOTIFY_INVOICE,
                KEY_NOTIFY_SYSTEM
        };
        String[] labels = en
                ? new String[]{
                "New appointments",
                "Appointment changes",
                "Invoices & billing",
                "System & security"
        }
                : new String[]{
                "Lịch hẹn mới",
                "Thay đổi lịch hẹn",
                "Viện phí & hóa đơn",
                "Hệ thống & bảo mật"
        };

        StringBuilder sb = new StringBuilder();
        int countOn = 0;
        for (int i = 0; i < keys.length; i++) {
            boolean on = isNotificationEnabled(context, email, keys[i]);
            if (on) countOn++;
            sb.append(on ? "● " : "○ ")
                    .append(labels[i])
                    .append(": ")
                    .append(on ? (en ? "ON" : "Bật") : (en ? "OFF" : "Tắt"))
                    .append('\n');
        }

        boolean soundOn = isSoundEnabled(context, email);
        sb.append('\n')
                .append(en ? "Sound: " : "Âm thanh: ")
                .append(soundOn ? (en ? "ON" : "Bật") : (en ? "OFF" : "Tắt"))
                .append("  •  ")
                .append(countOn)
                .append("/4 ")
                .append(en ? "categories active" : "mục đang bật");

        return sb.toString();
    }

    public static int getDefaultSlotMinutes(Context context) {
        if (context == null) return DEFAULT_SLOT_MINUTES;
        return getPrefs(context).getInt(KEY_SLOT_MINUTES, DEFAULT_SLOT_MINUTES);
    }

    public static int getCancelLeadHours(Context context) {
        if (context == null) return DEFAULT_CANCEL_HOURS;
        return getPrefs(context).getInt(KEY_CANCEL_HOURS, DEFAULT_CANCEL_HOURS);
    }

    // =========================================
    // 4. BAO MAT TAI KHOAN (DOI MAT KHAU & PHIEN)
    // =========================================

    private static void showSecurity(
            Activity activity,
            View root,
            Runnable onLogout
    ) {
        if (!isActivityAlive(activity)) return;

        boolean en = isEnglish(activity);
        String email = resolveCurrentEmail(activity, root);
        SessionManager sm = new SessionManager(activity);
        long expiresAt = sm.getExpiresAt();
        String expiryText = formatExpiry(expiresAt, en);

        LinearLayout body = createVerticalContainer(activity);

        // The trang thai tai khoan
        LinearLayout infoCard = createCardBox(activity, SURFACE_SOFT, BORDER);
        TextView roleBadge = createBadge(
                activity,
                en ? "ADMIN ACCOUNT" : "TÀI KHOẢN QUẢN TRỊ VIÊN",
                TEAL_SOFT,
                TEAL_DARK
        );
        infoCard.addView(roleBadge);

        addKeyValueRow(infoCard, activity, "Email",
                isBlank(email) ? (en ? "Unavailable" : "Chưa tải được") : email);
        addKeyValueRow(infoCard, activity,
                en ? "Sign-in method" : "Phương thức",
                en ? "Email & password" : "Email và mật khẩu");
        TextView expiryValueView = addKeyValueRowWithValueRef(
                infoCard,
                activity,
                en ? "Session expires" : "Phiên hết hạn",
                expiryText
        );
        body.addView(infoCard, marginBottom(activity, 12));

        final DialogHandle[] menuHolder = new DialogHandle[1];

        // Muc 1: Doi mat khau that
        View changePwdItem = createMenuRow(
                activity,
                "🔑",
                TEAL_SOFT,
                en ? "Change password" : "Đổi mật khẩu",
                en ? "Verify old password & update via Supabase"
                        : "Xác thực mật khẩu cũ và cập nhật trực tiếp",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showChangePasswordDialog(activity, email, onLogout);
                }
        );
        body.addView(changePwdItem, marginBottom(activity, 8));

        // Muc 2: Gui email dat lai mat khau
        View resetItem = createMenuRow(
                activity,
                "✉️",
                BLUE_SOFT,
                en ? "Send password reset email" : "Gửi email đặt lại mật khẩu",
                en ? "Useful if you forgot your current password"
                        : "Nhận liên kết khôi phục qua email đăng ký",
                v -> {
                    if (isBlank(email)) {
                        toast(activity, en
                                ? "Cannot find account email."
                                : "Chưa xác định được email tài khoản.");
                        return;
                    }
                    dismissQuietly(menuHolder[0]);
                    showResetPasswordConfirmDialog(activity, email);
                }
        );
        body.addView(resetItem, marginBottom(activity, 8));

        // Muc 3: Lam moi phien dang nhap
        View refreshItem = createMenuRow(
                activity,
                "🔄",
                SURFACE_MUTED,
                en ? "Refresh login session" : "Làm mới phiên đăng nhập",
                en ? "Renew access token without signing out"
                        : "Gia hạn token truy cập ngay bây giờ",
                v -> {
                    v.setEnabled(false);
                    v.setAlpha(0.6f);
                    AUTH_EXECUTOR.execute(() -> {
                        SupabaseClient.RefreshResult res =
                                SupabaseClient.getInstance().refreshAccessTokenSync();
                        activity.runOnUiThread(() -> {
                            if (!isActivityAlive(activity)) return;
                            v.setEnabled(true);
                            v.setAlpha(1f);

                            if (res == SupabaseClient.RefreshResult.SUCCESS) {
                                long newExp = new SessionManager(activity).getExpiresAt();
                                expiryValueView.setText(formatExpiry(newExp, en));
                                toast(activity, en
                                        ? "Session renewed successfully."
                                        : "Đã làm mới phiên đăng nhập thành công.");
                            } else if (res == SupabaseClient.RefreshResult.INVALID_SESSION) {
                                dismissQuietly(menuHolder[0]);
                                toast(activity, en
                                        ? "Session expired. Please sign in again."
                                        : "Phiên đã hết hạn. Vui lòng đăng nhập lại.");
                                if (onLogout != null) onLogout.run();
                            } else {
                                toast(activity, en
                                        ? "Network error while refreshing session."
                                        : "Lỗi mạng khi làm mới phiên đăng nhập.");
                            }
                        });
                    });
                }
        );
        body.addView(refreshItem, marginBottom(activity, 10));

        body.addView(createCaption(
                activity,
                en
                        ? "Tip: Do not share your admin password with anyone."
                        : "Lưu ý: Không chia sẻ mật khẩu quản trị viên với người khác."
        ));

        menuHolder[0] = showCustomDialog(
                activity,
                en ? "Account security" : "Bảo mật tài khoản",
                en ? "Manage password & active session"
                        : "Quản lý mật khẩu và phiên đăng nhập",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showChangePasswordDialog(
            Activity activity,
            String email,
            Runnable onLogout
    ) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);

        if (isBlank(email)) {
            toast(activity, en
                    ? "Account email unavailable."
                    : "Chưa xác định được email tài khoản hiện tại.");
            return;
        }

        LinearLayout body = createVerticalContainer(activity);

        TextView accountNote = createCaption(
                activity,
                (en ? "Account: " : "Tài khoản: ") + email
        );
        accountNote.setTypeface(null, Typeface.BOLD);
        accountNote.setTextColor(TEXT_BODY);
        body.addView(accountNote, marginBottom(activity, 10));

        final EditText etCurrent = addPasswordField(
                body,
                activity,
                en ? "Current password" : "Mật khẩu hiện tại",
                en ? "Enter current password" : "Nhập mật khẩu đang dùng",
                en
        );

        final EditText etNew = addPasswordField(
                body,
                activity,
                en ? "New password (min. 8 characters)" : "Mật khẩu mới (tối thiểu 8 ký tự)",
                en ? "Enter new password" : "Nhập mật khẩu mới",
                en
        );

        // Thanh danh gia do manh mat khau
        LinearLayout strengthWrap = new LinearLayout(activity);
        strengthWrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout strengthBarTrack = new LinearLayout(activity);
        strengthBarTrack.setOrientation(LinearLayout.HORIZONTAL);
        strengthBarTrack.setWeightSum(1f);
        strengthBarTrack.setBackground(roundRect(BORDER, dp(activity, 4), 0, 0));

        final View strengthBarFill = new View(activity);
        strengthBarFill.setBackground(roundRect(BORDER, dp(activity, 4), 0, 0));
        strengthBarTrack.addView(
                strengthBarFill,
                new LinearLayout.LayoutParams(0, dp(activity, 5), 0f)
        );
        strengthWrap.addView(strengthBarTrack, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(activity, 5)
        ));

        final TextView tvStrength = createCaption(activity, "");
        strengthWrap.addView(tvStrength, marginTop(activity, 4));
        body.addView(strengthWrap, marginBottom(activity, 10));

        etNew.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String pwd = s == null ? "" : s.toString();
                if (pwd.isEmpty()) {
                    tvStrength.setText("");
                    strengthBarFill.setLayoutParams(
                            new LinearLayout.LayoutParams(0, dp(activity, 5), 0f)
                    );
                    return;
                }
                int score = passwordStrengthScore(pwd);
                int color;
                String label;
                float ratio;
                if (score <= 1) {
                    color = RED;
                    ratio = 0.33f;
                    label = en ? "Strength: Weak" : "Độ mạnh: Yếu";
                } else if (score == 2) {
                    color = AMBER;
                    ratio = 0.66f;
                    label = en ? "Strength: Medium" : "Độ mạnh: Trung bình";
                } else {
                    color = TEAL;
                    ratio = 1.0f;
                    label = en ? "Strength: Strong" : "Độ mạnh: Mạnh";
                }
                strengthBarFill.setBackground(roundRect(color, dp(activity, 4), 0, 0));
                strengthBarFill.setLayoutParams(
                        new LinearLayout.LayoutParams(0, dp(activity, 5), ratio)
                );
                tvStrength.setTextColor(color);
                tvStrength.setText(label);
            }
        });

        final EditText etConfirm = addPasswordField(
                body,
                activity,
                en ? "Confirm new password" : "Xác nhận mật khẩu mới",
                en ? "Re-enter new password" : "Nhập lại mật khẩu mới",
                en
        );

        final TextView tvError = createErrorBanner(activity);
        body.addView(tvError, marginTop(activity, 2));

        final DialogHandle[] handleHolder = new DialogHandle[1];
        final boolean[] isSubmitting = {false};

        handleHolder[0] = showCustomDialog(
                activity,
                en ? "Change password" : "Đổi mật khẩu",
                en ? "Verify your current password to continue"
                        : "Xác thực mật khẩu cũ trước khi cập nhật",
                body,
                en ? "Cancel" : "Hủy",
                en ? "Update" : "Cập nhật",
                TEAL,
                null,
                v -> {
                    if (isSubmitting[0]) return;

                    tvError.setVisibility(View.GONE);

                    String currentPwd = etCurrent.getText().toString();
                    String newPwd = etNew.getText().toString();
                    String confirmPwd = etConfirm.getText().toString();

                    if (currentPwd.isEmpty()) {
                        showInlineError(tvError, etCurrent, en
                                ? "Please enter your current password."
                                : "Vui lòng nhập mật khẩu hiện tại.");
                        return;
                    }
                    if (newPwd.length() < 8) {
                        showInlineError(tvError, etNew, en
                                ? "New password must be at least 8 characters."
                                : "Mật khẩu mới phải có ít nhất 8 ký tự.");
                        return;
                    }
                    if (newPwd.equals(currentPwd)) {
                        showInlineError(tvError, etNew, en
                                ? "New password must differ from current password."
                                : "Mật khẩu mới phải khác mật khẩu hiện tại.");
                        return;
                    }
                    if (!newPwd.equals(confirmPwd)) {
                        showInlineError(tvError, etConfirm, en
                                ? "Passwords do not match."
                                : "Xác nhận mật khẩu mới không khớp.");
                        return;
                    }

                    isSubmitting[0] = true;
                    setDialogLoading(handleHolder[0], true, en ? "Updating..." : "Đang cập nhật...");

                    AUTH_EXECUTOR.execute(() -> {
                        SupabaseClient.AuthActionResult result =
                                SupabaseClient.getInstance().changePasswordSync(
                                        email,
                                        currentPwd,
                                        newPwd
                                );

                        activity.runOnUiThread(() -> {
                            isSubmitting[0] = false;
                            if (!isActivityAlive(activity)) return;

                            if (result.status == SupabaseClient.AuthActionStatus.SUCCESS) {
                                dismissQuietly(handleHolder[0]);
                                toast(activity, en
                                        ? "Password updated successfully!"
                                        : "Đổi mật khẩu thành công!");
                            } else if (result.status == SupabaseClient.AuthActionStatus.INVALID_SESSION) {
                                dismissQuietly(handleHolder[0]);
                                toast(activity, en
                                        ? "Session expired. Please sign in again."
                                        : "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
                                if (onLogout != null) onLogout.run();
                            } else {
                                setDialogLoading(handleHolder[0], false, en ? "Update" : "Cập nhật");
                                EditText target =
                                        result.status == SupabaseClient.AuthActionStatus.WRONG_PASSWORD
                                                ? etCurrent : etNew;
                                showInlineError(tvError, target, result.message);
                            }
                        });
                    });
                },
                false
        );

        if (handleHolder[0] != null && handleHolder[0].dialog.getWindow() != null) {
            handleHolder[0].dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            );
        }
    }

    private static void showResetPasswordConfirmDialog(
            Activity activity,
            String email
    ) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);

        LinearLayout body = createVerticalContainer(activity);
        TextView msg = createBodyText(
                activity,
                en
                        ? "Supabase will send a password recovery link to:\n\n" + email
                        : "Hệ thống sẽ gửi liên kết đặt lại mật khẩu đến địa chỉ:\n\n" + email
        );
        body.addView(msg);

        final DialogHandle[] handleHolder = new DialogHandle[1];
        final boolean[] isSending = {false};

        handleHolder[0] = showCustomDialog(
                activity,
                en ? "Reset password" : "Đặt lại mật khẩu",
                null,
                body,
                en ? "Cancel" : "Hủy",
                en ? "Send email" : "Gửi email",
                TEAL,
                null,
                v -> {
                    if (isSending[0]) return;
                    isSending[0] = true;
                    setDialogLoading(handleHolder[0], true, en ? "Sending..." : "Đang gửi...");

                    AUTH_EXECUTOR.execute(() -> {
                        SupabaseClient.AuthActionResult res =
                                SupabaseClient.getInstance().sendPasswordResetSync(email);
                        activity.runOnUiThread(() -> {
                            isSending[0] = false;
                            if (!isActivityAlive(activity)) return;

                            if (res.status == SupabaseClient.AuthActionStatus.SUCCESS) {
                                dismissQuietly(handleHolder[0]);
                                toast(activity, en
                                        ? "Reset link sent. Check your inbox (and Spam)."
                                        : "Đã gửi email đặt lại mật khẩu. Hãy kiểm tra hộp thư (kể cả Spam).");
                            } else {
                                setDialogLoading(handleHolder[0], false, en ? "Send email" : "Gửi email");
                                toast(activity, res.message);
                            }
                        });
                    });
                },
                false
        );
    }

    // =========================================
    // 5. CAI DAT THONG BAO
    // =========================================

    private static void showNotifications(
            Activity activity,
            View root
    ) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        String email = resolveCurrentEmail(activity, root);

        if (isBlank(email)) {
            showSimpleMessage(
                    activity,
                    en ? "Notifications" : "Thông báo",
                    en
                            ? "Cannot determine the current account email. Please sign in again."
                            : "Chưa xác định được tài khoản hiện tại. Vui lòng đăng nhập lại."
            );
            return;
        }

        SharedPreferences prefs = getPrefs(activity);
        String prefix = emailPrefix(email);

        String[] keys = {
                KEY_NOTIFY_NEW_APPOINTMENT,
                KEY_NOTIFY_APPOINTMENT_UPDATE,
                KEY_NOTIFY_INVOICE,
                KEY_NOTIFY_SYSTEM
        };
        String[] titles = en
                ? new String[]{
                "New appointments",
                "Appointment updates",
                "Invoices & billing",
                "System & security"
        }
                : new String[]{
                "Thông báo lịch hẹn mới",
                "Thay đổi / hủy lịch hẹn",
                "Thông báo viện phí",
                "Thông báo hệ thống"
        };
        String[] subtitles = en
                ? new String[]{
                "When a patient books a new visit",
                "Reschedules, doctor changes or cancellations",
                "New payments and overdue invoices",
                "Security notices and maintenance alerts"
        }
                : new String[]{
                "Khi có bệnh nhân đặt lịch khám mới",
                "Đổi giờ, đổi bác sĩ hoặc hủy lịch",
                "Thanh toán mới và hóa đơn chưa thu",
                "Cảnh báo đăng nhập và bảo trì hệ thống"
        };

        LinearLayout body = createVerticalContainer(activity);

        // Cong tac bat/tat tat ca
        final Switch[] itemSwitches = new Switch[keys.length];
        final boolean[] syncingMaster = {false};

        LinearLayout allCard = createCardBox(activity, TEAL_SOFT, TEAL_SOFT);
        SwitchRowResult allRow = createSwitchRow(
                activity,
                en ? "Enable all alerts" : "Bật tất cả thông báo",
                (en ? "Account: " : "Tài khoản: ") + email,
                allTrue(prefs, prefix, keys),
                true
        );
        allCard.addView(allRow.container);
        body.addView(allCard, marginBottom(activity, 12));

        // Danh sach 4 nhom thong bao
        LinearLayout groupCard = createCardBox(activity, SURFACE_SOFT, BORDER);
        for (int i = 0; i < keys.length; i++) {
            boolean saved = prefs.getBoolean(prefix + keys[i], true);
            SwitchRowResult row = createSwitchRow(activity, titles[i], subtitles[i], saved, false);
            itemSwitches[i] = row.switchView;
            groupCard.addView(row.container);
            if (i < keys.length - 1) {
                groupCard.addView(createDivider(activity));
            }

            row.switchView.setOnCheckedChangeListener((btn, isChecked) -> {
                if (syncingMaster[0]) return;
                syncingMaster[0] = true;
                allRow.switchView.setChecked(allChecked(itemSwitches));
                syncingMaster[0] = false;
            });
        }
        body.addView(groupCard, marginBottom(activity, 12));

        allRow.switchView.setOnCheckedChangeListener((btn, isChecked) -> {
            if (syncingMaster[0]) return;
            syncingMaster[0] = true;
            for (Switch sw : itemSwitches) {
                sw.setChecked(isChecked);
            }
            syncingMaster[0] = false;
        });

        // Tuy chon hien thi & am thanh
        LinearLayout extraCard = createCardBox(activity, SURFACE_SOFT, BORDER);
        SwitchRowResult soundRow = createSwitchRow(
                activity,
                en ? "Notification sound" : "Âm thanh thông báo",
                en ? "Play sound when alerts arrive" : "Phát âm thanh khi có thông báo",
                prefs.getBoolean(prefix + KEY_NOTIFY_SOUND, true),
                false
        );
        extraCard.addView(soundRow.container);
        extraCard.addView(createDivider(activity));
        SwitchRowResult badgeRow = createSwitchRow(
                activity,
                en ? "Show bell summary badge" : "Hiển thị tóm tắt trên nút chuông",
                en ? "Quick view of active alert categories"
                        : "Xem nhanh các loại thông báo đang bật ở góc phải",
                prefs.getBoolean(prefix + KEY_NOTIFY_BADGE, true),
                false
        );
        extraCard.addView(badgeRow.container);
        body.addView(extraCard, marginBottom(activity, 10));

        // Nut khoi phuc mac dinh
        TextView btnReset = createSoftPillButton(
                activity,
                en ? "↺  Reset to defaults" : "↺  Khôi phục mặc định"
        );
        btnReset.setOnClickListener(v -> {
            syncingMaster[0] = true;
            allRow.switchView.setChecked(true);
            for (Switch sw : itemSwitches) sw.setChecked(true);
            soundRow.switchView.setChecked(true);
            badgeRow.switchView.setChecked(true);
            syncingMaster[0] = false;
        });
        body.addView(wrapLeft(btnReset, dp(activity, 2)));

        showCustomDialog(
                activity,
                en ? "Notification settings" : "Cài đặt thông báo",
                en ? "Choose which hospital alerts to receive"
                        : "Chọn loại cảnh báo muốn theo dõi",
                body,
                en ? "Cancel" : "Hủy",
                en ? "Save settings" : "Lưu cài đặt",
                TEAL,
                null,
                v -> {
                    SharedPreferences.Editor editor = prefs.edit();
                    int enabledCount = 0;
                    for (int i = 0; i < keys.length; i++) {
                        boolean checked = itemSwitches[i].isChecked();
                        if (checked) enabledCount++;
                        editor.putBoolean(prefix + keys[i], checked);
                    }
                    editor.putBoolean(prefix + KEY_NOTIFY_SOUND, soundRow.switchView.isChecked());
                    editor.putBoolean(prefix + KEY_NOTIFY_BADGE, badgeRow.switchView.isChecked());
                    editor.apply();

                    toast(activity, en
                            ? "Saved: " + enabledCount + "/4 alert types enabled."
                            : "Đã lưu tùy chọn: bật " + enabledCount + "/4 loại thông báo.");
                },
                true
        );
    }

    // =========================================
    // 6. NGON NGU UNG DUNG
    // =========================================

    private static final class OptionCardViews {
        final LinearLayout container;
        final TextView title;
        final LinearLayout radioRing;
        final View radioDot;

        OptionCardViews(
                LinearLayout container,
                TextView title,
                LinearLayout radioRing,
                View radioDot
        ) {
            this.container = container;
            this.title = title;
            this.radioRing = radioRing;
            this.radioDot = radioDot;
        }
    }

    private static void showLanguage(Activity activity, View root) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        final String[] selectedLang = { getLanguage(activity) };

        LinearLayout body = createVerticalContainer(activity);

        OptionCardViews viCard = createLanguageOptionCard(
                activity,
                "VI",
                0xFFFEF2F2,
                0xFFDC2626,
                "Tiếng Việt",
                en ? "Default language" : "Ngôn ngữ mặc định"
        );
        OptionCardViews enCard = createLanguageOptionCard(
                activity,
                "EN",
                BLUE_TINT,
                BLUE,
                "English",
                en ? "Profile & dialogs" : "Trang Cá nhân & hộp thoại"
        );

        body.addView(viCard.container, marginBottom(activity, 10));
        body.addView(enCard.container);

        Runnable refresh = () -> {
            styleLanguageOptionCard(activity, viCard, LANG_VI.equals(selectedLang[0]));
            styleLanguageOptionCard(activity, enCard, LANG_EN.equals(selectedLang[0]));
        };
        refresh.run();

        viCard.container.setOnClickListener(v -> {
            selectedLang[0] = LANG_VI;
            refresh.run();
        });
        enCard.container.setOnClickListener(v -> {
            selectedLang[0] = LANG_EN;
            refresh.run();
        });

        showCustomDialog(
                activity,
                en ? "App language" : "Ngôn ngữ ứng dụng",
                en ? "Select display language" : "Chọn ngôn ngữ hiển thị",
                body,
                en ? "Close" : "Đóng",
                en ? "Apply" : "Áp dụng",
                TEAL,
                null,
                v -> {
                    String selected = selectedLang[0];

                    getPrefs(activity).edit()
                            .putString(KEY_LANGUAGE, selected)
                            .apply();

                    SessionManager sm = new SessionManager(activity);
                    updateProfile(root, sm.getFullName(), sm.getEmail());
                    translateProfileTexts(root, LANG_EN.equals(selected));

                    toast(activity, LANG_EN.equals(selected)
                            ? "Language switched to English."
                            : "Đã chuyển ngôn ngữ sang Tiếng Việt.");
                },
                true
        );
    }

    private static OptionCardViews createLanguageOptionCard(
            Context ctx,
            String code,
            int badgeBg,
            int badgeFg,
            String title,
            String subtitle
    ) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(ctx, 14), dp(ctx, 13), dp(ctx, 14), dp(ctx, 13));
        card.setClickable(true);
        card.setFocusable(true);

        // Huy hieu ma ngon ngu (VI / EN)
        TextView codeBadge = new TextView(ctx);
        codeBadge.setText(code);
        codeBadge.setTextColor(badgeFg);
        codeBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        codeBadge.setTypeface(null, Typeface.BOLD);
        codeBadge.setGravity(Gravity.CENTER);
        codeBadge.setBackground(roundRect(badgeBg, dp(ctx, 10), 0, 0));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                dp(ctx, 40), dp(ctx, 40)
        );
        badgeLp.rightMargin = dp(ctx, 12);
        card.addView(codeBadge, badgeLp);

        // Tieu de va mo ta ngan
        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        textCol.addView(tvTitle);

        TextView tvSub = new TextView(ctx);
        tvSub.setText(subtitle);
        tvSub.setTextColor(TEXT_MUTED);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        textCol.addView(tvSub, marginTop(ctx, 2));

        card.addView(textCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        // Vong tron radio tu ve
        LinearLayout radioRing = new LinearLayout(ctx);
        radioRing.setGravity(Gravity.CENTER);
        View radioDot = new View(ctx);
        radioDot.setBackground(oval(TEAL, 0, 0));
        radioRing.addView(radioDot, new LinearLayout.LayoutParams(
                dp(ctx, 10), dp(ctx, 10)
        ));

        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(
                dp(ctx, 22), dp(ctx, 22)
        );
        ringLp.leftMargin = dp(ctx, 12);
        card.addView(radioRing, ringLp);

        return new OptionCardViews(card, tvTitle, radioRing, radioDot);
    }

    private static void styleLanguageOptionCard(
            Context ctx,
            OptionCardViews card,
            boolean selected
    ) {
        card.container.setBackground(roundRect(
                selected ? TEAL_TINT : SURFACE_SOFT,
                dp(ctx, 14),
                selected ? TEAL : BORDER,
                selected ? dpF(ctx, 1.5f) : dp(ctx, 1)
        ));
        card.title.setTextColor(selected ? TEAL_DARK : TEXT_PRIMARY);
        card.radioRing.setBackground(oval(
                WHITE,
                selected ? TEAL : 0xFFCBD5E1,
                selected ? dp(ctx, 2) : dpF(ctx, 1.5f)
        ));
        card.radioDot.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
    }

    // =========================================
    // 7. THIET LAP BENH VIEN
    // =========================================

    private static void showHospitalSettings(Activity activity) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);

        LinearLayout body = createVerticalContainer(activity);
        final DialogHandle[] menuHolder = new DialogHandle[1];

        body.addView(createMenuRow(
                activity,
                "🏥",
                TEAL_SOFT,
                en ? "Hospital information" : "Thông tin bệnh viện",
                en ? "Edit name, address, hotline, email & hours"
                        : "Chỉnh sửa tên, địa chỉ, hotline, email và giờ mở cửa",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showHospitalInfoEditor(activity);
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "🛡️",
                BLUE_SOFT,
                en ? "Roles & permissions" : "Vai trò và phân quyền",
                en ? "Compare access matrix for Admin, Doctor & Patient"
                        : "Xem bảng phân quyền Admin, Bác sĩ và Bệnh nhân",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showPermissions(activity);
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "⏱️",
                0xFFFEF3C7,
                en ? "Operating rules" : "Quy định vận hành",
                en
                        ? getDefaultSlotMinutes(activity) + " min slots • "
                          + getCancelLeadHours(activity) + "h cancel notice"
                        : "Ca khám mặc định " + getDefaultSlotMinutes(activity)
                          + " phút • Báo hủy trước " + getCancelLeadHours(activity) + " giờ",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showOperatingRulesDialog(activity);
                }
        ));

        menuHolder[0] = showCustomDialog(
                activity,
                en ? "Hospital settings" : "Thiết lập bệnh viện",
                en ? "System configuration & access roles"
                        : "Cấu hình thông tin và phân quyền hệ thống",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showHospitalInfoEditor(Activity activity) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        SharedPreferences prefs = getPrefs(activity);

        String savedAddress = prefs.getString(KEY_HOSPITAL_ADDRESS, DEFAULT_HOSPITAL_ADDRESS);
        String addressInput = DEFAULT_HOSPITAL_ADDRESS.equals(savedAddress) ? "" : savedAddress;

        LinearLayout body = createVerticalContainer(activity);

        final EditText etName = addTextField(
                body, activity,
                en ? "Hospital / system name" : "Tên bệnh viện / hệ thống",
                prefs.getString(KEY_HOSPITAL_NAME, DEFAULT_HOSPITAL_NAME),
                en ? "Enter hospital name" : "Nhập tên bệnh viện",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                EditorInfo.IME_ACTION_NEXT
        );
        final EditText etAddress = addTextField(
                body, activity,
                en ? "Address" : "Địa chỉ cơ sở",
                addressInput,
                en ? "Enter facility address" : "Nhập địa chỉ cơ sở",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                EditorInfo.IME_ACTION_NEXT
        );
        final EditText etPhone = addTextField(
                body, activity,
                en ? "Hotline / Phone" : "Hotline / Số điện thoại",
                prefs.getString(KEY_HOSPITAL_PHONE, DEFAULT_HOSPITAL_PHONE),
                en ? "e.g. 1900 0000" : "Ví dụ: 1900 0000",
                InputType.TYPE_CLASS_PHONE,
                EditorInfo.IME_ACTION_NEXT
        );
        final EditText etEmail = addTextField(
                body, activity,
                en ? "Support email" : "Email liên hệ",
                prefs.getString(KEY_HOSPITAL_EMAIL, DEFAULT_HOSPITAL_EMAIL),
                "support@carely.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                EditorInfo.IME_ACTION_NEXT
        );
        final EditText etHours = addTextField(
                body, activity,
                en ? "Working hours" : "Giờ làm việc",
                prefs.getString(KEY_HOSPITAL_HOURS, DEFAULT_HOSPITAL_HOURS),
                en ? "07:30 - 17:00 (Mon - Sat)" : "07:30 - 17:00 (Thứ 2 - Thứ 7)",
                InputType.TYPE_CLASS_TEXT,
                EditorInfo.IME_ACTION_DONE
        );

        final TextView tvError = createErrorBanner(activity);
        body.addView(tvError, marginBottom(activity, 8));

        TextView btnRestore = createSoftPillButton(
                activity,
                en ? "↺  Restore defaults" : "↺  Khôi phục mặc định"
        );
        btnRestore.setOnClickListener(v -> {
            etName.setText(DEFAULT_HOSPITAL_NAME);
            etAddress.setText("");
            etPhone.setText(DEFAULT_HOSPITAL_PHONE);
            etEmail.setText(DEFAULT_HOSPITAL_EMAIL);
            etHours.setText(DEFAULT_HOSPITAL_HOURS);
            tvError.setVisibility(View.GONE);
        });
        body.addView(wrapLeft(btnRestore, dp(activity, 2)));

        final DialogHandle[] holder = new DialogHandle[1];
        holder[0] = showCustomDialog(
                activity,
                en ? "Hospital information" : "Thông tin bệnh viện",
                en ? "Update facility details" : "Cập nhật thông tin cơ sở khám chữa bệnh",
                body,
                en ? "Cancel" : "Hủy",
                en ? "Save" : "Lưu",
                TEAL,
                null,
                v -> {
                    tvError.setVisibility(View.GONE);
                    String name = etName.getText().toString().trim();
                    String address = etAddress.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();
                    String email = etEmail.getText().toString().trim();
                    String hours = etHours.getText().toString().trim();

                    if (name.isEmpty()) {
                        showInlineError(tvError, etName, en
                                ? "Hospital name cannot be empty."
                                : "Tên bệnh viện không được để trống.");
                        return;
                    }
                    if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        showInlineError(tvError, etEmail, en
                                ? "Invalid email format."
                                : "Email liên hệ không đúng định dạng.");
                        return;
                    }

                    prefs.edit()
                            .putString(KEY_HOSPITAL_NAME, name)
                            .putString(KEY_HOSPITAL_ADDRESS, address.isEmpty() ? DEFAULT_HOSPITAL_ADDRESS : address)
                            .putString(KEY_HOSPITAL_PHONE, phone.isEmpty() ? DEFAULT_HOSPITAL_PHONE : phone)
                            .putString(KEY_HOSPITAL_EMAIL, email.isEmpty() ? DEFAULT_HOSPITAL_EMAIL : email)
                            .putString(KEY_HOSPITAL_HOURS, hours.isEmpty() ? DEFAULT_HOSPITAL_HOURS : hours)
                            .apply();

                    dismissQuietly(holder[0]);
                    toast(activity, en
                            ? "Hospital info saved."
                            : "Đã lưu thông tin bệnh viện.");
                },
                false
        );

        if (holder[0] != null && holder[0].dialog.getWindow() != null) {
            holder[0].dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            );
        }
    }

    private static void showPermissions(Activity activity) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        String viewLabel = en ? "View" : "Xem";

        LinearLayout body = createVerticalContainer(activity);

        body.addView(createRoleCard(
                activity,
                en ? "ADMIN" : "QUẢN TRỊ VIÊN · ADMIN",
                TEAL,
                WHITE,
                TEAL_TINT,
                TEAL_BORDER,
                en
                        ? "• Manage doctors, patients & departments\n• Manage duty schedules & appointments\n• Manage invoices & revenue reports"
                        : "• Quản lý bác sĩ, bệnh nhân và khoa\n• Quản lý lịch trực và lịch hẹn\n• Quản lý viện phí và doanh thu"
        ), marginBottom(activity, 7));

        body.addView(createRoleCard(
                activity,
                en ? "DOCTOR" : "BÁC SĨ · DOCTOR",
                BLUE,
                WHITE,
                BLUE_TINT,
                BLUE_BORDER,
                en
                        ? "• View personal exam schedule\n• Examine patients & write records\n• Issue prescriptions"
                        : "• Quản lý lịch khám cá nhân\n• Khám bệnh và lập bệnh án\n• Kê đơn thuốc"
        ), marginBottom(activity, 7));

        body.addView(createRoleCard(
                activity,
                en ? "PATIENT" : "BỆNH NHÂN · PATIENT",
                SLATE_DARK,
                WHITE,
                SURFACE_SOFT,
                BORDER,
                en
                        ? "• Search doctors & departments\n• Book and track appointments\n• View personal profile & history"
                        : "• Tìm kiếm bác sĩ và đặt lịch khám\n• Xem hồ sơ cá nhân\n• Theo dõi lịch sử khám"
        ), marginBottom(activity, 10));

        // Bang so sanh quyen dang luoi sac net, soc xen ke
        LinearLayout matrix = new LinearLayout(activity);
        matrix.setOrientation(LinearLayout.VERTICAL);
        matrix.setBackground(roundRect(WHITE, dp(activity, 14), BORDER, dp(activity, 1)));
        matrix.setPadding(dp(activity, 1), dp(activity, 1), dp(activity, 1), dp(activity, 1));

        addMatrixRow(
                matrix, activity,
                en ? "Feature" : "Chức năng",
                en ? "Adm" : "Admin",
                en ? "Doc" : "BS",
                en ? "Pat" : "BN",
                true,
                false,
                false,
                en
        );
        addMatrixRow(
                matrix, activity,
                en ? "Staff & departments" : "Nhân sự & khoa",
                "✓", "—", "—", false, false, false, en
        );
        addMatrixRow(
                matrix, activity,
                en ? "Invoices & revenue" : "Viện phí & doanh thu",
                "✓", "—", "—", false, true, false, en
        );
        addMatrixRow(
                matrix, activity,
                en ? "Duty schedules" : "Lịch trực",
                "✓", viewLabel, "—", false, false, false, en
        );
        addMatrixRow(
                matrix, activity,
                en ? "Appointments" : "Lịch hẹn",
                "✓", "✓", "✓", false, true, false, en
        );
        addMatrixRow(
                matrix, activity,
                en ? "Medical records" : "Bệnh án & đơn thuốc",
                "—", "✓", viewLabel, false, false, true, en
        );

        body.addView(matrix);

        showCustomDialog(
                activity,
                en ? "Roles & permissions" : "Vai trò và phân quyền",
                en ? "Carely Hospital access overview" : "Tổng quan quyền truy cập hệ thống",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showOperatingRulesDialog(Activity activity) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        SharedPreferences prefs = getPrefs(activity);

        final int[] slotValues = {15, 20, 30, 45, 60};
        final int[] cancelValues = {1, 2, 6, 12, 24};
        final int[] selectedSlot = { getDefaultSlotMinutes(activity) };
        final int[] selectedCancel = { getCancelLeadHours(activity) };

        LinearLayout body = createVerticalContainer(activity);

        // Card 1: Thoi luong ca kham
        LinearLayout slotCard = createCardBox(activity, SURFACE_SOFT, BORDER);
        TextView slotValueBadge = addRuleCardHeader(
                slotCard,
                activity,
                en ? "Default appointment slot" : "Thời lượng ca khám mặc định",
                selectedSlot[0] + (en ? " min" : " phút")
        );
        String[] slotLabels = {"15", "20", "30", "45", "60"};
        addChipSelectorRow(
                slotCard,
                activity,
                slotValues,
                slotLabels,
                selectedSlot,
                value -> slotValueBadge.setText(value + (en ? " min" : " phút"))
        );
        body.addView(slotCard, marginBottom(activity, 10));

        // Card 2: Thoi gian bao huy lich
        LinearLayout cancelCard = createCardBox(activity, SURFACE_SOFT, BORDER);
        TextView cancelValueBadge = addRuleCardHeader(
                cancelCard,
                activity,
                en ? "Minimum cancellation notice" : "Báo hủy lịch tối thiểu trước",
                selectedCancel[0] + (en ? " hrs" : " giờ")
        );
        String[] cancelLabels = {"1h", "2h", "6h", "12h", "24h"};
        addChipSelectorRow(
                cancelCard,
                activity,
                cancelValues,
                cancelLabels,
                selectedCancel,
                value -> cancelValueBadge.setText(value + (en ? " hrs" : " giờ"))
        );
        body.addView(cancelCard);

        showCustomDialog(
                activity,
                en ? "Operating rules" : "Quy định vận hành",
                en ? "Scheduling defaults" : "Thiết lập mặc định khi đặt lịch",
                body,
                en ? "Cancel" : "Hủy",
                en ? "Save" : "Lưu",
                TEAL,
                null,
                v -> {
                    int chosenSlot = selectedSlot[0];
                    int chosenCancel = selectedCancel[0];
                    prefs.edit()
                            .putInt(KEY_SLOT_MINUTES, chosenSlot)
                            .putInt(KEY_CANCEL_HOURS, chosenCancel)
                            .apply();
                    toast(activity, en
                            ? "Saved: " + chosenSlot + " min / " + chosenCancel + "h."
                            : "Đã lưu: ca " + chosenSlot + " phút, báo hủy trước " + chosenCancel + " giờ.");
                },
                true
        );
    }

    private interface IntConsumer {
        void accept(int value);
    }

    private static TextView addRuleCardHeader(
            LinearLayout card,
            Context ctx,
            String title,
            String initialValueText
    ) {
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(TEXT_PRIMARY);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        header.addView(tvTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView badge = new TextView(ctx);
        badge.setText(initialValueText);
        badge.setTextColor(TEAL_DARK);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setBackground(roundRect(TEAL_SOFT, dp(ctx, 20), 0, 0));
        badge.setPadding(dp(ctx, 10), dp(ctx, 3), dp(ctx, 10), dp(ctx, 3));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bLp.leftMargin = dp(ctx, 8);
        header.addView(badge, bLp);

        card.addView(header, marginBottom(ctx, 10));
        return badge;
    }

    private static void addChipSelectorRow(
            LinearLayout parent,
            Context ctx,
            int[] values,
            String[] labels,
            int[] selectedHolder,
            IntConsumer onChanged
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        final TextView[] chips = new TextView[values.length];

        Runnable refresh = () -> {
            for (int i = 0; i < values.length; i++) {
                boolean active = values[i] == selectedHolder[0];
                TextView chip = chips[i];
                chip.setTextColor(active ? WHITE : TEXT_BODY);
                chip.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                chip.setBackground(roundRect(
                        active ? TEAL : WHITE,
                        dp(ctx, 10),
                        active ? TEAL : BORDER,
                        dp(ctx, 1)
                ));
            }
        };

        for (int i = 0; i < values.length; i++) {
            final int value = values[i];
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                selectedHolder[0] = value;
                refresh.run();
                if (onChanged != null) onChanged.accept(value);
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(ctx, 40), 1f
            );
            if (i > 0) lp.leftMargin = dp(ctx, 6);
            chips[i] = chip;
            row.addView(chip, lp);
        }

        refresh.run();
        parent.addView(row);
    }

    // =========================================
    // 8. TRO GIUP VA HO TRO
    // =========================================

    private static void showHelp(Activity activity, View root) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);

        LinearLayout body = createVerticalContainer(activity);
        final DialogHandle[] menuHolder = new DialogHandle[1];

        body.addView(createMenuRow(
                activity,
                "📘",
                TEAL_SOFT,
                en ? "User guide" : "Hướng dẫn sử dụng",
                en ? "Walkthrough for all 5 admin tabs"
                        : "Chi tiết thao tác trên 5 tab quản trị",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showUserGuide(activity);
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "❓",
                BLUE_SOFT,
                en ? "Frequently asked questions" : "Câu hỏi thường gặp (FAQ)",
                en ? "Search common issues & quick fixes"
                        : "Tìm kiếm nhanh lỗi thường gặp và cách xử lý",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showFaq(activity);
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "📞",
                0xFFFEF3C7,
                en ? "Contact support" : "Liên hệ hỗ trợ",
                en ? "Call, email or copy diagnostics safely"
                        : "Gọi điện, gửi email và sao chép thông tin chẩn đoán",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showContactSupport(activity, root);
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "ℹ️",
                SURFACE_MUTED,
                en ? "App information" : "Thông tin ứng dụng",
                en ? "Version, device & session status"
                        : "Phiên bản, thiết bị và trạng thái phiên",
                v -> {
                    dismissQuietly(menuHolder[0]);
                    showAppInfo(activity, root);
                }
        ));

        menuHolder[0] = showCustomDialog(
                activity,
                en ? "Help & support" : "Trợ giúp & hỗ trợ",
                en ? "Carely Hospital Admin Center" : "Trung tâm hỗ trợ quản trị Carely",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showUserGuide(Activity activity) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);

        LinearLayout body = createVerticalContainer(activity);
        String[][] sections = en
                ? new String[][]{
                {"1. Overview", "Track active doctors, total patients, today's appointments, revenue and open invoice management (UC24)."},
                {"2. Duty schedule", "Create, edit and assign doctor shifts across departments."},
                {"3. Appointments", "Search and filter appointments by date, department, doctor and status."},
                {"4. Staff", "Manage doctors, patients and jump to the Departments screen."},
                {"5. Profile", "Change password, set notifications, switch language, edit hospital info and sign out."}
        }
                : new String[][]{
                {"1. Tổng quan", "Theo dõi bác sĩ đang hoạt động, tổng bệnh nhân, lịch hẹn hôm nay, doanh thu và mở nhanh quản lý hóa đơn (UC24)."},
                {"2. Lịch trực", "Tạo, sửa và phân công ca trực cho bác sĩ theo khoa."},
                {"3. Lịch hẹn", "Tra cứu và lọc lịch khám theo ngày, khoa, bác sĩ và trạng thái."},
                {"4. Nhân sự", "Quản lý danh sách bác sĩ, bệnh nhân và mở mục Khoa / Phòng ban."},
                {"5. Cá nhân", "Đổi mật khẩu, cài đặt thông báo, ngôn ngữ, thông tin bệnh viện và đăng xuất an toàn."}
        };

        for (int i = 0; i < sections.length; i++) {
            LinearLayout card = createCardBox(activity, SURFACE_SOFT, BORDER);
            TextView title = new TextView(activity);
            title.setText(sections[i][0]);
            title.setTextColor(TEAL_DARK);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            title.setTypeface(null, Typeface.BOLD);
            card.addView(title);
            card.addView(createBodyText(activity, sections[i][1]), marginTop(activity, 3));
            body.addView(card, i < sections.length - 1
                    ? marginBottom(activity, 8)
                    : new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
        }

        showCustomDialog(
                activity,
                en ? "User guide" : "Hướng dẫn sử dụng",
                en ? "Quick reference for admins" : "Hướng dẫn nhanh theo từng tab",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showFaq(Activity activity) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);

        final String[][] items = en
                ? new String[][]{
                {"Data fails to load or shows HTTP 401?", "Check your Internet connection. If the session expired, open Account security -> Refresh login session, or sign out and sign in again."},
                {"Cannot find an appointment?", "Reset filters for date, department, doctor and status in the Appointments tab."},
                {"How do I change my password?", "Go to Profile -> Account security -> Change password. You need your current password to verify."},
                {"Forgot your password?", "Use Account security -> Send password reset email, or contact the system manager."},
                {"How do I switch accounts?", "Scroll down on Profile, tap Sign out, then log in with the new email and password."}
        }
                : new String[][]{
                {"Không tải được dữ liệu hoặc báo lỗi HTTP 401?", "Kiểm tra kết nối Internet. Nếu phiên hết hạn, vào Bảo mật tài khoản -> Làm mới phiên đăng nhập, hoặc đăng xuất rồi đăng nhập lại."},
                {"Không tìm thấy lịch hẹn?", "Kiểm tra và xóa bớt các bộ lọc ngày, khoa, bác sĩ và trạng thái tại tab Lịch hẹn."},
                {"Làm thế nào để đổi mật khẩu?", "Vào Cá nhân -> Bảo mật tài khoản -> Đổi mật khẩu. Bạn cần nhập mật khẩu hiện tại để xác thực."},
                {"Quên mật khẩu thì xử lý thế nào?", "Dùng mục Gửi email đặt lại mật khẩu trong Bảo mật tài khoản, hoặc liên hệ quản trị hệ thống."},
                {"Muốn đổi sang tài khoản khác?", "Bấm nút Đăng xuất ở cuối trang Cá nhân, sau đó đăng nhập lại bằng email khác."}
        };

        final boolean[] expanded = new boolean[items.length];
        expanded[0] = true;

        LinearLayout body = createVerticalContainer(activity);

        EditText search = createStyledEditText(
                activity,
                en ? "Search questions..." : "Tìm nhanh câu hỏi...",
                InputType.TYPE_CLASS_TEXT,
                EditorInfo.IME_ACTION_SEARCH
        );
        body.addView(search, marginBottom(activity, 10));

        final LinearLayout listContainer = new LinearLayout(activity);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        body.addView(listContainer);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            listContainer.removeAllViews();
            String query = search.getText() == null
                    ? "" : search.getText().toString().trim().toLowerCase(Locale.ROOT);
            int shown = 0;

            for (int i = 0; i < items.length; i++) {
                final int idx = i;
                String q = items[i][0];
                String a = items[i][1];
                if (!query.isEmpty()
                        && !q.toLowerCase(Locale.ROOT).contains(query)
                        && !a.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                shown++;

                LinearLayout card = createCardBox(activity, SURFACE_SOFT, BORDER);
                TextView tvQ = new TextView(activity);
                tvQ.setText((expanded[idx] ? "▾  " : "▸  ") + q);
                tvQ.setTextColor(TEXT_PRIMARY);
                tvQ.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                tvQ.setTypeface(null, Typeface.BOLD);
                card.addView(tvQ);

                if (expanded[idx]) {
                    card.addView(createBodyText(activity, a), marginTop(activity, 6));
                }

                card.setOnClickListener(v -> {
                    expanded[idx] = !expanded[idx];
                    renderRef[0].run();
                });

                listContainer.addView(card, marginBottom(activity, 8));
            }

            if (shown == 0) {
                listContainer.addView(createCaption(
                        activity,
                        en ? "No matching questions found." : "Không tìm thấy câu hỏi phù hợp."
                ));
            }
        };

        renderRef[0].run();

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                renderRef[0].run();
            }
        });

        showCustomDialog(
                activity,
                en ? "Frequently asked questions" : "Câu hỏi thường gặp",
                en ? "Tap a question to expand" : "Chạm vào từng câu để mở / thu gọn",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showContactSupport(Activity activity, View root) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        SharedPreferences prefs = getPrefs(activity);

        String hospitalName = prefs.getString(KEY_HOSPITAL_NAME, DEFAULT_HOSPITAL_NAME);
        String phone = prefs.getString(KEY_HOSPITAL_PHONE, DEFAULT_HOSPITAL_PHONE);
        String emailSupport = prefs.getString(KEY_HOSPITAL_EMAIL, DEFAULT_HOSPITAL_EMAIL);
        String hours = prefs.getString(KEY_HOSPITAL_HOURS, DEFAULT_HOSPITAL_HOURS);
        String adminEmail = resolveCurrentEmail(activity, root);

        LinearLayout body = createVerticalContainer(activity);

        LinearLayout infoCard = createCardBox(activity, SURFACE_SOFT, BORDER);
        addKeyValueRow(infoCard, activity, en ? "Hospital" : "Bệnh viện", hospitalName);
        addKeyValueRow(infoCard, activity, "Hotline", phone);
        addKeyValueRow(infoCard, activity, "Email", emailSupport);
        addKeyValueRow(infoCard, activity, en ? "Hours" : "Giờ làm việc", hours);
        body.addView(infoCard, marginBottom(activity, 12));

        body.addView(createMenuRow(
                activity,
                "📞",
                TEAL_SOFT,
                en ? "Call hotline" : "Gọi hotline hỗ trợ",
                phone,
                v -> {
                    String dialNumber = phone.replaceAll("[^0-9+]", "");
                    if (dialNumber.isEmpty()) {
                        toast(activity, en
                                ? "Hotline number is empty."
                                : "Chưa có số hotline hợp lệ.");
                        return;
                    }
                    Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + dialNumber));
                    startSafeIntent(activity, dial, en
                            ? "No phone app found on this device."
                            : "Không tìm thấy ứng dụng gọi điện.");
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "✉️",
                BLUE_SOFT,
                en ? "Send support email" : "Gửi email hỗ trợ",
                emailSupport,
                v -> {
                    Intent mail = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + emailSupport));
                    mail.putExtra(Intent.EXTRA_SUBJECT, "[Carely Admin Support] " + hospitalName);
                    mail.putExtra(Intent.EXTRA_TEXT, buildDiagnostics(activity, adminEmail));
                    startSafeIntent(activity, mail, en
                            ? "No email app found on this device."
                            : "Không tìm thấy ứng dụng gửi email.");
                }
        ), marginBottom(activity, 8));

        body.addView(createMenuRow(
                activity,
                "📋",
                SURFACE_MUTED,
                en ? "Copy diagnostics info" : "Sao chép thông tin chẩn đoán",
                en ? "Version & device only (no token/password)"
                        : "Chỉ gồm phiên bản và thiết bị (không chứa token/mật khẩu)",
                v -> {
                    copyToClipboard(activity, "Carely Diagnostics", buildDiagnostics(activity, adminEmail));
                    toast(activity, en
                            ? "Diagnostics copied to clipboard."
                            : "Đã sao chép thông tin chẩn đoán.");
                }
        ));

        showCustomDialog(
                activity,
                en ? "Contact support" : "Liên hệ hỗ trợ",
                en ? "Support channels" : "Kênh hỗ trợ kỹ thuật",
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static void showAppInfo(Activity activity, View root) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        SharedPreferences prefs = getPrefs(activity);
        SessionManager sm = new SessionManager(activity);

        String versionName = "1.0.0";
        long versionCode = 1;
        try {
            PackageInfo pi = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0);
            if (pi.versionName != null) versionName = pi.versionName;
            versionCode = getVersionCodeCompat(pi);
        } catch (PackageManager.NameNotFoundException ignored) {}

        LinearLayout body = createVerticalContainer(activity);
        LinearLayout card = createCardBox(activity, SURFACE_SOFT, BORDER);

        addKeyValueRow(card, activity, en ? "System" : "Tên hệ thống",
                prefs.getString(KEY_HOSPITAL_NAME, DEFAULT_HOSPITAL_NAME));
        addKeyValueRow(card, activity, en ? "Version" : "Phiên bản",
                versionName + " (" + versionCode + ")");
        addKeyValueRow(card, activity, en ? "Platform" : "Nền tảng",
                "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        addKeyValueRow(card, activity, en ? "Device" : "Thiết bị",
                Build.MANUFACTURER + " " + Build.MODEL);
        addKeyValueRow(card, activity, en ? "Signed in as" : "Tài khoản",
                resolveCurrentEmail(activity, root));
        addKeyValueRow(card, activity, en ? "Session" : "Trạng thái phiên",
                sm.hasSavedSession()
                        ? (en ? "Active" : "Đang hoạt động")
                        : (en ? "Not signed in" : "Chưa đăng nhập"));

        body.addView(card, marginBottom(activity, 10));
        body.addView(createCaption(
                activity,
                en ? "Carely Hospital Management System."
                        : "Hệ thống quản lý khám chữa bệnh Carely Hospital."
        ));

        showCustomDialog(
                activity,
                en ? "App information" : "Thông tin ứng dụng",
                null,
                body,
                null,
                en ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    // =========================================
    // 9. DANG XUAT
    // =========================================

    private static void showLogout(
            Activity activity,
            View root,
            Runnable onLogout
    ) {
        if (!isActivityAlive(activity)) return;
        boolean en = isEnglish(activity);
        String email = resolveCurrentEmail(activity, root);

        LinearLayout body = createVerticalContainer(activity);
        String text = en
                ? "Are you sure you want to sign out of Carely Hospital"
                  + (isBlank(email) ? "?" : "\n(" + email + ")?")
                : "Bạn có chắc chắn muốn đăng xuất khỏi Carely Hospital"
                  + (isBlank(email) ? "?" : "\n(" + email + ")?");
        body.addView(createBodyText(activity, text));

        showCustomDialog(
                activity,
                en ? "Sign out" : "Đăng xuất",
                null,
                body,
                en ? "Cancel" : "Hủy",
                en ? "Sign out" : "Đăng xuất",
                RED,
                null,
                v -> {
                    if (onLogout != null) {
                        onLogout.run();
                    } else {
                        showSimpleMessage(
                                activity,
                                en ? "Sign out" : "Đăng xuất",
                                en ? "Logout action is not connected."
                                        : "Chưa kết nối xử lý đăng xuất."
                        );
                    }
                },
                true
        );
    }

    // =========================================
    // 10. DICH NHAN TRONG TRANG CA NHAN (KHONG DOI XML)
    // =========================================

    private static void translateProfileTexts(View root, boolean toEnglish) {
        if (root == null) return;
        String[][] pairs = {
                {"CÀI ĐẶT HỆ THỐNG", "SYSTEM SETTINGS"},
                {"Bảo mật tài khoản", "Account security"},
                {"Đổi mật khẩu và bảo mật", "Password & security"},
                {"Thông báo", "Notifications"},
                {"Cài đặt thông báo", "Notification settings"},
                {"Quản lý thông báo", "Manage notifications"},
                {"Ngôn ngữ", "Language"},
                {"Tiếng Việt", "English"},
                {"Thiết lập bệnh viện", "Hospital settings"},
                {"Thông tin và phân quyền", "Info & permissions"},
                {"Trợ giúp & hỗ trợ", "Help & support"},
                {"Trung tâm hỗ trợ Carely", "Carely support center"},
                {"Đăng xuất", "Sign out"},
                {"Carely Hospital - Phiên bản 1.0.0", "Carely Hospital - Version 1.0.0"}
        };
        translateRecursive(root, pairs, toEnglish);
    }

    private static void translateRecursive(View view, String[][] pairs, boolean toEnglish) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            int id = tv.getId();
            if (id != R.id.profileAvatar && id != R.id.profileName && id != R.id.profileEmail) {
                CharSequence cs = tv.getText();
                if (cs != null) {
                    String current = cs.toString().trim();
                    for (String[] pair : pairs) {
                        String from = toEnglish ? pair[0] : pair[1];
                        String to = toEnglish ? pair[1] : pair[0];
                        if (current.equals(from)) {
                            tv.setText(to);
                            break;
                        }
                    }
                }
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                translateRecursive(vg.getChildAt(i), pairs, toEnglish);
            }
        }
    }

    // =========================================
    // 11. XAY DUNG GIAO DIEN DIALOG BO GOC
    // =========================================

    private static final class DialogHandle {
        final AlertDialog dialog;
        final TextView positiveBtn;
        final TextView negativeBtn;

        DialogHandle(AlertDialog dialog, TextView positiveBtn, TextView negativeBtn) {
            this.dialog = dialog;
            this.positiveBtn = positiveBtn;
            this.negativeBtn = negativeBtn;
        }
    }

    private static final class SwitchRowResult {
        final LinearLayout container;
        final Switch switchView;

        SwitchRowResult(LinearLayout container, Switch switchView) {
            this.container = container;
            this.switchView = switchView;
        }
    }

    private static DialogHandle showCustomDialog(
            Activity activity,
            String title,
            String subtitle,
            View bodyView,
            String negativeText,
            String positiveText,
            int positiveColor,
            View.OnClickListener onNegative,
            View.OnClickListener onPositive,
            boolean dismissOnPositive
    ) {
        if (!isActivityAlive(activity)) return null;

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(WHITE, dp(activity, 22), 0, 0));
        card.setPadding(dp(activity, 20), dp(activity, 18), dp(activity, 20), dp(activity, 16));

        // Header
        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(TEXT_PRIMARY);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        card.addView(tvTitle);

        if (!isBlank(subtitle)) {
            TextView tvSub = new TextView(activity);
            tvSub.setText(subtitle);
            tvSub.setTextColor(TEXT_MUTED);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            card.addView(tvSub, marginTop(activity, 2));
        }

        View headerDivider = createThinDivider(activity, BORDER_LIGHT);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1)
        );
        divLp.topMargin = dp(activity, 11);
        divLp.bottomMargin = dp(activity, 11);
        card.addView(headerDivider, divLp);

        // Inset 1dp ngang de vien 1.5dp khong bi cat mep trong ScrollView
        bodyView.setPadding(
                bodyView.getPaddingLeft() + dp(activity, 1),
                bodyView.getPaddingTop(),
                bodyView.getPaddingRight() + dp(activity, 1),
                bodyView.getPaddingBottom()
        );

        final int maxBodyHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.68f);
        ScrollView scroll = new ScrollView(activity) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int mode = MeasureSpec.getMode(heightMeasureSpec);
                int cappedHeight = mode == MeasureSpec.UNSPECIFIED
                        ? maxBodyHeight
                        : Math.min(MeasureSpec.getSize(heightMeasureSpec), maxBodyHeight);
                super.onMeasure(
                        widthMeasureSpec,
                        MeasureSpec.makeMeasureSpec(cappedHeight, MeasureSpec.AT_MOST)
                );
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(bodyView, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        card.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Duong ke tach footer nhe nhang
        View footerDivider = createThinDivider(activity, BORDER_LIGHT);
        LinearLayout.LayoutParams fDivLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1)
        );
        fDivLp.topMargin = dp(activity, 12);
        fDivLp.bottomMargin = dp(activity, 12);
        card.addView(footerDivider, fDivLp);

        // Footer buttons
        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(card)
                .create();

        TextView btnNeg = null;
        if (!isBlank(negativeText)) {
            btnNeg = createFooterButton(activity, negativeText, TEXT_BODY, false);
            btnNeg.setBackground(roundRect(SURFACE_MUTED, dp(activity, 11), 0, 0));
            btnNeg.setMinWidth(dp(activity, 68));
            btnNeg.setOnClickListener(v -> {
                if (onNegative != null) onNegative.onClick(v);
                dialog.dismiss();
            });
            LinearLayout.LayoutParams negLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            negLp.rightMargin = dp(activity, 8);
            footer.addView(btnNeg, negLp);
        }

        TextView btnPos = null;
        if (!isBlank(positiveText)) {
            btnPos = createFooterButton(activity, positiveText, WHITE, true);
            btnPos.setBackground(roundRect(positiveColor, dp(activity, 11), 0, 0));
            btnPos.setMinWidth(dp(activity, 84));
            btnPos.setOnClickListener(v -> {
                if (onPositive != null) onPositive.onClick(v);
                if (dismissOnPositive) dialog.dismiss();
            });
            footer.addView(btnPos);
        }

        card.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        dialog.show();

        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int width = Math.min((int) (screenWidth * 0.90f), dp(activity, 420));
            win.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        return new DialogHandle(dialog, btnPos, btnNeg);
    }

    private static void showSimpleMessage(Activity activity, String title, String message) {
        LinearLayout body = createVerticalContainer(activity);
        body.addView(createBodyText(activity, message));
        showCustomDialog(
                activity,
                title,
                null,
                body,
                null,
                isEnglish(activity) ? "Close" : "Đóng",
                TEAL,
                null,
                null,
                true
        );
    }

    private static LinearLayout createVerticalContainer(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        return ll;
    }

    private static LinearLayout createCardBox(Context ctx, int fillColor, int strokeColor) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(fillColor, dp(ctx, 14), strokeColor, dp(ctx, 1)));
        card.setPadding(dp(ctx, 13), dp(ctx, 11), dp(ctx, 13), dp(ctx, 11));
        return card;
    }

    private static View createMenuRow(
            Context ctx,
            String iconEmoji,
            int iconBg,
            String title,
            String subtitle,
            View.OnClickListener onClick
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundRect(SURFACE_SOFT, dp(ctx, 14), BORDER, dp(ctx, 1)));
        row.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(onClick);

        TextView icon = new TextView(ctx);
        icon.setText(iconEmoji);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(roundRect(iconBg, dp(ctx, 10), 0, 0));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38));
        iconLp.rightMargin = dp(ctx, 12);
        row.addView(icon, iconLp);

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(TEXT_PRIMARY);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        texts.addView(tvTitle);

        if (!isBlank(subtitle)) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextColor(TEXT_MUTED);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            texts.addView(tvSub, marginTop(ctx, 2));
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(ctx);
        arrow.setText("›");
        arrow.setTextColor(TEXT_MUTED);
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        arrow.setPadding(dp(ctx, 6), 0, dp(ctx, 2), 0);
        row.addView(arrow);

        return row;
    }

    private static SwitchRowResult createSwitchRow(
            Context ctx,
            String title,
            String subtitle,
            boolean checked,
            boolean bold
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(TEXT_PRIMARY);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tvTitle.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        textCol.addView(tvTitle);

        if (!isBlank(subtitle)) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextColor(TEXT_MUTED);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            textCol.addView(tvSub, marginTop(ctx, 2));
        }

        Switch sw = new Switch(ctx);
        sw.setChecked(checked);
        int[][] states = {
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        sw.setThumbTintList(new ColorStateList(states, new int[]{TEAL, SURFACE_MUTED}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{0xFF5EEAD4, 0xFFCBD5E1}));

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        swLp.leftMargin = dp(ctx, 10);
        row.addView(sw, swLp);

        row.setOnClickListener(v -> sw.setChecked(!sw.isChecked()));
        return new SwitchRowResult(row, sw);
    }

    private static LinearLayout createRoleCard(
            Context ctx,
            String badgeText,
            int badgeBg,
            int badgeFg,
            int cardBg,
            int cardBorder,
            String detail
    ) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(cardBg, dp(ctx, 13), cardBorder, dp(ctx, 1)));
        card.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));

        TextView badge = createBadge(ctx, badgeText, badgeBg, badgeFg);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bLp.bottomMargin = dp(ctx, 5);
        card.addView(badge, bLp);

        TextView tvDetail = new TextView(ctx);
        tvDetail.setText(detail);
        tvDetail.setTextColor(TEXT_BODY);
        tvDetail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvDetail.setLineSpacing(dp(ctx, 2), 1.0f);
        card.addView(tvDetail);

        return card;
    }

    private static TextView createBadge(Context ctx, String text, int bg, int fg) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setBackground(roundRect(bg, dp(ctx, 6), 0, 0));
        tv.setPadding(dp(ctx, 8), dp(ctx, 3), dp(ctx, 8), dp(ctx, 3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = dp(ctx, 6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private static TextView createSoftPillButton(Context ctx, String label) {
        TextView btn = new TextView(ctx);
        btn.setText(label);
        btn.setTextColor(TEAL_DARK);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setBackground(roundRect(TEAL_TINT, dp(ctx, 10), TEAL_BORDER, dp(ctx, 1)));
        btn.setPadding(dp(ctx, 12), dp(ctx, 7), dp(ctx, 12), dp(ctx, 7));
        btn.setClickable(true);
        btn.setFocusable(true);
        return btn;
    }

    private static LinearLayout wrapLeft(View child, int topMarginPx) {
        LinearLayout wrap = new LinearLayout(child.getContext());
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = topMarginPx;
        wrap.setLayoutParams(lp);
        wrap.addView(child);
        return wrap;
    }

    private static TextView createErrorBanner(Context ctx) {
        TextView tv = new TextView(ctx);
        tv.setTextColor(RED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setBackground(roundRect(RED_TINT, dp(ctx, 10), RED_BORDER, dp(ctx, 1)));
        tv.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        tv.setVisibility(View.GONE);
        return tv;
    }

    private static EditText addPasswordField(
            LinearLayout parent,
            Activity activity,
            String label,
            String hint,
            boolean en
    ) {
        parent.addView(createSectionLabel(activity, label), marginBottom(activity, 4));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundRect(SURFACE_SOFT, dp(activity, 12), BORDER, dp(activity, 1)));
        row.setPadding(dp(activity, 12), 0, dp(activity, 8), 0);

        final EditText et = new EditText(activity);
        et.setHint(hint);
        et.setHintTextColor(0xFF94A3B8);
        et.setTextColor(TEXT_PRIMARY);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        et.setBackgroundColor(Color.TRANSPARENT);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        et.setPadding(0, dp(activity, 10), 0, dp(activity, 10));

        et.setOnFocusChangeListener((v, hasFocus) -> {
            row.setBackground(roundRect(
                    hasFocus ? WHITE : SURFACE_SOFT,
                    dp(activity, 12),
                    hasFocus ? TEAL : BORDER,
                    hasFocus ? dpF(activity, 1.5f) : dp(activity, 1)
            ));
            row.setPadding(dp(activity, 12), 0, dp(activity, 8), 0);
        });

        final TextView toggle = new TextView(activity);
        toggle.setText(en ? "Show" : "Hiện");
        toggle.setTextColor(TEAL_DARK);
        toggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        toggle.setTypeface(null, Typeface.BOLD);
        toggle.setPadding(dp(activity, 8), dp(activity, 8), dp(activity, 6), dp(activity, 8));

        final boolean[] visible = {false};
        toggle.setOnClickListener(v -> {
            visible[0] = !visible[0];
            int cursor = et.getSelectionStart();
            if (visible[0]) {
                et.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                toggle.setText(en ? "Hide" : "Ẩn");
            } else {
                et.setTransformationMethod(PasswordTransformationMethod.getInstance());
                toggle.setText(en ? "Show" : "Hiện");
            }
            if (cursor >= 0 && cursor <= et.getText().length()) {
                et.setSelection(cursor);
            }
        });

        row.addView(et, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(toggle);

        parent.addView(row, marginBottom(activity, 10));
        return et;
    }

    private static EditText addTextField(
            LinearLayout parent,
            Context ctx,
            String label,
            String value,
            String hint,
            int inputType,
            int imeOptions
    ) {
        TextView lbl = createSectionLabel(ctx, label);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        parent.addView(lbl, marginBottom(ctx, 4));
        EditText et = createStyledEditText(ctx, hint, inputType, imeOptions);
        et.setText(value);
        parent.addView(et, marginBottom(ctx, 9));
        return et;
    }

    private static EditText createStyledEditText(
            Context ctx,
            String hint,
            int inputType,
            int imeOptions
    ) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0xFF94A3B8);
        et.setTextColor(TEXT_PRIMARY);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setImeOptions(imeOptions);
        applyInputStyle(et, ctx, false);
        et.setOnFocusChangeListener((v, hasFocus) -> applyInputStyle(et, ctx, hasFocus));
        return et;
    }

    private static void applyInputStyle(EditText et, Context ctx, boolean focused) {
        et.setBackground(roundRect(
                focused ? WHITE : SURFACE_SOFT,
                dp(ctx, 11),
                focused ? TEAL : BORDER,
                focused ? dpF(ctx, 1.5f) : dp(ctx, 1)
        ));
        et.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
    }

    private static void addKeyValueRow(
            LinearLayout parent,
            Context ctx,
            String key,
            String value
    ) {
        addKeyValueRowWithValueRef(parent, ctx, key, value);
    }

    private static TextView addKeyValueRowWithValueRef(
            LinearLayout parent,
            Context ctx,
            String key,
            String value
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(ctx, 3), 0, dp(ctx, 3));

        TextView tvKey = new TextView(ctx);
        tvKey.setText(key);
        tvKey.setTextColor(TEXT_MUTED);
        tvKey.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(
                dp(ctx, 108), ViewGroup.LayoutParams.WRAP_CONTENT
        );
        row.addView(tvKey, kLp);

        TextView tvVal = new TextView(ctx);
        tvVal.setText(isBlank(value) ? "—" : value);
        tvVal.setTextColor(TEXT_PRIMARY);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tvVal.setTypeface(null, Typeface.BOLD);
        row.addView(tvVal, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        parent.addView(row);
        return tvVal;
    }

    private static void addMatrixRow(
            LinearLayout parent,
            Context ctx,
            String feature,
            String adm,
            String doc,
            String pat,
            boolean header,
            boolean striped,
            boolean lastRow,
            boolean en
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 11), dp(ctx, header ? 7 : 6), dp(ctx, 8), dp(ctx, header ? 7 : 6));

        int r = dp(ctx, 13);
        if (header) {
            row.setBackground(roundRectCorners(SURFACE_MUTED, r, r, 0, 0));
        } else if (lastRow) {
            row.setBackground(roundRectCorners(striped ? SURFACE_SOFT : WHITE, 0, 0, r, r));
        } else {
            row.setBackgroundColor(striped ? SURFACE_SOFT : WHITE);
        }

        TextView tvF = new TextView(ctx);
        tvF.setText(feature);
        tvF.setSingleLine(true);
        tvF.setEllipsize(TextUtils.TruncateAt.END);
        tvF.setTextSize(TypedValue.COMPLEX_UNIT_SP, header ? 11f : 12f);
        tvF.setTextColor(header ? TEXT_MUTED : TEXT_BODY);
        tvF.setTypeface(null, header ? Typeface.BOLD : Typeface.NORMAL);
        row.addView(tvF, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        int wAdm = dp(ctx, en ? 42 : 46);
        int wOther = dp(ctx, 42);

        row.addView(createMatrixCell(ctx, adm, header, TEAL_DARK, TEAL_SOFT, wAdm));
        row.addView(createMatrixCell(ctx, doc, header, BLUE, BLUE_SOFT, wOther));
        row.addView(createMatrixCell(ctx, pat, header, SLATE_DARK, SURFACE_MUTED, wOther));
        parent.addView(row);

        if (!lastRow) {
            parent.addView(createThinDivider(ctx, BORDER_LIGHT));
        }
    }

    private static View createMatrixCell(
            Context ctx,
            String text,
            boolean header,
            int accentFg,
            int accentBg,
            int colWidthPx
    ) {
        LinearLayout cell = new LinearLayout(ctx);
        cell.setGravity(Gravity.CENTER);
        cell.setLayoutParams(new LinearLayout.LayoutParams(
                colWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);

        if (header) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(TEXT_MUTED);
        } else if ("✓".equals(text)) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(accentFg);
            tv.setBackground(roundRect(accentBg, dp(ctx, 6), 0, 0));
            tv.setPadding(dp(ctx, 7), dp(ctx, 1), dp(ctx, 7), dp(ctx, 1));
        } else if ("—".equals(text)) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            tv.setTextColor(0xFFCBD5E1);
        } else {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(accentFg);
            tv.setBackground(roundRect(accentBg, dp(ctx, 6), 0, 0));
            tv.setPadding(dp(ctx, 6), dp(ctx, 2), dp(ctx, 6), dp(ctx, 2));
        }

        cell.addView(tv);
        return cell;
    }

    private static TextView createFooterButton(
            Context ctx,
            String text,
            int textColor,
            boolean filled
    ) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(
                dp(ctx, filled ? 20 : 16),
                dp(ctx, 10),
                dp(ctx, filled ? 20 : 16),
                dp(ctx, 10)
        );
        return btn;
    }

    private static TextView createSectionLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_BODY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private static TextView createBodyText(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_BODY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setLineSpacing(dp(ctx, 2), 1.0f);
        return tv;
    }

    private static TextView createCaption(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_MUTED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setLineSpacing(dp(ctx, 1), 1.0f);
        return tv;
    }

    private static View createDivider(Context ctx) {
        return createThinDivider(ctx, BORDER);
    }

    private static View createThinDivider(Context ctx, int color) {
        View v = new View(ctx);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(ctx, 1)
        ));
        return v;
    }

    private static GradientDrawable roundRect(
            int fillColor,
            int radiusPx,
            int strokeColor,
            int strokeWidthPx
    ) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(radiusPx);
        if (strokeWidthPx > 0) {
            d.setStroke(strokeWidthPx, strokeColor);
        }
        return d;
    }

    private static GradientDrawable roundRectCorners(
            int fillColor,
            float topLeft,
            float topRight,
            float bottomRight,
            float bottomLeft
    ) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadii(new float[]{
                topLeft, topLeft,
                topRight, topRight,
                bottomRight, bottomRight,
                bottomLeft, bottomLeft
        });
        return d;
    }

    private static GradientDrawable oval(
            int fillColor,
            int strokeColor,
            int strokeWidthPx
    ) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fillColor);
        if (strokeWidthPx > 0) {
            d.setStroke(strokeWidthPx, strokeColor);
        }
        return d;
    }

    // =========================================
    // 12. CAC HAM HO TRO
    // =========================================

    @SuppressWarnings("deprecation")
    private static long getVersionCodeCompat(PackageInfo pi) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? pi.getLongVersionCode()
                : pi.versionCode;
    }

    private static String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "AD";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0]
                    .substring(0, Math.min(2, parts[0].length()))
                    .toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
    }

    private static String resolveCurrentEmail(Activity activity, View root) {
        if (activity != null) {
            String fromSession = new SessionManager(activity).getEmail();
            if (!isBlank(fromSession)) {
                return fromSession.trim();
            }
        }
        if (root != null) {
            TextView tv = root.findViewById(R.id.profileEmail);
            if (tv != null && tv.getText() != null) {
                String text = tv.getText().toString().trim();
                if (Patterns.EMAIL_ADDRESS.matcher(text).matches()) {
                    return text;
                }
            }
        }
        return "";
    }

    private static String formatExpiry(long expiresAtSeconds, boolean en) {
        if (expiresAtSeconds <= 0L) {
            return en ? "Active" : "Đang hoạt động";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault());
        return sdf.format(new Date(expiresAtSeconds * 1000L));
    }

    private static int passwordStrengthScore(String pwd) {
        int score = 0;
        if (pwd.length() >= 8) score++;
        if (pwd.length() >= 12) score++;
        boolean hasUpper = false, hasLower = false, hasDigit = false, hasSymbol = false;
        for (int i = 0; i < pwd.length(); i++) {
            char c = pwd.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSymbol = true;
        }
        if ((hasUpper && hasLower) || (hasDigit && (hasUpper || hasLower))) score++;
        if (hasSymbol && hasDigit) score++;
        return score;
    }

    private static String buildDiagnostics(Activity activity, String adminEmail) {
        String version = "1.0.0";
        try {
            PackageInfo pi = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0);
            if (pi.versionName != null) version = pi.versionName;
        } catch (PackageManager.NameNotFoundException ignored) {}

        SessionManager sm = new SessionManager(activity);
        return "App: Carely Hospital v" + version
                + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
                + "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL
                + "\nAdmin: " + (isBlank(adminEmail) ? "N/A" : adminEmail)
                + "\nLanguage: " + getLanguage(activity)
                + "\nHas session: " + sm.hasSavedSession();
    }

    private static boolean allTrue(SharedPreferences prefs, String prefix, String[] keys) {
        for (String key : keys) {
            if (!prefs.getBoolean(prefix + key, true)) return false;
        }
        return true;
    }

    private static boolean allChecked(Switch[] switches) {
        for (Switch sw : switches) {
            if (!sw.isChecked()) return false;
        }
        return true;
    }

    private static void showInlineError(TextView tvError, EditText focusField, String msg) {
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
        if (focusField != null) focusField.requestFocus();
    }

    private static void setDialogLoading(DialogHandle handle, boolean loading, String label) {
        if (handle == null) return;
        if (handle.positiveBtn != null) {
            handle.positiveBtn.setEnabled(!loading);
            handle.positiveBtn.setAlpha(loading ? 0.6f : 1f);
            handle.positiveBtn.setText(label);
        }
        if (handle.negativeBtn != null) {
            handle.negativeBtn.setEnabled(!loading);
        }
    }

    private static void dismissQuietly(DialogHandle handle) {
        if (handle != null && handle.dialog.isShowing()) {
            try {
                handle.dialog.dismiss();
            } catch (Exception ignored) {}
        }
    }

    private static void startSafeIntent(Activity activity, Intent intent, String fallbackMsg) {
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast(activity, fallbackMsg);
        }
    }

    private static void copyToClipboard(Context ctx, String label, String text) {
        ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
        }
    }

    private static SharedPreferences getPrefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static String emailPrefix(String email) {
        return email.trim().toLowerCase(Locale.ROOT) + "_";
    }

    private static void setClick(View root, int id, Runnable action) {
        View view = root.findViewById(id);
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }

    private static boolean isActivityAlive(Activity activity) {
        return activity != null && !activity.isFinishing() && !activity.isDestroyed();
    }

    private static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    private static int dpF(Context ctx, float value) {
        return Math.max(1, Math.round(value * ctx.getResources().getDisplayMetrics().density));
    }

    private static LinearLayout.LayoutParams marginTop(Context ctx, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(ctx, topDp);
        return lp;
    }

    private static LinearLayout.LayoutParams marginBottom(Context ctx, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = dp(ctx, bottomDp);
        return lp;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}