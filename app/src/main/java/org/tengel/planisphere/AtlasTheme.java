/*
 * Copyright (C) 2020 Timo Engel
 * Modified 2026-12-09 by Haoke Community Optimization
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.tengel.planisphere;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.AttrRes;
import androidx.core.graphics.drawable.DrawableCompat;

/**
 * Shared Vintage Celestial Atlas (Style D) visual tokens, drawable builders,
 * archival headers, and motion helpers across Light, Dark, and Night themes.
 */
public final class AtlasTheme
{
    private AtlasTheme()
    { }

    public static int color(Context ctx, @AttrRes int attr)
    {
        TypedValue tv = new TypedValue();
        if (ctx != null && ctx.getTheme().resolveAttribute(attr, tv, true))
        {
            return tv.data;
        }
        return Color.GRAY;
    }

    public static int dp(Context ctx, float dp)
    {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    public static float dpf(Context ctx, float dp)
    {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    public static boolean isReducedMotion(Context ctx)
    {
        if (ctx == null)
        {
            return false;
        }
        try
        {
            float scale = android.provider.Settings.Global.getFloat(
                    ctx.getContentResolver(),
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f);
            return scale <= 0.01f;
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    public static void pulseTap(View view)
    {
        if (view == null || isReducedMotion(view.getContext()))
        {
            return;
        }
        view.animate().cancel();
        view.setScaleX(0.94f);
        view.setScaleY(0.94f);
        view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(140)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static GradientDrawable roundedRect(Context ctx, int fillColor, int strokeColor,
                                               float strokeDp, float radiusDp)
    {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadius(dpf(ctx, radiusDp));
        if (strokeDp > 0f)
        {
            d.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeColor);
        }
        return d;
    }

    public static GradientDrawable topRoundedRect(Context ctx, int fillColor, int strokeColor,
                                                  float strokeDp, float topRadiusDp)
    {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        float r = dpf(ctx, topRadiusDp);
        d.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        if (strokeDp > 0f)
        {
            d.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeColor);
        }
        return d;
    }

    public static GradientDrawable circle(Context ctx, int fillColor, int strokeColor, float strokeDp)
    {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fillColor);
        if (strokeDp > 0f)
        {
            d.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeColor);
        }
        return d;
    }

    public static Drawable rippleSurface(Context ctx, Drawable content, int rippleColor)
    {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
        {
            int translucent = Color.argb(44, Color.red(rippleColor),
                    Color.green(rippleColor), Color.blue(rippleColor));
            return new RippleDrawable(ColorStateList.valueOf(translucent), content, content);
        }
        return content;
    }

    public static Drawable tintedIcon(Context ctx, int drawableRes, int tintColor)
    {
        Drawable raw = androidx.core.content.ContextCompat.getDrawable(ctx, drawableRes);
        if (raw == null)
        {
            return null;
        }
        Drawable wrapped = DrawableCompat.wrap(raw.mutate());
        DrawableCompat.setTint(wrapped, tintColor);
        return wrapped;
    }

    /**
     * Applies archival paper background, hairline border, and crisp button styling
     * to a standard AlertDialog without relying on API-23+ ?attr XML shapes.
     */
    public static void styleAlertDialog(Context ctx, AlertDialog dialog)
    {
        if (ctx == null || dialog == null)
        {
            return;
        }
        Window w = dialog.getWindow();
        if (w != null)
        {
            GradientDrawable bg = roundedRect(ctx,
                    color(ctx, R.attr.atlasSurfaceCard),
                    color(ctx, R.attr.atlasHairline),
                    1.0f, 20f);
            int inset = dp(ctx, 16);
            w.setBackgroundDrawable(new InsetDrawable(bg, inset, inset, inset, inset));
        }
        int accent = color(ctx, R.attr.atlasAccent);
        int secondary = color(ctx, R.attr.atlasInkSecondary);
        Button pos = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (pos != null)
        {
            pos.setTextColor(accent);
            pos.setAllCaps(false);
            pos.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        }
        Button neg = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (neg != null)
        {
            neg.setTextColor(secondary);
            neg.setAllCaps(false);
        }
        Button neu = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        if (neu != null)
        {
            neu.setTextColor(accent);
            neu.setAllCaps(false);
        }
    }

    /**
     * Builds the Style D editorial header used at the top of bottom sheets and dialogs:
     * drag handle + serif title + optional subtitle + close button + archival double-rule divider.
     */
    public static LinearLayout buildSheetHeader(Context ctx, String title, String subtitle,
                                                boolean showDragHandle, View.OnClickListener onClose)
    {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        if (showDragHandle)
        {
            View handle = new View(ctx);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 4));
            hlp.gravity = Gravity.CENTER_HORIZONTAL;
            hlp.topMargin = dp(ctx, 10);
            hlp.bottomMargin = dp(ctx, 6);
            handle.setLayoutParams(hlp);
            handle.setBackground(roundedRect(ctx, color(ctx, R.attr.atlasDoubleRule), 0, 0f, 2f));
            root.addView(handle);
        }

        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(dp(ctx, 20), dp(ctx, showDragHandle ? 4 : 16), dp(ctx, 12), dp(ctx, 10));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTypeface(Typeface.SERIF, Typeface.BOLD);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        titleTv.setTextColor(color(ctx, R.attr.atlasInkPrimary));
        textCol.addView(titleTv);

        if (subtitle != null && !subtitle.isEmpty())
        {
            TextView subTv = new TextView(ctx);
            subTv.setText(subtitle);
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            subTv.setTextColor(color(ctx, R.attr.atlasInkSecondary));
            subTv.setPadding(0, dp(ctx, 2), 0, 0);
            textCol.addView(subTv);
        }
        titleRow.addView(textCol);

        if (onClose != null)
        {
            ImageButton closeBtn = new ImageButton(ctx);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 44));
            closeBtn.setLayoutParams(clp);
            closeBtn.setBackground(rippleSurface(ctx,
                    circle(ctx, Color.TRANSPARENT, 0, 0f), color(ctx, R.attr.atlasInkSecondary)));
            closeBtn.setImageDrawable(tintedIcon(ctx, R.drawable.ic_action_close,
                    color(ctx, R.attr.atlasInkSecondary)));
            closeBtn.setContentDescription(ctx.getString(R.string.action_close));
            closeBtn.setOnClickListener(onClose);
            titleRow.addView(closeBtn);
        }
        root.addView(titleRow);

        root.addView(buildDoubleRule(ctx, 20));
        return root;
    }

    /**
     * Signature archival double-rule divider (1dp rule + 2.5dp gap + 0.75dp rule).
     */
    public static LinearLayout buildDoubleRule(Context ctx, int marginHorizontalDp)
    {
        LinearLayout rules = new LinearLayout(ctx);
        rules.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        int mh = dp(ctx, marginHorizontalDp);
        lp.setMargins(mh, 0, mh, 0);
        rules.setLayoutParams(lp);

        int ruleColor = color(ctx, R.attr.atlasDoubleRule);

        View topRule = new View(ctx);
        topRule.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1f))));
        topRule.setBackgroundColor(ruleColor);
        rules.addView(topRule);

        View botRule = new View(ctx);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 0.75f)));
        blp.topMargin = Math.max(2, dp(ctx, 2.5f));
        botRule.setLayoutParams(blp);
        botRule.setBackgroundColor(ruleColor);
        botRule.setAlpha(0.75f);
        rules.addView(botRule);

        return rules;
    }
}
