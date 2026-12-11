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

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.BuildConfig;
import org.tengel.planisphere.MainActivity;
import org.tengel.planisphere.R;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.DialogFragment;

public class InfoDialog extends DialogFragment
{
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        Context context = requireContext();
        String html = getString(R.string.about_text)
                .replace("{VERSION}", String.valueOf(BuildConfig.VERSION_NAME));

        int padH = dpToPx(context, 20);
        int padV = dpToPx(context, 16);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padH, padV, padH, padV);

        TextView updateBtn = new TextView(context);
        updateBtn.setText(R.string.action_check_updates);
        updateBtn.setGravity(Gravity.CENTER);
        updateBtn.setTextColor(AtlasTheme.color(context, R.attr.atlasPlateHeroText));
        updateBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        updateBtn.setTypeface(Typeface.SERIF, Typeface.BOLD);
        updateBtn.setPadding(dpToPx(context, 14), dpToPx(context, 11),
                dpToPx(context, 14), dpToPx(context, 11));
        updateBtn.setBackground(AtlasTheme.rippleSurface(context,
                AtlasTheme.roundedRect(context,
                        AtlasTheme.color(context, R.attr.atlasPlateHeroBg),
                        AtlasTheme.color(context, R.attr.atlasGold), 1f, 12f),
                AtlasTheme.color(context, R.attr.atlasAccent)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = dpToPx(context, 14);
        updateBtn.setLayoutParams(blp);
        updateBtn.setClickable(true);
        updateBtn.setFocusable(true);
        updateBtn.setOnClickListener(v -> {
            dismiss();
            if (getActivity() instanceof MainActivity)
            {
                ((MainActivity) getActivity()).triggerManualUpdateCheck();
            }
        });
        container.addView(updateBtn);

        TextView textView = new TextView(context);
        textView.setText(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY));
        textView.setMovementMethod(LinkUtils.SafeLinkMovementMethod.getInstance());
        textView.setTextIsSelectable(true);
        textView.setLinksClickable(true);
        textView.setLineSpacing(0f, 1.25f);
        container.addView(textView);

        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(container);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle(R.string.action_about);
        builder.setView(scrollView);
        builder.setNeutralButton(R.string.haoke_tools_link_label, (dialog, which) ->
                LinkUtils.openExternalUri(context, getString(R.string.haoke_tools_url)));
        builder.setPositiveButton(R.string.ok, null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> AtlasTheme.styleAlertDialog(requireContext(), dialog));
        return dialog;
    }

    private static int dpToPx(Context context, int dp)
    {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics()));
    }
}
