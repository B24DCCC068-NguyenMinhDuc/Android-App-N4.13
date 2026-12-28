
package com.carely.hospital;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class AdminPatientChoiceDialog {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF173D35;
    private static final int MUTED = 0xFF718681;
    private static final int BORDER = 0xFFE1ECE8;
    private static final int MINT = 0xFFE5F7F1;
    private static final int WHITE = Color.WHITE;

    private AdminPatientChoiceDialog() {
    }

    public interface OnSelected {
        void onSelected(int index);
    }

    public static void show(
            Activity activity,
            View anchor,
            String title,
            String[] options,
            int selectedIndex,
            OnSelected listener
    ) {

        if (activity == null
                || activity.isFinishing()
                || activity.isDestroyed()
                || options == null
                || options.length == 0) {
            return;
        }

        // ==================================
        // 1. AN BAN PHIM DANG MO
        // ==================================

        InputMethodManager keyboard =
                (InputMethodManager)
                        activity.getSystemService(
                                Context.INPUT_METHOD_SERVICE
                        );

        View focused = activity.getCurrentFocus();

        if (keyboard != null) {

            if (focused != null) {

                keyboard.hideSoftInputFromWindow(
                        focused.getWindowToken(),
                        0
                );

                focused.clearFocus();
            }

            if (anchor != null) {

                keyboard.hideSoftInputFromWindow(
                        anchor.getWindowToken(),
                        0
                );
            }
        }

        // ==================================
        // 2. TAO DIALOG
        // ==================================

        Dialog dialog = new Dialog(activity);

        dialog.requestWindowFeature(
                Window.FEATURE_NO_TITLE
        );

        LinearLayout panel =
                new LinearLayout(activity);

        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setFocusableInTouchMode(true);

        panel.setPadding(
                dp(activity, 18),
                dp(activity, 18),
                dp(activity, 18),
                dp(activity, 14)
        );

        panel.setBackground(
                rounded(
                        activity,
                        WHITE,
                        WHITE,
                        19
                )
        );

        panel.setClipToOutline(true);

        // ==================================
        // 3. HEADER
        // ==================================

        LinearLayout header =
                new LinearLayout(activity);

        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView heading = text(
                activity,
                title,
                18,
                DARK,
                true
        );

        header.addView(
                heading,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView close = text(
                activity,
                "×",
                26,
                MUTED,
                false
        );

        close.setGravity(Gravity.CENTER);

        header.addView(
                close,
                new LinearLayout.LayoutParams(
                        dp(activity, 36),
                        dp(activity, 36)
                )
        );

        panel.addView(header);

        // ==================================
        // 4. DANH SACH LUA CHON
        // ==================================

        ScrollView scroll =
                new ScrollView(activity);

        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout list =
                new LinearLayout(activity);

        list.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(list);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                );

        scrollParams.topMargin = dp(activity, 12);

        panel.addView(scroll, scrollParams);

        for (int i = 0; i < options.length; i++) {

            final int index = i;
            boolean selected = i == selectedIndex;

            LinearLayout item =
                    new LinearLayout(activity);

            item.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            item.setGravity(Gravity.CENTER_VERTICAL);

            item.setPadding(
                    dp(activity, 14),
                    0,
                    dp(activity, 14),
                    0
            );

            item.setBackground(
                    rounded(
                            activity,
                            selected ? MINT : WHITE,
                            selected ? 0xFF9CDBCC : BORDER,
                            11
                    )
            );

            LinearLayout.LayoutParams itemParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(activity, 48)
                    );

            itemParams.bottomMargin = dp(activity, 8);

            list.addView(item, itemParams);

            TextView label = text(
                    activity,
                    options[i],
                    14,
                    selected ? TEAL : DARK,
                    selected
            );

            item.addView(
                    label,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f
                    )
            );

            if (selected) {

                TextView check = text(
                        activity,
                        "✓",
                        18,
                        TEAL,
                        true
                );

                item.addView(check);
            }

            item.setClickable(true);
            item.setFocusable(true);

            item.setOnClickListener(v -> {

                dialog.dismiss();

                if (listener != null) {
                    listener.onSelected(index);
                }
            });
        }

        close.setOnClickListener(
                v -> dialog.dismiss()
        );

        // ==================================
        // 5. HIEN THI POPUP
        // ==================================

        dialog.setContentView(panel);

        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            window.setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_ALWAYS_HIDDEN
            );

            window.addFlags(
                    WindowManager.LayoutParams
                            .FLAG_ALT_FOCUSABLE_IM
            );

            int screenWidth =
                    activity.getResources()
                            .getDisplayMetrics()
                            .widthPixels;

            int screenHeight =
                    activity.getResources()
                            .getDisplayMetrics()
                            .heightPixels;

            int desiredHeight =
                    dp(activity, 77 + options.length * 56);

            window.setLayout(
                    Math.min(
                            screenWidth - dp(activity, 36),
                            dp(activity, 410)
                    ),
                    Math.min(
                            desiredHeight,
                            (int) (screenHeight * 0.75f)
                    )
            );

            window.setGravity(Gravity.CENTER);
        }

        panel.requestFocus();
    }

    // ==================================
    // 6. HAM TAO TEXT
    // ==================================

    private static TextView text(
            Activity activity,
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
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    // ==================================
    // 7. BACKGROUND BO GOC
    // ==================================

    private static GradientDrawable rounded(
            Activity activity,
            int fill,
            int stroke,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(fill);

        drawable.setCornerRadius(
                dp(activity, radius)
        );

        drawable.setStroke(
                dp(activity, 1),
                stroke
        );

        return drawable;
    }

    private static int dp(
            Activity activity,
            int value
    ) {

        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
