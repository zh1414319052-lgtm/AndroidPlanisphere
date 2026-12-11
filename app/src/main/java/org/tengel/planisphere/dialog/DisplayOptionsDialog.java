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
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

public class DisplayOptionsDialog extends DialogFragment
{
    private boolean[] mSelection;
    private UpdateListener mListener;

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
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle(R.string.display_options);
        Settings s = Settings.instance();
        mSelection = new boolean[] {
                s.isHorizonEnabled(), s.isEquatorEnabled(),
                s.isEclipticEnabled(), s.isAzGridEnabled(),
                s.isEqGridEnabled(), s.isConstLinesEnabled(),
                s.isConstBoundEnabled(), s.isConstNamesEnabled(),
                s.isSolarSystemEnabled(), s.isSolarNamesEnabled(),
                s.isStarsEnabled(), s.isStarNamesEnabled(),
                s.isStarColorsEnabled(), s.isDsoEnabled(),
                s.isDsoNamesEnabled()
        };

        builder.setMultiChoiceItems(R.array.display_options, mSelection,
                (dialog, which, isChecked) -> mSelection[which] = isChecked);

        builder.setPositiveButton(R.string.ok, (dialog, id) -> {
            Settings settings = Settings.instance();
            settings.setHorizonEnabled(mSelection[0]);
            settings.setEquatorEnabled(mSelection[1]);
            settings.setEclipticEnabled(mSelection[2]);
            settings.setAzGridEnabled(mSelection[3]);
            settings.setEqGridEnabled(mSelection[4]);
            settings.setConstLinesEnabled(mSelection[5]);
            settings.setConstBoundEnabled(mSelection[6]);
            settings.setConstNamesEnabled(mSelection[7]);
            settings.setSolarSystemEnabled(mSelection[8]);
            settings.setSolarNamesEnabled(mSelection[9]);
            settings.setStarsEnabled(mSelection[10]);
            settings.setStarNamesEnabled(mSelection[11]);
            settings.setStarColorsEnabled(mSelection[12]);
            settings.setDsoEnabled(mSelection[13]);
            settings.setDsoNamesEnabled(mSelection[14]);
            mListener.update();
        });

        builder.setNegativeButton(R.string.cancel, null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> AtlasTheme.styleAlertDialog(requireContext(), dialog));
        return dialog;
    }
}
