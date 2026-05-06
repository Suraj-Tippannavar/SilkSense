package com.example.silksense;

import android.content.Context;
import android.util.DisplayMetrics;

/**
 * Utility class for responsive spacing based on screen size
 * Automatically adjusts padding/margins for all phone sizes
 */
public class ResponsiveSpacing {

    /**
     * Get responsive header padding (top padding for headers)
     * Small phones (< 500dp): 20dp
     * Medium phones (500-700dp): 32dp
     * Large phones (> 700dp): 40dp
     */
    public static int getHeaderPaddingTop(Context context) {
        int screenWidth = getScreenWidthDp(context);

        if (screenWidth < 500) {
            return dpToPx(context, 20);
        } else if (screenWidth < 700) {
            return dpToPx(context, 32);
        } else {
            return dpToPx(context, 40);
        }
    }

    /**
     * Get responsive header padding (horizontal)
     * Small phones: 16dp
     * Medium phones: 24dp
     * Large phones: 32dp
     */
    public static int getHeaderPaddingHorizontal(Context context) {
        int screenWidth = getScreenWidthDp(context);

        if (screenWidth < 500) {
            return dpToPx(context, 16);
        } else if (screenWidth < 700) {
            return dpToPx(context, 24);
        } else {
            return dpToPx(context, 32);
        }
    }

    /**
     * Get responsive content padding
     * Small phones: 16dp
     * Medium phones: 24dp
     * Large phones: 32dp
     */
    public static int getContentPadding(Context context) {
        int screenWidth = getScreenWidthDp(context);

        if (screenWidth < 500) {
            return dpToPx(context, 16);
        } else if (screenWidth < 700) {
            return dpToPx(context, 24);
        } else {
            return dpToPx(context, 32);
        }
    }

    /**
     * Get responsive section margin
     * Small phones: 20dp
     * Medium phones: 32dp
     * Large phones: 40dp
     */
    public static int getSectionMargin(Context context) {
        int screenWidth = getScreenWidthDp(context);

        if (screenWidth < 500) {
            return dpToPx(context, 20);
        } else if (screenWidth < 700) {
            return dpToPx(context, 32);
        } else {
            return dpToPx(context, 40);
        }
    }

    /**
     * Convert DP to Pixels
     */
    public static int dpToPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    /**
     * Get screen width in DP
     */
    public static int getScreenWidthDp(Context context) {
        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        return Math.round(displayMetrics.widthPixels / displayMetrics.density);
    }
}