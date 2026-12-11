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
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import androidx.fragment.app.DialogFragment;

public class SettingsDialog extends DialogFragment
{
    private UpdateListener mListener;
    private Spinner mLangSpinner;
    private CheckBox mKeepScreen;
    private CheckBox mVisiblePlanets;
    private CheckBox mAdjustTime;
    private EditText mFontScale;
    private EditText mViewDir;

    @Override
    public void onAttach(Context context)
    {
        super.onAttach(context);
        try
        {
            mListener = (UpdateListener) context;
        }
        catch (ClassCastException e)
        {
            throw new ClassCastException(context.toString()
                    + " must implement UpdateListener");
        }
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle(R.string.action_settings);
        View view = View.inflate(requireContext(), R.layout.settings_dialog, null);
        builder.setView(view);

        mLangSpinner = view.findViewById(R.id.const_langauge);
        ArrayAdapter<CharSequence> langAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.const_language, android.R.layout.simple_spinner_item);
        langAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mLangSpinner.setAdapter(langAdapter);
        mLangSpinner.setSelection(Settings.instance().getConstLanguage());

        mKeepScreen = view.findViewById(R.id.keepScreenOn);
        mKeepScreen.setChecked(Settings.instance().getKeepScreenOn());

        mVisiblePlanets = view.findViewById(R.id.onlyVisiblePlanets);
        mVisiblePlanets.setChecked(Settings.instance().getOnlyVisiblePlanets());

        mAdjustTime = view.findViewById(R.id.adjustTimeVolume);
        mAdjustTime.setChecked(Settings.instance().getAdjustTimeVolume());

        mFontScale = view.findViewById(R.id.fontScale);
        mFontScale.setText(String.valueOf(Settings.instance().getFontScale()));

        mViewDir = view.findViewById(R.id.viewDirection);
        mViewDir.setText(String.valueOf(Settings.instance().getViewDirection()));

        builder.setPositiveButton(R.string.ok, null);
        builder.setNegativeButton(R.string.cancel, null);
        return builder.create();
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
            positive.setOnClickListener(v -> applySettingsAndDismiss(dialog));
        }
    }

    private void applySettingsAndDismiss(AlertDialog dialog)
    {
        Float parsedScale = LocationDialog.parseFiniteFloat(mFontScale.getText().toString());
        if (parsedScale == null
                || parsedScale < Settings.MIN_FONT_SCALE
                || parsedScale > Settings.MAX_FONT_SCALE)
        {
            mFontScale.setError(getString(R.string.error_invalid_font_scale));
            mFontScale.requestFocus();
            return;
        }

        String rawDir = mViewDir.getText().toString().trim();
        int viewDirection = 0;
        if (!rawDir.isEmpty())
        {
            try
            {
                viewDirection = Settings.normalizeViewDirection(Integer.parseInt(rawDir));
            }
            catch (NumberFormatException e)
            {
                mViewDir.setError(getString(R.string.error_invalid_view_direction));
                mViewDir.requestFocus();
                return;
            }
        }

        Settings s = Settings.instance();
        s.setConstLanguage(mLangSpinner.getSelectedItemPosition());
        s.setKeepScreenOn(mKeepScreen.isChecked());
        s.setOnlyVisiblePlanets(mVisiblePlanets.isChecked());
        s.setFontScale(parsedScale);
        s.setAdjustTimeVolume(mAdjustTime.isChecked());
        s.setViewDirection(viewDirection);
        mListener.update();
        dialog.dismiss();
    }
}
