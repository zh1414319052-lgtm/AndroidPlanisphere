/*
 * Copyright (C) 2026 Haoke Community Optimization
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

package org.tengel.planisphere.updates;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.tengel.planisphere.AppLocaleHelper;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import org.tengel.planisphere.updates.HaokeUpdateModels.Release;

/**
 * Style D Archival update notification dialog displaying plain-text release notes only
 * (never rendered as HTML) with Download, Version Page, Later (24h), and Ignore actions.
 */
public final class UpdateAvailableDialog
{
    private UpdateAvailableDialog()
    {
    }

    public static AlertDialog show(Context context, Release release, HaokeUpdateRuntime runtime)
    {
        boolean zh = "zh".equals(AppLocaleHelper.getTargetLanguageCode());
        String notes = zh
                ? (release.notesZh != null && !release.notesZh.trim().isEmpty() ? release.notesZh : release.notesEn)
                : (release.notesEn != null && !release.notesEn.trim().isEmpty() ? release.notesEn : release.notesZh);
        if (notes == null || notes.trim().isEmpty())
        {
            notes = context.getString(R.string.update_notes_empty);
        }

        int padH = AtlasTheme.dp(context, 20);
        int padV = AtlasTheme.dp(context, 14);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padH, padV, padH, AtlasTheme.dp(context, 8));

        TextView versionView = new TextView(context);
        versionView.setText(context.getString(R.string.update_dialog_version, release.versionName));
        versionView.setTextColor(AtlasTheme.color(context, R.attr.atlasInkPrimary));
        versionView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        versionView.setTypeface(Typeface.SERIF, Typeface.BOLD);
        container.addView(versionView);

        TextView notesView = new TextView(context);
        // Strictly plain text; never parse remote release notes as HTML.
        notesView.setText(notes);
        notesView.setTextColor(AtlasTheme.color(context, R.attr.atlasInkSecondary));
        notesView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        notesView.setLineSpacing(0f, 1.3f);
        notesView.setTextIsSelectable(true);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = AtlasTheme.dp(context, 10);
        notesView.setLayoutParams(nlp);
        container.addView(notesView);

        TextView pageLink = new TextView(context);
        pageLink.setText(R.string.update_action_version_page);
        pageLink.setTextColor(AtlasTheme.color(context, R.attr.atlasAccent));
        pageLink.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        pageLink.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        pageLink.setPadding(0, AtlasTheme.dp(context, 14), 0, AtlasTheme.dp(context, 4));
        pageLink.setClickable(true);
        pageLink.setFocusable(true);
        pageLink.setOnClickListener(v -> runtime.onUserOpenVersionPage());
        container.addView(pageLink);

        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(container);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.update_dialog_title)
                .setView(scrollView)
                .setPositiveButton(R.string.update_action_download, (d, which) -> runtime.onUserOpenDownload())
                .setNeutralButton(R.string.update_action_later, (d, which) -> runtime.onUserLater())
                .setNegativeButton(R.string.update_action_ignore, (d, which) -> runtime.onUserIgnore())
                .create();

        dialog.setOnDismissListener(d -> runtime.onOfferDismissed());
        dialog.setOnShowListener(d -> AtlasTheme.styleAlertDialog(context, dialog));
        dialog.show();
        return dialog;
    }
}
