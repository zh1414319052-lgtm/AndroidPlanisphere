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

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.GraduatedSeekBar;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import java.util.Locale;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Style D (D04) Magnitude & Display Quick Control Bottom Sheet:
 * 0.1 mag graduated slider, 4 selectable environment presets (with Prussian-blue
 * active card), 6 common sky layer toggles + full 15-layer entry, and 3-segment
 * interface theme selector.
 */
public class MagnitudeDialog extends BottomSheetDialogFragment
{
    private UpdateListener mListener;
    private final int[] mPresetValues = {35, 50, 60, 80};
    private final TextView[] mPresetCards = new TextView[4];
    private final TextView[] mThemeSegments = new TextView[3];
    private int mSelectedThemeIdx;

    @Override
    public int getTheme()
    {
        return R.style.AtlasBottomSheetDialog;
    }

    @Override
    public void onAttach(@NonNull Context context)
    {
        super.onAttach(context);
        try
        {
            mListener = (UpdateListener) context;
        }
        catch (ClassCastException e)
        {
            throw new ClassCastException(context + " must implement UpdateListener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState)
    {
        Context ctx = requireContext();
        Settings s = Settings.instance();
        mSelectedThemeIdx = s.getStyleIndex();

        BottomSheetDialog dialog = new BottomSheetDialog(ctx, getTheme());

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(AtlasTheme.topRoundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasSurfaceCard),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1.0f, 24f));

        sheet.addView(AtlasTheme.buildSheetHeader(ctx,
                getString(R.string.magnitude_sheet_title), null, true, v -> dismiss()));

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 14),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 16));

        int inkPrimary = AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        int inkSecondary = AtlasTheme.color(ctx, R.attr.atlasInkSecondary);
        int accent = AtlasTheme.color(ctx, R.attr.atlasAccent);
        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);

        // 1. Magnitude precision card
        LinearLayout magCard = new LinearLayout(ctx);
        magCard.setOrientation(LinearLayout.VERTICAL);
        magCard.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPageBg), hairline, 1f, 14f));
        magCard.setPadding(AtlasTheme.dp(ctx, 14), AtlasTheme.dp(ctx, 12),
                AtlasTheme.dp(ctx, 14), AtlasTheme.dp(ctx, 14));

        LinearLayout magTop = new LinearLayout(ctx);
        magTop.setOrientation(LinearLayout.HORIZONTAL);
        magTop.setGravity(Gravity.CENTER_VERTICAL);

        TextView magTitle = new TextView(ctx);
        magTitle.setText(R.string.magnitude_limit_label);
        magTitle.setTextColor(inkPrimary);
        magTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        magTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        magTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        magTop.addView(magTitle);

        final TextView valueText = new TextView(ctx);
        valueText.setTextColor(accent);
        valueText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        valueText.setTypeface(Typeface.SERIF, Typeface.BOLD);
        magTop.addView(valueText);
        magCard.addView(magTop);

        TextView hintText = new TextView(ctx);
        hintText.setText(R.string.magnitude_scale_hint);
        hintText.setTextColor(inkSecondary);
        hintText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hintText.setPadding(0, AtlasTheme.dp(ctx, 3), 0, AtlasTheme.dp(ctx, 8));
        magCard.addView(hintText);

        final GraduatedSeekBar seekBar = new GraduatedSeekBar(ctx);
        seekBar.configureScale(17, 4, false);
        seekBar.setMax(85);
        int initialProgress = Math.max(0, Math.min(85, Math.round(s.getMaxMagnitudeFloat() * 10f)));
        seekBar.setProgress(initialProgress);
        updateValueLabel(valueText, initialProgress);
        magCard.addView(seekBar);

        LinearLayout presetRow = new LinearLayout(ctx);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        presetRow.setPadding(0, AtlasTheme.dp(ctx, 10), 0, 0);
        int[] presetLabels = {
                R.string.mag_preset_city,
                R.string.mag_preset_suburb,
                R.string.mag_preset_dark,
                R.string.mag_preset_scope
        };
        for (int i = 0; i < mPresetValues.length; ++i)
        {
            final int idx = i;
            final int target = mPresetValues[i];
            if (i > 0)
            {
                View sp = new View(ctx);
                sp.setLayoutParams(new LinearLayout.LayoutParams(AtlasTheme.dp(ctx, 8), 1));
                presetRow.addView(sp);
            }
            TextView cardBtn = new TextView(ctx);
            cardBtn.setText(presetLabels[i]);
            cardBtn.setGravity(Gravity.CENTER);
            cardBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            cardBtn.setLineSpacing(0f, 1.15f);
            cardBtn.setPadding(AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 8),
                    AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 8));
            cardBtn.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            cardBtn.setClickable(true);
            cardBtn.setFocusable(true);
            cardBtn.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                seekBar.setProgress(target);
            });
            mPresetCards[idx] = cardBtn;
            presetRow.addView(cardBtn);
        }
        refreshPresetHighlight(ctx, initialProgress);
        magCard.addView(presetRow);
        body.addView(magCard);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
        {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser)
            {
                updateValueLabel(valueText, progress);
                refreshPresetHighlight(ctx, progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb)
            { }

            @Override
            public void onStopTrackingTouch(SeekBar sb)
            { }
        });

        // 2. Quick Sky Layer Toggles (2-column grid matching D04)
        LinearLayout layerHeader = new LinearLayout(ctx);
        layerHeader.setOrientation(LinearLayout.HORIZONTAL);
        layerHeader.setGravity(Gravity.CENTER_VERTICAL);
        layerHeader.setPadding(0, AtlasTheme.dp(ctx, 16), 0, AtlasTheme.dp(ctx, 8));

        TextView layerTitle = new TextView(ctx);
        layerTitle.setText(R.string.section_sky_layers);
        layerTitle.setTextColor(inkSecondary);
        layerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        layerTitle.setTypeface(Typeface.SERIF, Typeface.BOLD);
        layerTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        layerHeader.addView(layerTitle);

        TextView moreLayers = new TextView(ctx);
        moreLayers.setText(R.string.more_display_options);
        moreLayers.setTextColor(accent);
        moreLayers.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        moreLayers.setClickable(true);
        moreLayers.setOnClickListener(v -> {
            dismiss();
            if (getActivity() != null)
            {
                new DisplayOptionsDialog().show(getActivity().getSupportFragmentManager(), "DisplayOptionsDialog");
            }
        });
        layerHeader.addView(moreLayers);
        body.addView(layerHeader);

        final CheckBox cbConstLines = buildToggleChip(ctx, getString(R.string.constellation_lines), s.isConstLinesEnabled());
        final CheckBox cbConstNames = buildToggleChip(ctx, getString(R.string.constellation_names), s.isConstNamesEnabled());
        final CheckBox cbStarColors = buildToggleChip(ctx, getString(R.string.star_colors), s.isStarColorsEnabled());
        final CheckBox cbDso = buildToggleChip(ctx, getString(R.string.layer_dso_short), s.isDsoEnabled());
        final CheckBox cbEcliptic = buildToggleChip(ctx, getString(R.string.layer_ecliptic_equator),
                s.isEclipticEnabled() || s.isEquatorEnabled());
        final CheckBox cbAzGrid = buildToggleChip(ctx, getString(R.string.azimuthal_grid), s.isAzGridEnabled());

        body.addView(buildToggleRow(ctx, cbConstLines, cbConstNames));
        body.addView(buildToggleRow(ctx, cbStarColors, cbDso));
        body.addView(buildToggleRow(ctx, cbEcliptic, cbAzGrid));

        // 3. 3-Segment Interface Theme Switcher
        TextView themeTitle = new TextView(ctx);
        themeTitle.setText(R.string.section_theme);
        themeTitle.setTextColor(inkSecondary);
        themeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        themeTitle.setTypeface(Typeface.SERIF, Typeface.BOLD);
        themeTitle.setPadding(0, AtlasTheme.dp(ctx, 12), 0, AtlasTheme.dp(ctx, 8));
        body.addView(themeTitle);

        LinearLayout themeStrip = new LinearLayout(ctx);
        themeStrip.setOrientation(LinearLayout.HORIZONTAL);
        themeStrip.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPageBg), hairline, 1f, 10f));
        themeStrip.setPadding(AtlasTheme.dp(ctx, 3), AtlasTheme.dp(ctx, 3),
                AtlasTheme.dp(ctx, 3), AtlasTheme.dp(ctx, 3));

        int[] themeNames = {
                R.string.theme_light_atlas,
                R.string.theme_dark_atlas,
                R.string.theme_night_atlas
        };
        for (int i = 0; i < 3; ++i)
        {
            final int tIdx = i;
            TextView seg = new TextView(ctx);
            seg.setText(themeNames[i]);
            seg.setGravity(Gravity.CENTER);
            seg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            seg.setLayoutParams(new LinearLayout.LayoutParams(
                    0, AtlasTheme.dp(ctx, 38), 1f));
            seg.setClickable(true);
            seg.setFocusable(true);
            seg.setOnClickListener(v -> {
                mSelectedThemeIdx = tIdx;
                refreshThemeSegments(ctx);
            });
            mThemeSegments[i] = seg;
            themeStrip.addView(seg);
        }
        refreshThemeSegments(ctx);
        body.addView(themeStrip);

        // 4. Full-width Terracotta Primary Apply CTA
        TextView applyBtn = new TextView(ctx);
        applyBtn.setText(R.string.action_apply);
        applyBtn.setTextColor(AtlasTheme.color(ctx, R.attr.atlasAccentInk));
        applyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        applyBtn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        applyBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AtlasTheme.dp(ctx, 48));
        alp.topMargin = AtlasTheme.dp(ctx, 18);
        applyBtn.setLayoutParams(alp);
        applyBtn.setBackground(AtlasTheme.rippleSurface(ctx,
                AtlasTheme.roundedRect(ctx, accent, 0, 0f, 12f),
                AtlasTheme.color(ctx, R.attr.atlasAccentInk)));
        applyBtn.setOnClickListener(v -> {
            int oldTheme = s.getStyleIndex();
            s.setMaxMagnitudeFloat(seekBar.getProgress() / 10.0f);
            s.setConstLinesEnabled(cbConstLines.isChecked());
            s.setConstNamesEnabled(cbConstNames.isChecked());
            s.setStarColorsEnabled(cbStarColors.isChecked());
            s.setDsoEnabled(cbDso.isChecked());
            boolean eclEq = cbEcliptic.isChecked();
            s.setEclipticEnabled(eclEq);
            s.setAzGridEnabled(cbAzGrid.isChecked());

            if (mSelectedThemeIdx != oldTheme)
            {
                s.setStyleIndex(mSelectedThemeIdx);
                Activity act = getActivity();
                dismiss();
                if (act != null)
                {
                    act.recreate();
                }
            }
            else
            {
                if (mListener != null)
                {
                    mListener.update();
                }
                dismiss();
            }
        });
        body.addView(applyBtn);

        scroll.addView(body);
        sheet.addView(scroll);

        dialog.setContentView(sheet);
        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<?> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });
        return dialog;
    }

    private CheckBox buildToggleChip(Context ctx, String label, boolean checked)
    {
        CheckBox cb = new CheckBox(ctx);
        cb.setText(label);
        cb.setChecked(checked);
        cb.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkPrimary));
        cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        cb.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        cb.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        cb.setPadding(AtlasTheme.dp(ctx, 10), AtlasTheme.dp(ctx, 6),
                AtlasTheme.dp(ctx, 10), AtlasTheme.dp(ctx, 6));
        cb.setMinimumHeight(AtlasTheme.dp(ctx, 44));
        cb.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPageBg),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1f, 10f));
        return cb;
    }

    private LinearLayout buildToggleRow(Context ctx, CheckBox left, CheckBox right)
    {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = AtlasTheme.dp(ctx, 8);
        row.setLayoutParams(rlp);

        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        right.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(left);
        View sp = new View(ctx);
        sp.setLayoutParams(new LinearLayout.LayoutParams(AtlasTheme.dp(ctx, 8), 1));
        row.addView(sp);
        row.addView(right);
        return row;
    }

    private void refreshPresetHighlight(Context ctx, int progress)
    {
        int plateBg = AtlasTheme.color(ctx, R.attr.atlasPlateHeroBg);
        int heroText = AtlasTheme.color(ctx, R.attr.atlasPlateHeroText);
        int cardBg = AtlasTheme.color(ctx, R.attr.atlasSurfaceCard);
        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);
        int inkPrimary = AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        int gold = AtlasTheme.color(ctx, R.attr.atlasGold);

        for (int i = 0; i < mPresetValues.length; ++i)
        {
            TextView btn = mPresetCards[i];
            if (btn == null) continue;
            boolean active = (progress == mPresetValues[i]);
            if (active)
            {
                btn.setBackground(AtlasTheme.roundedRect(ctx, plateBg, gold, 1f, 10f));
                btn.setTextColor(heroText);
                btn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            }
            else
            {
                btn.setBackground(AtlasTheme.roundedRect(ctx, cardBg, hairline, 1f, 10f));
                btn.setTextColor(inkPrimary);
                btn.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
            }
        }
    }

    private void refreshThemeSegments(Context ctx)
    {
        int accent = AtlasTheme.color(ctx, R.attr.atlasAccent);
        int accentSoft = AtlasTheme.color(ctx, R.attr.atlasAccentSoft);
        int inkPrimary = AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        for (int i = 0; i < mThemeSegments.length; ++i)
        {
            TextView seg = mThemeSegments[i];
            if (seg == null) continue;
            if (i == mSelectedThemeIdx)
            {
                seg.setBackground(AtlasTheme.roundedRect(ctx, accentSoft, accent, 1.2f, 8f));
                seg.setTextColor(accent);
                seg.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            }
            else
            {
                seg.setBackgroundColor(Color.TRANSPARENT);
                seg.setTextColor(inkPrimary);
                seg.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
            }
        }
    }

    private void updateValueLabel(TextView tv, int progress)
    {
        tv.setText(String.format(Locale.getDefault(), "%.1f mag", progress / 10.0f));
    }
}
