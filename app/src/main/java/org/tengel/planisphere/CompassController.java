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

package org.tengel.planisphere;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Surface;
import android.view.WindowManager;

/**
 * Offline device compass controller using standard Android orientation sensors
 * (no extra permissions required) with circular low-pass smoothing.
 */
public class CompassController implements SensorEventListener
{
    public interface Listener
    {
        void onViewDirectionChanged(int viewDirectionDeg);
    }

    private final Context mContext;
    private final SensorManager mSensorManager;
    private final Sensor mRotationSensor;
    private final Sensor mAccelSensor;
    private final Sensor mMagSensor;
    private final Listener mListener;

    private final float[] mRotationMatrix = new float[9];
    private final float[] mRemappedMatrix = new float[9];
    private final float[] mOrientation = new float[3];
    private final float[] mGravity = new float[3];
    private final float[] mGeomagnetic = new float[3];
    private boolean mHasGravity = false;
    private boolean mHasGeomagnetic = false;
    private boolean mRunning = false;

    private double mSmoothSin = 0.0;
    private double mSmoothCos = 0.0;
    private boolean mSmoothInitialized = false;
    private int mLastReportedDir = -1;
    private long mLastReportMs = 0L;

    public CompassController(Context context, Listener listener)
    {
        mContext = context.getApplicationContext();
        mListener = listener;
        mSensorManager = (SensorManager) mContext.getSystemService(Context.SENSOR_SERVICE);
        if (mSensorManager != null)
        {
            mRotationSensor = mSensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            mAccelSensor = mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            mMagSensor = mSensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }
        else
        {
            mRotationSensor = null;
            mAccelSensor = null;
            mMagSensor = null;
        }
    }

    public boolean isAvailable()
    {
        return mSensorManager != null
                && (mRotationSensor != null || (mAccelSensor != null && mMagSensor != null));
    }

    public boolean start()
    {
        if (!isAvailable())
        {
            return false;
        }
        if (mRunning)
        {
            return true;
        }
        mSmoothInitialized = false;
        mLastReportedDir = -1;
        mHasGravity = false;
        mHasGeomagnetic = false;
        if (mRotationSensor != null)
        {
            mSensorManager.registerListener(this, mRotationSensor, SensorManager.SENSOR_DELAY_UI);
        }
        else
        {
            mSensorManager.registerListener(this, mAccelSensor, SensorManager.SENSOR_DELAY_UI);
            mSensorManager.registerListener(this, mMagSensor, SensorManager.SENSOR_DELAY_UI);
        }
        mRunning = true;
        return true;
    }

    public void stop()
    {
        if (mRunning && mSensorManager != null)
        {
            mSensorManager.unregisterListener(this);
        }
        mRunning = false;
    }

    public boolean isRunning()
    {
        return mRunning;
    }

    @Override
    public void onSensorChanged(SensorEvent event)
    {
        if (!mRunning || event == null || event.sensor == null)
        {
            return;
        }
        boolean matrixReady = false;
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR)
        {
            SensorManager.getRotationMatrixFromVector(mRotationMatrix, event.values);
            matrixReady = true;
        }
        else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER)
        {
            System.arraycopy(event.values, 0, mGravity, 0, 3);
            mHasGravity = true;
            if (mHasGeomagnetic)
            {
                matrixReady = SensorManager.getRotationMatrix(mRotationMatrix, null, mGravity, mGeomagnetic);
            }
        }
        else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD)
        {
            System.arraycopy(event.values, 0, mGeomagnetic, 0, 3);
            mHasGeomagnetic = true;
            if (mHasGravity)
            {
                matrixReady = SensorManager.getRotationMatrix(mRotationMatrix, null, mGravity, mGeomagnetic);
            }
        }

        if (!matrixReady)
        {
            return;
        }

        int screenRotation = getScreenRotation();
        int axisX = SensorManager.AXIS_X;
        int axisY = SensorManager.AXIS_Y;
        if (screenRotation == Surface.ROTATION_90)
        {
            axisX = SensorManager.AXIS_Y;
            axisY = SensorManager.AXIS_MINUS_X;
        }
        else if (screenRotation == Surface.ROTATION_180)
        {
            axisX = SensorManager.AXIS_MINUS_X;
            axisY = SensorManager.AXIS_MINUS_Y;
        }
        else if (screenRotation == Surface.ROTATION_270)
        {
            axisX = SensorManager.AXIS_MINUS_Y;
            axisY = SensorManager.AXIS_X;
        }

        SensorManager.remapCoordinateSystem(mRotationMatrix, axisX, axisY, mRemappedMatrix);
        SensorManager.getOrientation(mRemappedMatrix, mOrientation);

        // mOrientation[0] is azimuth clockwise from magnetic North in radians (-pi..pi).
        // Planisphere viewing direction: 0=South, 90=East, 180=North, 270=West.
        double compassDeg = (Math.toDegrees(mOrientation[0]) + 360.0) % 360.0;
        double viewDirRad = Math.toRadians(compassToViewDirection(compassDeg));
        double alpha = 0.18;
        if (!mSmoothInitialized)
        {
            mSmoothSin = Math.sin(viewDirRad);
            mSmoothCos = Math.cos(viewDirRad);
            mSmoothInitialized = true;
        }
        else
        {
            mSmoothSin = mSmoothSin + alpha * (Math.sin(viewDirRad) - mSmoothSin);
            mSmoothCos = mSmoothCos + alpha * (Math.cos(viewDirRad) - mSmoothCos);
        }
        int smoothedDeg = Settings.normalizeViewDirection(
                (int) Math.round(Math.toDegrees(Math.atan2(mSmoothSin, mSmoothCos))));

        long now = System.currentTimeMillis();
        if (mLastReportedDir < 0 || (angularDiff(smoothedDeg, mLastReportedDir) >= 1 && now - mLastReportMs >= 50))
        {
            mLastReportedDir = smoothedDeg;
            mLastReportMs = now;
            if (mListener != null)
            {
                mListener.onViewDirectionChanged(smoothedDeg);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy)
    {
    }

    public static double compassToViewDirection(double compassClockwiseFromNorthDeg)
    {
        return ((180.0 - compassClockwiseFromNorthDeg) % 360.0 + 360.0) % 360.0;
    }

    private static int angularDiff(int a, int b)
    {
        int diff = Math.abs(a - b) % 360;
        return diff > 180 ? 360 - diff : diff;
    }

    @SuppressWarnings("deprecation")
    private int getScreenRotation()
    {
        WindowManager wm = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null && wm.getDefaultDisplay() != null)
        {
            return wm.getDefaultDisplay().getRotation();
        }
        return Surface.ROTATION_0;
    }
}
