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

package org.tengel.planisphere.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.MainActivity;
import org.tengel.planisphere.MoonPhaseView;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import org.tengel.planisphere.SpecimenGlyphView;
import java.util.ArrayList;
import androidx.annotation.NonNull;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.DialogFragment;

/**
 * Style D (D03) Archival Museum Specimen Card for celestial object details:
 * Prussian-blue specimen header banner with gold hairline frame, 3-column
 * headline metrics strip, structured hairline astronomical ledger, safe external
 * reference links, and Locate-on-Chart + OK actions.
 */
public class ObjectDetailsDialog extends DialogFragment
{
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        Context ctx = requireContext();
        Bundle args = getArguments();
        ArrayList<String> keys = args != null ? args.getStringArrayList("keys") : null;
        ArrayList<String> values = args != null ? args.getStringArrayList("values") : null;
        ArrayList<String> links = args != null ? args.getStringArrayList("links") : null;
        String name = args != null ? args.getString("name") : getString(R.string.unknown);
        String subtitle = args != null ? args.getString("subtitle") : null;
        String typeBadge = args != null ? args.getString("typeBadge") : null;
        String specimenKind = args != null ? args.getString("specimenKind", "STAR") : "STAR";
        int glyphTint = args != null ? args.getInt("glyphTint", 0xFFFFC875) : 0xFFFFC875;
        boolean hasCoords = args != null && args.getBoolean("hasCoords", false);
        double azimuth = args != null ? args.getDouble("azimuth", 0.0) : 0.0;
        double elevation = args != null ? args.getDouble("elevation", 0.0) : 0.0;
        double moonPhase = args != null ? args.getDouble("moonPhase", 50.0) : 50.0;
        boolean moonWaxing = args == null || args.getBoolean("moonWaxing", true);
        boolean isNightRed = Settings.instance().getStyle() == R.style.AppThemeNight;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasSurfaceCard),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1.2f, 20f));
        card.setPadding(AtlasTheme.dp(ctx, 8), AtlasTheme.dp(ctx, 8),
                AtlasTheme.dp(ctx, 8), AtlasTheme.dp(ctx, 14));

        // 1. Prussian-blue celestial specimen banner
        card.addView(buildSpecimenBanner(ctx, name, subtitle, typeBadge,
                specimenKind, glyphTint, moonPhase, moonWaxing, isNightRed));

        // 2. Extract up to 3 headline metrics for the 3-column strip
        ArrayList<String> metricKeys = new ArrayList<>();
        ArrayList<String> metricVals = new ArrayList<>();
        ArrayList<String> ledgerKeys = new ArrayList<>();
        ArrayList<String> ledgerVals = new ArrayList<>();

        if (keys != null && values != null)
        {
            int count = Math.min(keys.size(), values.size());
            String magKey = getString(R.string.apparent_magnitude);
            String specKey = getString(R.string.spectral_type);
            String distLyKey = getString(R.string.distance_light_years);
            String phaseKey = getString(R.string.phase);
            String distEarthKey = getString(R.string.distance_earth);
            String messierKey = getString(R.string.messier_id);
            String typeKey = getString(R.string.type);

            for (int i = 0; i < count; ++i)
            {
                String k = keys.get(i);
                String v = values.get(i);
                if (typeKey.equals(k) && typeBadge != null && !typeBadge.isEmpty())
                {
                    continue;
                }
                if (metricKeys.size() < 3 && (magKey.equals(k) || specKey.equals(k)
                        || distLyKey.equals(k) || phaseKey.equals(k)
                        || distEarthKey.equals(k) || messierKey.equals(k)))
                {
                    metricKeys.add(k);
                    metricVals.add(v);
                }
                else
                {
                    ledgerKeys.add(k);
                    ledgerVals.add(v);
                }
            }
        }

        if (!metricKeys.isEmpty())
        {
            card.addView(buildMetricsStrip(ctx, metricKeys, metricVals));
        }

        // 3. Scrollable hairline astronomical ledger + external links
        ScrollView sv = new ScrollView(ctx);
        int maxLedgerH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.42f);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sv.setLayoutParams(svLp);

        LinearLayout ledger = new LinearLayout(ctx);
        ledger.setOrientation(LinearLayout.VERTICAL);
        ledger.setPadding(AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 6),
                AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 6));

        int inkPrimary = AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        int inkSecondary = AtlasTheme.color(ctx, R.attr.atlasInkSecondary);
        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);
        int accent = AtlasTheme.color(ctx, R.attr.atlasAccent);

        for (int i = 0; i < ledgerKeys.size(); ++i)
        {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, AtlasTheme.dp(ctx, 8), 0, AtlasTheme.dp(ctx, 8));

            TextView kTv = new TextView(ctx);
            kTv.setText(ledgerKeys.get(i));
            kTv.setTextColor(inkSecondary);
            kTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            kTv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f));
            kTv.setPadding(0, 0, AtlasTheme.dp(ctx, 8), 0);
            row.addView(kTv);

            TextView vTv = new TextView(ctx);
            vTv.setText(ledgerVals.get(i));
            vTv.setTextColor(inkPrimary);
            vTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            vTv.setGravity(Gravity.END);
            vTv.setTextIsSelectable(true);
            vTv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f));
            row.addView(vTv);
            ledger.addView(row);

            View div = new View(ctx);
            div.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, AtlasTheme.dp(ctx, 0.7f))));
            div.setBackgroundColor(hairline);
            div.setAlpha(0.75f);
            ledger.addView(div);
        }

        if (links != null && !links.isEmpty())
        {
            LinearLayout linksRow = new LinearLayout(ctx);
            linksRow.setOrientation(LinearLayout.HORIZONTAL);
            linksRow.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            linksRow.setPadding(0, AtlasTheme.dp(ctx, 10), 0, AtlasTheme.dp(ctx, 4));
            for (int i = 0; i < links.size(); ++i)
            {
                TextView tv = new TextView(ctx);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                tv.setLinkTextColor(accent);
                tv.setTextColor(inkSecondary);
                tv.setMovementMethod(LinkUtils.SafeLinkMovementMethod.getInstance());
                tv.setText(HtmlCompat.fromHtml(links.get(i), HtmlCompat.FROM_HTML_MODE_LEGACY));
                tv.setPadding(0, 0, AtlasTheme.dp(ctx, 16), 0);
                linksRow.addView(tv);
            }
            ledger.addView(linksRow);
        }

        sv.addView(ledger);
        if (ledgerKeys.size() > 7)
        {
            svLp.height = maxLedgerH;
        }
        card.addView(sv);

        // 4. Bottom Action Row (Locate on Chart + OK)
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 12),
                AtlasTheme.dp(ctx, 12), 0);

        if (hasCoords)
        {
            TextView locateBtn = new TextView(ctx);
            locateBtn.setText(R.string.action_locate_on_chart);
            locateBtn.setTextColor(accent);
            locateBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            locateBtn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            locateBtn.setGravity(Gravity.CENTER);
            locateBtn.setMinimumHeight(AtlasTheme.dp(ctx, 44));
            locateBtn.setLayoutParams(new LinearLayout.LayoutParams(
                    0, AtlasTheme.dp(ctx, 44), 1f));
            locateBtn.setBackground(AtlasTheme.rippleSurface(ctx,
                    AtlasTheme.roundedRect(ctx, Color.TRANSPARENT, accent, 1.2f, 10f), accent));
            locateBtn.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity)
                {
                    ((MainActivity) getActivity()).focusObjectFromDetails(azimuth, elevation, name);
                }
                dismiss();
            });
            actions.addView(locateBtn);

            View gap = new View(ctx);
            gap.setLayoutParams(new LinearLayout.LayoutParams(AtlasTheme.dp(ctx, 10), 1));
            actions.addView(gap);
        }

        TextView okBtn = new TextView(ctx);
        okBtn.setText(R.string.ok);
        okBtn.setTextColor(AtlasTheme.color(ctx, R.attr.atlasAccentInk));
        okBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        okBtn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setLayoutParams(new LinearLayout.LayoutParams(
                0, AtlasTheme.dp(ctx, 44), 1f));
        okBtn.setBackground(AtlasTheme.rippleSurface(ctx,
                AtlasTheme.roundedRect(ctx, accent, 0, 0f, 10f),
                AtlasTheme.color(ctx, R.attr.atlasAccentInk)));
        okBtn.setOnClickListener(v -> dismiss());
        actions.addView(okBtn);

        card.addView(actions);
        dialog.setContentView(card);

        Window w = dialog.getWindow();
        if (w != null)
        {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
            int targetW = Math.min(AtlasTheme.dp(ctx, 380), screenW - AtlasTheme.dp(ctx, 36));
            w.setLayout(targetW, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
        }
        return dialog;
    }

    private View buildSpecimenBanner(Context ctx, String name, String subtitle, String typeBadge,
                                     String specimenKind, int glyphTint,
                                     double moonPhase, boolean moonWaxing, boolean isNightRed)
    {
        FrameLayout banner = new FrameLayout(ctx);
        banner.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPlateHeroBg),
                AtlasTheme.color(ctx, R.attr.atlasGold), 0.9f, 14f));
        banner.setPadding(AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 4),
                AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 4));

        LinearLayout inner = new LinearLayout(ctx);
        inner.setOrientation(LinearLayout.HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 12),
                AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 12));
        int gold = AtlasTheme.color(ctx, R.attr.atlasGold);
        int softGold = Color.argb(120, Color.red(gold), Color.green(gold), Color.blue(gold));
        inner.setBackground(AtlasTheme.roundedRect(ctx, Color.TRANSPARENT, softGold, 0.8f, 10f));

        if ("MOON".equals(specimenKind))
        {
            MoonPhaseView mpv = new MoonPhaseView(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    AtlasTheme.dp(ctx, 42), AtlasTheme.dp(ctx, 42));
            lp.setMarginEnd(AtlasTheme.dp(ctx, 12));
            mpv.setLayoutParams(lp);
            mpv.setLunarPhase(moonPhase, moonWaxing, isNightRed);
            inner.addView(mpv);
        }
        else
        {
            SpecimenGlyphView gv = new SpecimenGlyphView(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    AtlasTheme.dp(ctx, 42), AtlasTheme.dp(ctx, 42));
            lp.setMarginEnd(AtlasTheme.dp(ctx, 12));
            gv.setLayoutParams(lp);
            SpecimenGlyphView.Kind kind;
            try
            {
                kind = SpecimenGlyphView.Kind.valueOf(specimenKind);
            }
            catch (Exception e)
            {
                kind = SpecimenGlyphView.Kind.STAR;
            }
            gv.configure(kind, isNightRed ? 0xFFFF5252 : glyphTint, false);
            inner.addView(gv);
        }

        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(ctx);
        titleTv.setText(name);
        titleTv.setTypeface(Typeface.SERIF, Typeface.BOLD);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        titleTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasPlateHeroText));
        titleTv.setMaxLines(2);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleCol.addView(titleTv);

        if (subtitle != null && !subtitle.isEmpty())
        {
            TextView subTv = new TextView(ctx);
            subTv.setText(subtitle);
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            subTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasPlateHeroSub));
            subTv.setPadding(0, AtlasTheme.dp(ctx, 2), 0, 0);
            subTv.setMaxLines(1);
            subTv.setEllipsize(TextUtils.TruncateAt.END);
            titleCol.addView(subTv);
        }
        inner.addView(titleCol);

        if (typeBadge != null && !typeBadge.isEmpty())
        {
            TextView pill = new TextView(ctx);
            pill.setText(typeBadge);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            pill.setTextColor(AtlasTheme.color(ctx, R.attr.atlasPlateHeroSub));
            pill.setPadding(AtlasTheme.dp(ctx, 10), AtlasTheme.dp(ctx, 4),
                    AtlasTheme.dp(ctx, 10), AtlasTheme.dp(ctx, 4));
            int badgeFill = Color.argb(46, Color.red(gold), Color.green(gold), Color.blue(gold));
            pill.setBackground(AtlasTheme.roundedRect(ctx, badgeFill, gold, 0.9f, 99f));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.setMarginStart(AtlasTheme.dp(ctx, 8));
            pill.setLayoutParams(plp);
            inner.addView(pill);
        }

        banner.addView(inner);
        return banner;
    }

    private View buildMetricsStrip(Context ctx, ArrayList<String> keys, ArrayList<String> vals)
    {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 10),
                AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 10));

        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);
        int inkPrimary = AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        int inkSecondary = AtlasTheme.color(ctx, R.attr.atlasInkSecondary);

        for (int i = 0; i < keys.size(); ++i)
        {
            if (i > 0)
            {
                View vDiv = new View(ctx);
                vDiv.setLayoutParams(new LinearLayout.LayoutParams(
                        Math.max(1, AtlasTheme.dp(ctx, 0.8f)), LinearLayout.LayoutParams.MATCH_PARENT));
                vDiv.setBackgroundColor(hairline);
                row.addView(vDiv);
            }
            LinearLayout col = new LinearLayout(ctx);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            col.setPadding(AtlasTheme.dp(ctx, 4), 0, AtlasTheme.dp(ctx, 4), 0);

            TextView kTv = new TextView(ctx);
            kTv.setText(keys.get(i));
            kTv.setTextColor(inkSecondary);
            kTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            kTv.setGravity(Gravity.CENTER);
            kTv.setMaxLines(1);
            kTv.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(kTv);

            TextView vTv = new TextView(ctx);
            vTv.setText(vals.get(i));
            vTv.setTextColor(inkPrimary);
            vTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            vTv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            vTv.setGravity(Gravity.CENTER);
            vTv.setMaxLines(1);
            vTv.setEllipsize(TextUtils.TruncateAt.END);
            vTv.setPadding(0, AtlasTheme.dp(ctx, 3), 0, 0);
            col.addView(vTv);
            row.addView(col);
        }

        wrap.addView(row);

        View botRule = new View(ctx);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, AtlasTheme.dp(ctx, 0.8f)));
        blp.setMargins(AtlasTheme.dp(ctx, 10), 0, AtlasTheme.dp(ctx, 10), 0);
        botRule.setLayoutParams(blp);
        botRule.setBackgroundColor(hairline);
        wrap.addView(botRule);

        return wrap;
    }
}
