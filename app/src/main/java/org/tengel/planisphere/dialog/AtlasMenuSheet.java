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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Style D Archival Control & Menu Bottom Sheet triggered by the top-right
 * layers button, replacing the legacy stock overflow popup with a cohesive
 * archival sheet covering every application control.
 */
public class AtlasMenuSheet extends BottomSheetDialogFragment
{
    public interface Listener
    {
        void onAtlasMenuSelected(int actionId);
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
            throw new ClassCastException(context + " must implement AtlasMenuSheet.Listener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState)
    {
        Context ctx = requireContext();
        BottomSheetDialog dialog = new BottomSheetDialog(ctx, getTheme());

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(AtlasTheme.topRoundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasSurfaceCard),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1.0f, 24f));

        sheet.addView(AtlasTheme.buildSheetHeader(ctx,
                getString(R.string.menu_sheet_title), null, true, v -> dismiss()));

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 12),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 18));

        // Primary featured row: Magnitude & Display (D04)
        body.addView(buildActionRow(ctx, R.id.action_magnitude,
                getString(R.string.magnitude_sheet_title), true));

        // Grouped archival list card for all remaining controls
        LinearLayout group = new LinearLayout(ctx);
        group.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.topMargin = AtlasTheme.dp(ctx, 10);
        group.setLayoutParams(glp);
        group.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasPageBg),
                AtlasTheme.color(ctx, R.attr.atlasHairline), 1f, 14f));

        int[][] items = {
                {R.id.action_time_bar, R.string.action_time_bar},
                {R.id.action_display_options, R.string.display_options},
                {R.id.action_location, R.string.action_location},
                {R.id.action_time, R.string.action_time},
                {R.id.action_theme, R.string.action_theme},
                {R.id.action_settings, R.string.action_settings},
                {R.id.action_check_updates, R.string.action_check_updates},
                {R.id.action_about, R.string.action_about}
        };

        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);
        for (int i = 0; i < items.length; ++i)
        {
            group.addView(buildActionRow(ctx, items[i][0], getString(items[i][1]), false));
            if (i < items.length - 1)
            {
                View div = new View(ctx);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, AtlasTheme.dp(ctx, 0.75f)));
                dlp.setMargins(AtlasTheme.dp(ctx, 14), 0, AtlasTheme.dp(ctx, 14), 0);
                div.setLayoutParams(dlp);
                div.setBackgroundColor(hairline);
                group.addView(div);
            }
        }
        body.addView(group);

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

    private View buildActionRow(Context ctx, final int actionId, String title, boolean highlighted)
    {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(AtlasTheme.dp(ctx, 50));
        row.setPadding(AtlasTheme.dp(ctx, 16), AtlasTheme.dp(ctx, 12),
                AtlasTheme.dp(ctx, 14), AtlasTheme.dp(ctx, 12));

        int accent = AtlasTheme.color(ctx, R.attr.atlasAccent);
        int ink = highlighted ? AtlasTheme.color(ctx, R.attr.atlasPlateHeroText)
                : AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
        int chevronColor = highlighted ? AtlasTheme.color(ctx, R.attr.atlasPlateHeroSub)
                : AtlasTheme.color(ctx, R.attr.atlasInkSecondary);

        if (highlighted)
        {
            row.setBackground(AtlasTheme.rippleSurface(ctx,
                    AtlasTheme.roundedRect(ctx,
                            AtlasTheme.color(ctx, R.attr.atlasPlateHeroBg),
                            AtlasTheme.color(ctx, R.attr.atlasGold), 1f, 14f),
                    accent));
        }
        else
        {
            row.setBackground(AtlasTheme.rippleSurface(ctx,
                    AtlasTheme.roundedRect(ctx, Color.TRANSPARENT, 0, 0f, 10f), accent));
        }

        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(ink);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setTypeface(highlighted ? Typeface.SERIF : Typeface.SANS_SERIF,
                highlighted ? Typeface.BOLD : Typeface.NORMAL);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        TextView chevron = new TextView(ctx);
        chevron.setText("›");
        chevron.setTextColor(chevronColor);
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        row.addView(chevron);

        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            dismiss();
            if (mListener != null)
            {
                mListener.onAtlasMenuSelected(actionId);
            }
        });
        return row;
    }
}
