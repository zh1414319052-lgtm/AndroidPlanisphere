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
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import org.tengel.planisphere.SpecimenGlyphView;
import java.util.ArrayList;
import java.util.List;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Style D (D01) Offline Search Bottom Sheet with archival paper styling,
 * Prussian-blue specimen badges, and altitude indicator pills.
 */
public class SearchDialog extends BottomSheetDialogFragment
{
    public interface Listener
    {
        List<SearchItem> searchCelestialObjects(String query);
        void onSearchItemSelected(SearchItem item, boolean openDetails);
    }

    private Listener mListener;
    private final ArrayList<SearchItem> mResults = new ArrayList<>();
    private ArrayAdapter<SearchItem> mAdapter;
    private TextView mEmptyView;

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
            throw new ClassCastException(context + " must implement SearchDialog.Listener");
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

        // Editorial header (handle + serif title + close + double-rule)
        sheet.addView(AtlasTheme.buildSheetHeader(ctx,
                getString(R.string.action_search), null, true, v -> dismiss()));

        // Search input box
        LinearLayout searchWrap = new LinearLayout(ctx);
        searchWrap.setOrientation(LinearLayout.HORIZONTAL);
        searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AtlasTheme.dp(ctx, 48));
        swLp.setMargins(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 14),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 4));
        searchWrap.setLayoutParams(swLp);
        searchWrap.setPadding(AtlasTheme.dp(ctx, 12), 0, AtlasTheme.dp(ctx, 6), 0);
        searchWrap.setBackground(AtlasTheme.roundedRect(ctx,
                AtlasTheme.color(ctx, R.attr.atlasSurfaceSubtle),
                AtlasTheme.color(ctx, R.attr.atlasAccent), 1.25f, 12f));

        ImageView searchIcon = new ImageView(ctx);
        LinearLayout.LayoutParams siLp = new LinearLayout.LayoutParams(
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 20));
        siLp.setMarginEnd(AtlasTheme.dp(ctx, 8));
        searchIcon.setLayoutParams(siLp);
        searchIcon.setImageDrawable(AtlasTheme.tintedIcon(ctx, R.drawable.ic_action_search,
                AtlasTheme.color(ctx, R.attr.atlasInkSecondary)));
        searchWrap.addView(searchIcon);

        EditText queryInput = new EditText(ctx);
        queryInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        queryInput.setBackground(null);
        queryInput.setHint(R.string.search_hint);
        queryInput.setHintTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
        queryInput.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkPrimary));
        queryInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        queryInput.setSingleLine(true);
        queryInput.setInputType(InputType.TYPE_CLASS_TEXT);
        queryInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchWrap.addView(queryInput);

        ImageButton clearBtn = new ImageButton(ctx);
        clearBtn.setLayoutParams(new LinearLayout.LayoutParams(AtlasTheme.dp(ctx, 36), AtlasTheme.dp(ctx, 36)));
        clearBtn.setBackground(AtlasTheme.rippleSurface(ctx,
                AtlasTheme.circle(ctx, Color.TRANSPARENT, 0, 0f),
                AtlasTheme.color(ctx, R.attr.atlasInkSecondary)));
        clearBtn.setImageDrawable(AtlasTheme.tintedIcon(ctx, R.drawable.ic_action_close,
                AtlasTheme.color(ctx, R.attr.atlasInkSecondary)));
        clearBtn.setContentDescription(getString(R.string.search_clear));
        clearBtn.setVisibility(View.GONE);
        clearBtn.setOnClickListener(v -> queryInput.setText(""));
        searchWrap.addView(clearBtn);
        sheet.addView(searchWrap);

        // Tip line
        TextView tipTv = new TextView(ctx);
        tipTv.setText(R.string.search_tip);
        tipTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
        tipTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tipTv.setPadding(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 4),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 8));
        sheet.addView(tipTv);

        // Divider above results
        View topDiv = new View(ctx);
        topDiv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, AtlasTheme.dp(ctx, 0.75f))));
        topDiv.setBackgroundColor(AtlasTheme.color(ctx, R.attr.atlasHairline));
        sheet.addView(topDiv);

        // Empty state
        mEmptyView = new TextView(ctx);
        mEmptyView.setText(R.string.search_no_results);
        mEmptyView.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
        mEmptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        mEmptyView.setGravity(Gravity.CENTER);
        mEmptyView.setPadding(AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 28),
                AtlasTheme.dp(ctx, 20), AtlasTheme.dp(ctx, 28));
        mEmptyView.setVisibility(View.GONE);
        sheet.addView(mEmptyView);

        // Results ListView
        ListView listView = new ListView(ctx);
        int listHeight = Math.min(AtlasTheme.dp(ctx, 380),
                Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.48f));
        listView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, listHeight));
        listView.setDivider(new ColorDrawable(AtlasTheme.color(ctx, R.attr.atlasHairline)));
        listView.setDividerHeight(Math.max(1, AtlasTheme.dp(ctx, 0.75f)));
        listView.setPadding(AtlasTheme.dp(ctx, 16), 0, AtlasTheme.dp(ctx, 16), 0);
        listView.setClipToPadding(false);

        final boolean isNightRed = Settings.instance().getStyle() == R.style.AppThemeNight;
        mAdapter = new ArrayAdapter<SearchItem>(ctx, 0, mResults)
        {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent)
            {
                RowHolder holder;
                View row;
                if (convertView == null)
                {
                    LinearLayout r = new LinearLayout(ctx);
                    r.setOrientation(LinearLayout.HORIZONTAL);
                    r.setGravity(Gravity.CENTER_VERTICAL);
                    r.setPadding(AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 10),
                            AtlasTheme.dp(ctx, 4), AtlasTheme.dp(ctx, 10));
                    r.setMinimumHeight(AtlasTheme.dp(ctx, 60));

                    SpecimenGlyphView glyph = new SpecimenGlyphView(ctx);
                    LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                            AtlasTheme.dp(ctx, 36), AtlasTheme.dp(ctx, 36));
                    glp.setMarginEnd(AtlasTheme.dp(ctx, 12));
                    glyph.setLayoutParams(glp);
                    r.addView(glyph);

                    LinearLayout col = new LinearLayout(ctx);
                    col.setOrientation(LinearLayout.VERTICAL);
                    col.setLayoutParams(new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    col.setPadding(0, 0, AtlasTheme.dp(ctx, 8), 0);

                    TextView titleTv = new TextView(ctx);
                    titleTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkPrimary));
                    titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                    titleTv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
                    titleTv.setMaxLines(1);
                    titleTv.setEllipsize(TextUtils.TruncateAt.END);
                    col.addView(titleTv);

                    TextView subTv = new TextView(ctx);
                    subTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
                    subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                    subTv.setMaxLines(1);
                    subTv.setEllipsize(TextUtils.TruncateAt.END);
                    subTv.setPadding(0, AtlasTheme.dp(ctx, 2), 0, 0);
                    col.addView(subTv);
                    r.addView(col);

                    TextView badgeTv = new TextView(ctx);
                    badgeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                    badgeTv.setPadding(AtlasTheme.dp(ctx, 9), AtlasTheme.dp(ctx, 4),
                            AtlasTheme.dp(ctx, 9), AtlasTheme.dp(ctx, 4));
                    r.addView(badgeTv);

                    holder = new RowHolder(glyph, titleTv, subTv, badgeTv);
                    r.setTag(holder);
                    row = r;
                }
                else
                {
                    row = convertView;
                    holder = (RowHolder) row.getTag();
                }

                SearchItem item = getItem(position);
                if (item != null)
                {
                    configureGlyph(holder.glyph, item, isNightRed);
                    holder.titleTv.setText(item.title);
                    holder.subTv.setText(buildCompactMeta(item));
                    if (item.elevation >= 0)
                    {
                        holder.badgeTv.setText(getString(R.string.badge_above_short, item.elevation));
                        boolean featured = item.elevation >= 25.0;
                        int fill = featured ? AtlasTheme.color(ctx, R.attr.atlasAccentSoft)
                                : AtlasTheme.color(ctx, R.attr.atlasSurfaceSubtle);
                        int stroke = featured ? AtlasTheme.color(ctx, R.attr.atlasAccent)
                                : AtlasTheme.color(ctx, R.attr.atlasHairline);
                        int ink = featured ? AtlasTheme.color(ctx, R.attr.atlasAccent)
                                : AtlasTheme.color(ctx, R.attr.atlasInkPrimary);
                        holder.badgeTv.setBackground(AtlasTheme.roundedRect(ctx, fill, stroke, 1f, 99f));
                        holder.badgeTv.setTextColor(ink);
                    }
                    else
                    {
                        holder.badgeTv.setText(getString(R.string.badge_below_short, item.elevation));
                        holder.badgeTv.setBackground(AtlasTheme.roundedRect(ctx,
                                Color.TRANSPARENT, AtlasTheme.color(ctx, R.attr.atlasHairline), 1f, 99f));
                        holder.badgeTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
                    }
                }
                return row;
            }
        };
        listView.setAdapter(mAdapter);
        listView.setOnItemClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < mResults.size())
            {
                mListener.onSearchItemSelected(mResults.get(position), false);
                dismiss();
            }
        });
        listView.setOnItemLongClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < mResults.size())
            {
                mListener.onSearchItemSelected(mResults.get(position), true);
                dismiss();
                return true;
            }
            return false;
        });
        sheet.addView(listView);

        // Archival offline catalog footer
        TextView footerTv = new TextView(ctx);
        footerTv.setText(R.string.search_catalog_footer);
        footerTv.setTextColor(AtlasTheme.color(ctx, R.attr.atlasInkSecondary));
        footerTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        footerTv.setGravity(Gravity.CENTER);
        footerTv.setPadding(AtlasTheme.dp(ctx, 16), AtlasTheme.dp(ctx, 10),
                AtlasTheme.dp(ctx, 16), AtlasTheme.dp(ctx, 14));
        sheet.addView(footerTv);

        queryInput.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after)
            { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count)
            {
                String q = s != null ? s.toString() : "";
                clearBtn.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                refreshResults(q);
            }

            @Override
            public void afterTextChanged(Editable s)
            { }
        });

        refreshResults("");

        dialog.setContentView(sheet);
        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<?> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });
        return dialog;
    }

    private String buildCompactMeta(SearchItem item)
    {
        if (item.subtitle == null)
        {
            return "";
        }
        int lastDot = item.subtitle.lastIndexOf("·");
        if (lastDot > 0)
        {
            return item.subtitle.substring(0, lastDot).trim();
        }
        return item.subtitle;
    }

    private static void configureGlyph(SpecimenGlyphView glyph, SearchItem item, boolean isNightRed)
    {
        int defaultTint = isNightRed ? 0xFFFF5252 : 0xFFF3DFA8;
        switch (item.kind)
        {
            case SUN:
                glyph.configure(SpecimenGlyphView.Kind.SUN, isNightRed ? 0xFFFF5252 : 0xFFFFC95C, true);
                break;
            case MOON:
                glyph.configure(SpecimenGlyphView.Kind.MOON, isNightRed ? 0xFFFF5252 : 0xFFF2E8D2, true);
                break;
            case PLANET:
                boolean saturn = "Saturn".equalsIgnoreCase(item.refKey);
                int pColor = isNightRed ? 0xFFFF5252
                        : ("Mars".equalsIgnoreCase(item.refKey) ? 0xFFD96B4C : 0xFFE3B45A);
                glyph.configure(saturn ? SpecimenGlyphView.Kind.RINGED_PLANET : SpecimenGlyphView.Kind.PLANET,
                        pColor, true);
                break;
            case MESSIER:
                glyph.configure(SpecimenGlyphView.Kind.MESSIER, isNightRed ? 0xFFFF5252 : 0xFF9AC2E6, true);
                break;
            case CONSTELLATION:
                glyph.configure(SpecimenGlyphView.Kind.CONSTELLATION, isNightRed ? 0xFFFF5252 : 0xFFD8E4F2, true);
                break;
            case STAR:
            default:
                int sColor = isNightRed ? 0xFFFF5252
                        : (item.magnitude < 0.5 ? 0xFFFFC875 : defaultTint);
                glyph.configure(SpecimenGlyphView.Kind.STAR, sColor, true);
                break;
        }
    }

    private void refreshResults(String query)
    {
        if (mListener == null)
        {
            return;
        }
        List<SearchItem> found = mListener.searchCelestialObjects(query);
        mResults.clear();
        if (found != null)
        {
            mResults.addAll(found);
        }
        mAdapter.notifyDataSetChanged();
        if (mEmptyView != null)
        {
            mEmptyView.setVisibility(mResults.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private static final class RowHolder
    {
        final SpecimenGlyphView glyph;
        final TextView titleTv;
        final TextView subTv;
        final TextView badgeTv;

        RowHolder(SpecimenGlyphView glyph, TextView titleTv, TextView subTv, TextView badgeTv)
        {
            this.glyph = glyph;
            this.titleTv = titleTv;
            this.subTv = subTv;
            this.badgeTv = badgeTv;
        }
    }
}
