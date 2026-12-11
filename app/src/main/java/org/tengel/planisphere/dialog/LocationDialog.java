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
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.CityPresetDb;
import org.tengel.planisphere.LocationHandler;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import androidx.annotation.NonNull;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.DialogFragment;

public class LocationDialog extends DialogFragment
{
    private SetLocationListener mListener;
    private EditText mLatEdit;
    private EditText mLonEdit;
    private TextView mGpsStatus;
    private TextView mGeoUrl;
    private TextView mGpsTimestamp;
    private LinearLayout mFixedLocLayout;
    private LinearLayout mGpsLocLayout;
    private Spinner mSrcSpinner;
    private final TextWatcher mLatLonWatcher = new TextWatcher()
    {
        @Override
        public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2)
        { }

        @Override
        public void onTextChanged(CharSequence charSequence, int i, int i1, int i2)
        {
            if (mLatEdit != null)
            {
                mLatEdit.setError(null);
            }
            if (mLonEdit != null)
            {
                mLonEdit.setError(null);
            }
            setGeoUrl(mLatEdit.getText().toString().trim(), mLonEdit.getText().toString().trim());
        }

        @Override
        public void afterTextChanged(Editable editable)
        { }
    };

    @Override
    public void onAttach(@NonNull Context context)
    {
        super.onAttach(context);
        try
        {
            mListener = (SetLocationListener) context;
        }
        catch (ClassCastException e)
        {
            throw new ClassCastException(context + " must implement SetLocationListener");
        }
    }

    private void setGeoUrl(String lat, String lon)
    {
        mGeoUrl.setMovementMethod(LinkUtils.SafeLinkMovementMethod.getInstance());
        String html = "<a href=\"geo:" + lat + "," + lon + "\">geo:" + lat + "," + lon + "</a>";
        mGeoUrl.setText(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY));
    }

    private void setVisibility(boolean useGps)
    {
        if (useGps)
        {
            mFixedLocLayout.setVisibility(View.GONE);
            mGpsLocLayout.setVisibility(View.VISIBLE);
            setGeoUrl(String.format(Locale.US, "%.4f",
                                    LocationHandler.instance().getLatitude()),
                      String.format(Locale.US, "%.4f",
                                    LocationHandler.instance().getLongitude()));
        }
        else
        {
            mFixedLocLayout.setVisibility(View.VISIBLE);
            mGpsLocLayout.setVisibility(View.GONE);
            mLatLonWatcher.onTextChanged(null, 0, 0, 0);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle(R.string.action_location);
        View view = View.inflate(requireContext(), R.layout.location_dialog, null);
        builder.setView(view);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.location_source, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mSrcSpinner = view.findViewById(R.id.locationSource);
        mSrcSpinner.setAdapter(adapter);
        mSrcSpinner.setSelection(Settings.instance().isGpsEnabled() ? 0 : 1);
        mLatEdit = view.findViewById(R.id.editLatitude);
        mLatEdit.setText(String.valueOf(Settings.instance().getLatitude()));
        mLatEdit.addTextChangedListener(mLatLonWatcher);
        mLonEdit = view.findViewById(R.id.editLongitude);
        mLonEdit.setText(String.valueOf(Settings.instance().getLongitude()));
        mLonEdit.addTextChangedListener(mLatLonWatcher);
        mGpsStatus = view.findViewById(R.id.gpsStatus);
        mGpsStatus.setText(LocationHandler.instance().getStatus());
        mGpsTimestamp = view.findViewById(R.id.gpsTimestamp);
        mGpsTimestamp.setText(LocationHandler.instance().getGpsTimestamp());
        mGeoUrl = view.findViewById(R.id.geoUrl);
        mFixedLocLayout = view.findViewById(R.id.fixedLocationLayout);
        mGpsLocLayout = view.findViewById(R.id.gpsLocationLayout);

        Button pickCityBtn = view.findViewById(R.id.btnPickCity);
        pickCityBtn.setOnClickListener(v -> showCityPickerDialog());

        Button saveFavBtn = view.findViewById(R.id.btnSaveFavorite);
        saveFavBtn.setOnClickListener(v -> showSaveFavoriteDialog());

        setVisibility(Settings.instance().isGpsEnabled());

        mSrcSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener()
        {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l)
            {
                setVisibility(i == 0);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView)
            { }
        });

        builder.setPositiveButton(R.string.ok, null);
        builder.setNegativeButton(R.string.cancel, null);
        return builder.create();
    }

    private void showCityPickerDialog()
    {
        Context context = requireContext();
        boolean isChinese = Settings.instance().isChineseUi();

        int padH = dpToPx(context, 16);
        int padV = dpToPx(context, 10);
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padH, padV, padH, padV);

        EditText filterEdit = new EditText(context);
        filterEdit.setHint(R.string.city_search_hint);
        filterEdit.setSingleLine(true);
        container.addView(filterEdit);

        TextView tipTv = new TextView(context);
        tipTv.setText(R.string.city_favorite_delete_tip);
        tipTv.setTextSize(12f);
        tipTv.setAlpha(0.75f);
        tipTv.setPadding(0, dpToPx(context, 4), 0, dpToPx(context, 6));
        container.addView(tipTv);

        ListView listView = new ListView(context);
        listView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(context, 320)));
        container.addView(listView);

        final ArrayList<CityPresetDb.City> shownCities = new ArrayList<>();
        final ArrayList<String> shownLabels = new ArrayList<>();
        final ArrayAdapter<String> listAdapter = new ArrayAdapter<>(
                context, android.R.layout.simple_list_item_1, shownLabels);
        listView.setAdapter(listAdapter);

        Runnable reload = () -> {
            String q = filterEdit.getText().toString().trim().toLowerCase(Locale.ROOT);
            shownCities.clear();
            shownLabels.clear();
            List<CityPresetDb.City> favs = CityPresetDb.loadFavorites(Settings.instance());
            for (CityPresetDb.City fav : favs)
            {
                if (fav.matches(q))
                {
                    shownCities.add(fav);
                    shownLabels.add("★ " + fav.getDisplayLabel(isChinese));
                }
            }
            for (CityPresetDb.City preset : CityPresetDb.instance().getPresets())
            {
                if (preset.matches(q))
                {
                    shownCities.add(preset);
                    shownLabels.add(preset.getDisplayLabel(isChinese));
                }
            }
            listAdapter.notifyDataSetChanged();
        };

        reload.run();
        filterEdit.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after)
            { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count)
            {
                reload.run();
            }

            @Override
            public void afterTextChanged(Editable s)
            { }
        });

        AlertDialog pickerDialog = new AlertDialog.Builder(requireActivity())
                .setTitle(R.string.location_pick_city)
                .setView(container)
                .setNegativeButton(R.string.cancel, null)
                .create();

        listView.setOnItemClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < shownCities.size())
            {
                CityPresetDb.City chosen = shownCities.get(position);
                mLatEdit.setText(String.format(Locale.US, "%.4f", chosen.latitude));
                mLonEdit.setText(String.format(Locale.US, "%.4f", chosen.longitude));
                pickerDialog.dismiss();
            }
        });

        listView.setOnItemLongClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < shownCities.size())
            {
                CityPresetDb.City chosen = shownCities.get(position);
                if (chosen.isFavorite)
                {
                    CityPresetDb.removeFavorite(Settings.instance(), chosen.nameZh);
                    Toast.makeText(context, getString(R.string.favorite_removed, chosen.nameZh),
                            Toast.LENGTH_SHORT).show();
                    reload.run();
                    return true;
                }
            }
            return false;
        });

        pickerDialog.setOnShowListener(d -> AtlasTheme.styleAlertDialog(requireContext(), pickerDialog));
        pickerDialog.show();
    }

    private void showSaveFavoriteDialog()
    {
        Float lat = parseFiniteFloat(mLatEdit.getText().toString());
        if (lat == null || lat < -90.0f || lat > 90.0f)
        {
            mLatEdit.setError(getString(R.string.error_invalid_latitude));
            mLatEdit.requestFocus();
            return;
        }
        Float lon = parseFiniteFloat(mLonEdit.getText().toString());
        if (lon == null || lon < -180.0f || lon > 180.0f)
        {
            mLonEdit.setError(getString(R.string.error_invalid_longitude));
            mLonEdit.requestFocus();
            return;
        }

        Context context = requireContext();
        int padH = dpToPx(context, 20);
        int padV = dpToPx(context, 12);
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padH, padV, padH, padV);

        EditText nameInput = new EditText(context);
        nameInput.setHint(R.string.favorite_name_hint);
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        nameInput.setSingleLine(true);
        container.addView(nameInput);

        AlertDialog favDialog = new AlertDialog.Builder(requireActivity())
                .setTitle(R.string.location_save_favorite)
                .setView(container)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    String name = nameInput.getText().toString().trim();
                    if (name.isEmpty())
                    {
                        Toast.makeText(context, R.string.error_empty_favorite_name, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    CityPresetDb.addOrUpdateFavorite(Settings.instance(), name, lat, lon);
                    Toast.makeText(context, getString(R.string.favorite_saved, name), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        favDialog.setOnShowListener(d -> AtlasTheme.styleAlertDialog(requireContext(), favDialog));
        favDialog.show();
    }

    @Override
    public void onStart()
    {
        super.onStart();
        AlertDialog dialog = (AlertDialog) getDialog();
        if (dialog == null)
        {
            return;
        }
        AtlasTheme.styleAlertDialog(requireContext(), dialog);
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (positive != null)
        {
            positive.setOnClickListener(v -> applyLocationAndDismiss(dialog));
        }
    }

    private void applyLocationAndDismiss(AlertDialog dialog)
    {
        boolean gpsEnabled = mSrcSpinner.getSelectedItemPosition() == 0;
        if (gpsEnabled)
        {
            Settings s = Settings.instance();
            s.setGpsEnabled(true);
            mListener.changeLocationSettings(true, s.getLatitude(), s.getLongitude());
            dialog.dismiss();
            return;
        }

        Float lat = parseFiniteFloat(mLatEdit.getText().toString());
        if (lat == null || lat < -90.0f || lat > 90.0f)
        {
            mLatEdit.setError(getString(R.string.error_invalid_latitude));
            mLatEdit.requestFocus();
            return;
        }

        Float lon = parseFiniteFloat(mLonEdit.getText().toString());
        if (lon == null || lon < -180.0f || lon > 180.0f)
        {
            mLonEdit.setError(getString(R.string.error_invalid_longitude));
            mLonEdit.requestFocus();
            return;
        }

        Settings s = Settings.instance();
        s.setGpsEnabled(false);
        s.setLatitude(lat);
        s.setLongitude(lon);
        mListener.changeLocationSettings(false, lat, lon);
        dialog.dismiss();
    }

    public static Float parseFiniteFloat(String raw)
    {
        if (raw == null)
        {
            return null;
        }
        String trimmed = raw.trim().replace(',', '.');
        if (trimmed.isEmpty())
        {
            return null;
        }
        try
        {
            float value = Float.parseFloat(trimmed);
            if (Float.isNaN(value) || Float.isInfinite(value))
            {
                return null;
            }
            return value;
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private static int dpToPx(Context context, int dp)
    {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics()));
    }
}
