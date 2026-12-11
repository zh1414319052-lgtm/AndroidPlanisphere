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
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.TimePicker;
import org.tengel.planisphere.AtlasTheme;
import org.tengel.planisphere.R;
import org.tengel.planisphere.Settings;
import java.util.Calendar;
import java.util.GregorianCalendar;
import androidx.fragment.app.DialogFragment;

public class TimeDialog extends DialogFragment
{
    private SetTimeListener mListener;
    private TimePicker mTp;
    private DatePicker mDp;

    @Override
    public void onAttach(Context context)
    {
        super.onAttach(context);
        try
        {
            mListener = (SetTimeListener) context;
        }
        catch (ClassCastException e)
        {
            throw new ClassCastException(context.toString()
                    + " must implement SetTimeListener");
        }
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState)
    {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setTitle(R.string.action_time);
        View view = View.inflate(requireContext(), R.layout.time_dialog, null);
        builder.setView(view);
        GregorianCalendar currTime = Settings.instance().getCurrentTime();
        mTp = view.findViewById(R.id.timePicker);
        mDp = view.findViewById(R.id.datePicker);
        final CheckBox autoUpdateCb = view.findViewById(R.id.timeAutoUpdate);
        mTp.setIs24HourView(true);
        setPickerHourMinute(currTime.get(Calendar.HOUR_OF_DAY), currTime.get(Calendar.MINUTE));
        mDp.init(currTime.get(Calendar.YEAR), currTime.get(Calendar.MONTH),
                 currTime.get(Calendar.DAY_OF_MONTH), null);
        final Button setNowBtn = view.findViewById(R.id.setToNow);
        setNowBtn.setOnClickListener(v -> setToNow());

        autoUpdateCb.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mTp.setEnabled(!isChecked);
            mDp.setEnabled(!isChecked);
            setNowBtn.setEnabled(!isChecked);
            if (isChecked)
            {
                setToNow();
            }
        });
        boolean autoUpdate = Settings.instance().getAutoUpdate();
        autoUpdateCb.setChecked(autoUpdate);
        mTp.setEnabled(!autoUpdate);
        mDp.setEnabled(!autoUpdate);
        setNowBtn.setEnabled(!autoUpdate);

        builder.setPositiveButton(R.string.ok, (dialog, id) -> {
            if (autoUpdateCb.isChecked())
            {
                Settings.instance().setAutoUpdate(true);
                Settings.instance().setCurrentTime(new GregorianCalendar());
                mListener.changeAutoUpdate(true);
            }
            else
            {
                GregorianCalendar selected = new GregorianCalendar(
                        mDp.getYear(), mDp.getMonth(), mDp.getDayOfMonth(),
                        getPickerHour(), getPickerMinute());
                Settings.instance().setFixedTime(selected);
                mListener.changeAutoUpdate(false);
            }
        });

        builder.setNegativeButton(R.string.cancel, null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> AtlasTheme.styleAlertDialog(requireContext(), dialog));
        return dialog;
    }

    private void setToNow()
    {
        GregorianCalendar now = new GregorianCalendar();
        setPickerHourMinute(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
        mDp.init(now.get(Calendar.YEAR), now.get(Calendar.MONTH),
                 now.get(Calendar.DAY_OF_MONTH), null);
    }

    @SuppressWarnings("deprecation")
    private void setPickerHourMinute(int hour, int minute)
    {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
        {
            mTp.setHour(hour);
            mTp.setMinute(minute);
        }
        else
        {
            mTp.setCurrentHour(hour);
            mTp.setCurrentMinute(minute);
        }
    }

    @SuppressWarnings("deprecation")
    private int getPickerHour()
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? mTp.getHour() : mTp.getCurrentHour();
    }

    @SuppressWarnings("deprecation")
    private int getPickerMinute()
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? mTp.getMinute() : mTp.getCurrentMinute();
    }
}
