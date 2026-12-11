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
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.MoonPhaseView;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import org.tengel.planisphere.SpecimenGlyphView;
import java.util.List;
import java.util.Locale;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Style D (D02) Tonight's Sky Digest Bottom Sheet featuring the Prussian-blue
 * Sun/Astronomical-Darkness & live MoonPhaseView hero plate, archival planet
 * card, and high-altitude Messier deep-sky card.
 */
public class TonightDialog extends BottomSheetDialogFragment
{
    public interface Listener
    {
        TonightSummary buildTonightSummary();
        void onSearchItemSelected(SearchItem item, boolean openDetails);
    }

    private Listener mListener;

    @Override
    public int getTheme()
    {
        return R.style.AtlasBottomSheetDialog;
    }

    @Override
    public void onAttach(@NonNull Context context)
    {
        super.onAttach(context);
        if (context instanceof Listener)
        {
            mListener = (Listener) context;
        }
        else
        {
            throw new ClassCastException(context + " must implement TonightDialog.Listener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState)
    {
        Context ctx = requireContext();
        TonightSummary summary = mListener.buildTonightSummary();
        boolean isNightRed = Settings.instance().getStyle() == R.style.AppThemeNight;

        BottomSheetDialog dialog = new BottomSheetDialog(ctx, getTheme());

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(AtlasTheme.topRoundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasSurfaceCard),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1.0f, 24f));

        String subtitle = (summary != null) ? summary.headerText : null;
        sheet.addView(AtlasTheme.buildSheetHeader(ctx,
                getString(R.string.action_tonight), subtitle, true, v -> dismiss()));

        ScrollView scrollView = new ScrollView(ctx);
        int maxH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.66f);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, maxH));

        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 14),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 14));

        if (summary != null)
        {
            // 1. Prussian-Blue Sun & Moon Hero Plate (matches D02 design!)
            content.addView(buildHeroPlate(ctx, summary, isNightRed));

            // 2. Solar System Planets archival card
            addSectionHeader(ctx, content, getString(R.string.tonight_section_planets));
            content.addView(buildRowCard(ctx, summary.planetRows, true, isNightRed));

            // 3. Featured high-altitude Messier DSOs archival card
            addSectionHeader(ctx, content, getString(R.string.tonight_section_messier));
            content.addView(buildRowCard(ctx, summary.messierRows, false, isNightRed));
        }

        scrollView.addView(content);
        sheet.addView(scrollView);

        // Centered archival Close pill
        LinearLayout footer = new LinearLayout(ctx);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 8),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 16));

        TextView closeBtn = new TextView(ctx);
        closeBtn.setText(R.string.action_close);
        closeBtn.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkPrimary));
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setPadding(AtlasTheme.dp(ctx, 28), AtlasTheme.dp(ctx, 9),
                AtlasTheme.dp(ctx, 28), AtlasTheme.dp(ctx, 9));
        closeBtn.setBackground(AtlasTheme.rippleSurface(ctx,
                AtlasTheme.roundedRect(ctx,
                        AtlasTheme.color(ctx, R.attr.atlasPageBg),
                        AtlasTheme.color(ctx, R.attr.atlasHairline), 1f, 10f),
                AtlasTheme.color(ctx, R.attr.atlasAccent)));
        closeBtn.setOnClickListener(v -> dismiss());
        footer.addView(closeBtn);
        sheet.addView(footer);

        dialog.setContentView(sheet);
        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<?> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });
        return dialog;
    }

    private View buildHeroPlate(Context ctx, TonightSummary summary, boolean isNightRed)
    {
        FrameLayout outer = new FrameLayout(ctx);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        olp.bottomMargin = AtlasTheme.dp(ctx, 14);
        outer.setLayoutParams(olp);
        outer.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPlateHeroBg),
                AtlasTheme.color(ctx, R.attr.atlasGold), 1f, 16f));
        outer.setPadding(AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 4),
                AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 4));

        // Inner fine gold frame
        LinearLayout inner = new LinearLayout(ctx);
        inner.setOrientation(LinearLayout.HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 12),
                AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 12));
        int goldColor = AtlasTheme.color(ctx, R.attr.atlasGold);
        int softGoldStroke = Color.argb(115, Color.red(goldColor), Color.green(goldColor), Color.blue(goldColor));
        inner.setBackground(AtlasTheme.roundedRect(ctx, Color.TRANSPARENT, softGoldStroke, 0.85f, 12f));

        int heroText = AtlasTheme.color(ctx, R.attr.atlasPlateHeroText);
        int heroSub = AtlasTheme.color(ctx, R.attr.atlasPlateHeroSub);

        // Left half: Sun & Astronomical Darkness
        LinearLayout sunCol = new LinearLayout(ctx);
        sunCol.setOrientation(LinearLayout.VERTICAL);
        sunCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.05f));
        sunCol.setPadding(0, 0, AtlasTheme.dp(ctx, 8), 0);

        TextView sunTitle = new TextView(ctx);
        sunTitle.setText(R.string.tonight_section_sun);
        sunTitle.setTextColor(heroSub);
        sunTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        sunTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        sunCol.addView(sunTitle);

        TextView sunLine1 = new TextView(ctx);
        String riseStr = summary.sunRiseShort != null ? summary.sunRiseShort : "--:--";
        String setStr = summary.sunSetShort != null ? summary.sunSetShort : "--:--";
        sunLine1.setText(getString(R.string.set).replace("（本地时间）", "").replace(" (local)", "")
                + " " + setStr + " · "
                + getString(R.string.rise).replace("（本地时间）", "").replace(" (local)", "")
                + " " + riseStr);
        sunLine1.setTextColor(heroText);
        sunLine1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        sunLine1.setPadding(0, AtlasTheme.dp(ctx, 5), 0, 0);
        sunCol.addView(sunLine1);

        TextView sunLine2 = new TextView(ctx);
        String duskStr = summary.astroDuskShort != null ? summary.astroDuskShort : "--:--";
        String dawnStr = summary.astroDawnShort != null ? summary.astroDawnShort : "--:--";
        sunLine2.setText(getString(R.string.tonight_astro_darkness) + " " + duskStr + "–" + dawnStr);
        sunLine2.setTextColor(heroText);
        sunLine2.setAlpha(0.88f);
        sunLine2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        sunLine2.setPadding(0, AtlasTheme.dp(ctx, 3), 0, 0);
        sunCol.addView(sunLine2);

        if (summary.sunTarget != null)
        {
            sunCol.setClickable(true);
            sunCol.setOnClickListener(v -> {
                mListener.onSearchItemSelected(summary.sunTarget, false);
                dismiss();
            });
        }
        inner.addView(sunCol);

        // Center vertical gold hairline
        View vDiv = new View(ctx);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                Math.max(1, AtlasTheme.dp(ctx, 0.8f)), AtlasTheme.dp(ctx, 48));
        vlp.setMargins(AtlasTheme.dp(ctx, 2), 0, AtlasTheme.dp(ctx, 10), 0);
        vDiv.setLayoutParams(vlp);
        vDiv.setBackgroundColor(softGoldStroke);
        inner.addView(vDiv);

        // Right half: Live MoonPhaseView + Phase & Rise/Set
        LinearLayout moonCol = new LinearLayout(ctx);
        moonCol.setOrientation(LinearLayout.HORIZONTAL);
        moonCol.setGravity(Gravity.CENTER_VERTICAL);
        moonCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        MoonPhaseView moonView = new MoonPhaseView(ctx);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                AtlasTheme.dp(ctx, 38), AtlasTheme.dp(ctx, 38));
        mlp.setMarginEnd(AtlasTheme.dp(ctx, 8));
        moonView.setLayoutParams(mlp);
        moonView.setLunarPhase(summary.moonPhasePercent, summary.moonIsWaxing, isNightRed);
        moonCol.addView(moonView);

        LinearLayout moonText = new LinearLayout(ctx);
        moonText.setOrientation(LinearLayout.VERTICAL);
        moonText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView moonTitle = new TextView(ctx);
        String phaseName = summary.moonPhaseName != null ? summary.moonPhaseName : getString(R.string.moon);
        moonTitle.setText(String.format(Locale.getDefault(), "%s %.0f%%", phaseName, summary.moonPhasePercent));
        moonTitle.setTextColor(heroText);
        moonTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        moonTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        moonTitle.setMaxLines(1);
        moonTitle.setEllipsize(TextUtils.TruncateAt.END);
        moonText.addView(moonTitle);

        TextView moonTimes = new TextView(ctx);
        String mRise = summary.moonRiseShort != null ? summary.moonRiseShort : "--:--";
        String mSet = summary.moonSetShort != null ? summary.moonSetShort : "--:--";
        moonTimes.setText("↑ " + mRise + " · ↓ " + mSet);
        moonTimes.setTextColor(heroSub);
        moonTimes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        moonTimes.setPadding(0, AtlasTheme.dp(ctx, 3), 0, 0);
        moonText.addView(moonTimes);
        moonCol.addView(moonText);

        if (summary.moonTarget != null)
        {
            moonCol.setClickable(true);
            moonCol.setOnClickListener(v -> {
                mListener.onSearchItemSelected(summary.moonTarget, false);
                dismiss();
            });
            moonCol.setOnLongClickListener(v -> {
                mListener.onSearchItemSelected(summary.moonTarget, true);
                dismiss();
                return true;
            });
        }
        inner.addView(moonCol);
        outer.addView(inner);
        return outer;
    }

    private void addSectionHeader(Context ctx, LinearLayout parent, String title)
    {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, AtlasTheme.dp(ctx, 4), 0, AtlasTheme.dp(ctx, 6));

        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.SERIF, Typeface.BOLD);
        tv.setPadding(0, 0, AtlasTheme.dp(ctx, 10), 0);
        row.addView(tv);

        View rule = new View(ctx);
        rule.setLayoutParams(new LinearLayout.LayoutParams(0, Math.max(1, AtlasTheme.dp(ctx, 0.75f)), 1f));
        rule.setBackgroundColor(AtlasTheme.color(ctx, R.attr.atlasHairline));
        row.addView(rule);

        parent.addView(row);
    }

    private View buildRowCard(Context ctx, List<TonightSummary.Row> rows,
                              boolean isPlanetSection, boolean isNightRed)
    {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = AtlasTheme.dp(ctx, 14);
        card.setLayoutParams(clp);
        card.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPageBg),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1f, 14f));

        if (rows == null || rows.isEmpty())
        {
            TextView empty = new TextView(ctx);
            empty.setText(R.string.tonight_none_above_horizon);
            empty.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            empty.setPadding(AtlasTheme.dp(ctx, 14), AtlasTheme.dp(ctx, 14),
                    AtlasTheme.dp(ctx, 14), AtlasTheme.dp(ctx, 14));
            card.addView(empty);
            return card;
        }

        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);
        int inkPrimary = AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        int inkSecondary = AtlasTheme.color(ctx, R.attr.atlasInkSecondary);
        int accent = AtlasTheme.color(ctx, R.attr.atlasAccent);

        for (int i = 0; i < rows.size(); ++i)
        {
            final TonightSummary.Row row = rows.get(i);
            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 10),
                    AtlasTheme.dp(ctx, 12), AtlasTheme.dp(ctx, 10));
            item.setMinimumHeight(AtlasTheme.dp(ctx, 56));

            SpecimenGlyphView glyph = new SpecimenGlyphView(ctx);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    AtlasTheme.dp(ctx, 30), AtlasTheme.dp(ctx, 30));
            glp.setMarginEnd(AtlasTheme.dp(ctx, 10));
            glyph.setLayoutParams(glp);
            if (isPlanetSection)
            {
                String key = row.locateTarget != null ? row.locateTarget.refKey : "";
                boolean saturn = "Saturn".equalsIgnoreCase(key);
                int pTint = isNightRed ? 0xFFFF5252
                        : ("Mars".equalsIgnoreCase(key) ? 0xFFC25438
                        : ("Venus".equalsIgnoreCase(key) ? 0xFFD4A74A : 0xFFB6893A));
                glyph.configure(saturn ? SpecimenGlyphView.Kind.RINGED_PLANET : SpecimenGlyphView.Kind.PLANET,
                        pTint, false);
            }
            else
            {
                glyph.configure(SpecimenGlyphView.Kind.MESSIER,
                        isNightRed ? 0xFFFF5252 : inkPrimary, false);
            }
            item.addView(glyph);

            LinearLayout textCol = new LinearLayout(ctx);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            textCol.setPadding(0, 0, AtlasTheme.dp(ctx, 8), 0);

            TextView labelTv = new TextView(ctx);
            labelTv.setText(row.label);
            labelTv.setTextColor(inkPrimary);
            labelTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            labelTv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            textCol.addView(labelTv);

            TextView detailTv = new TextView(ctx);
            detailTv.setText(row.detail.replace("\n", " · "));
            detailTv.setTextColor(inkSecondary);
            detailTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            detailTv.setMaxLines(2);
            detailTv.setEllipsize(TextUtils.TruncateAt.END);
            detailTv.setPadding(0, AtlasTheme.dp(ctx, 2), 0, 0);
            textCol.addView(detailTv);
            item.addView(textCol);

            if (row.locateTarget != null)
            {
                TextView altTv = new TextView(ctx);
                altTv.setText(getString(R.string.tonight_alt_short, row.locateTarget.elevation) + " ›");
                altTv.setTextColor(row.locateTarget.elevation >= 0 ? accent : inkSecondary);
                altTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                altTv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
                item.addView(altTv);

                item.setClickable(true);
                item.setFocusable(true);
                item.setBackground(AtlasTheme.rippleSurface(ctx,
                        AtlasTheme.roundedRect(ctx, Color.TRANSPARENT, 0, 0f, 8f), accent));
                item.setOnClickListener(v -> {
                    mListener.onSearchItemSelected(row.locateTarget, false);
                    dismiss();
                });
                item.setOnLongClickListener(v -> {
                    mListener.onSearchItemSelected(row.locateTarget, true);
                    dismiss();
                    return true;
                });
            }

            card.addView(item);

            if (i < rows.size() - 1)
            {
                View div = new View(ctx);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, AtlasTheme.dp(ctx, 0.75f)));
                dlp.setMargins(AtlasTheme.dp(ctx, 12), 0, AtlasTheme.dp(ctx, 12), 0);
                div.setLayoutParams(dlp);
                div.setBackgroundColor(hairline);
                card.addView(div);
            }
        }
        return card;
    }
}
