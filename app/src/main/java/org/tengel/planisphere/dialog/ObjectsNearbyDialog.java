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
import android.util.TypedValue;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import java.util.ArrayList;
import java.util.Locale;
import androidx.fragment.app.DialogFragment;

public class ObjectsNearbyDialog extends DialogFragment
{
    private ObjectDetailsListener mListener;

    @Override
    public void onAttach(Context context)
    {
        super.onAttach(context);
        try
        {
            mListener = (ObjectDetailsListener) context;
        }
        catch (ClassCastException e)
        {
            throw new ClassCastException(context.toString()
                    + " must implement ObjectDetailsListener");
        }
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        Context context = requireContext();
        Bundle args = getArguments();
        double azimuth = args != null ? args.getDouble("azimuth", 0.0) : 0.0;
        double elevation = args != null ? args.getDouble("elevation", 0.0) : 0.0;
        ArrayList<String> nameArray = args != null ? args.getStringArrayList("nameArray") : null;
        if (nameArray == null)
        {
            nameArray = new ArrayList<>();
        }

        int padH = dpToPx(context, 20);
        int padTop = dpToPx(context, 12);
        int padBottom = dpToPx(context, 8);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle(R.string.objects_nearby);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);

        TextView tv = new TextView(context);
        tv.setPadding(padH, padTop, padH, padBottom);
        tv.setText(String.format(Locale.getDefault(), "%s: %.1f°   %s: %.1f°",
                getString(R.string.azimuth), azimuth,
                getString(R.string.elevation), elevation));
        layout.addView(tv);

        if (nameArray.isEmpty())
        {
            TextView emptyTv = new TextView(context);
            emptyTv.setPadding(padH, padBottom, padH, padTop);
            emptyTv.setText(R.string.objects_nearby_empty);
            layout.addView(emptyTv);
        }
        else
        {
            ListView lv = new ListView(context);
            ArrayAdapter<String> lvAdapter = new ArrayAdapter<>(context,
                    android.R.layout.simple_list_item_1, nameArray);
            lv.setAdapter(lvAdapter);
            lv.setOnItemClickListener((parent, view, position, id) -> mListener.showObjectDetails(position));
            layout.addView(lv);
        }

        builder.setView(layout);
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
