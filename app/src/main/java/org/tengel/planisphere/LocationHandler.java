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

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import androidx.core.content.ContextCompat;

enum GpsStatus {UNKNOWN, NO_PERMISSION, DISABLED, WAITING, RECEIVED}

public class LocationHandler
{
    private static LocationHandler sInstance = null;
    private LocationListener mLocListener = null;
    private LocationManager mLocManager = null;
    private double mLatitude;
    private double mLongitude;
    private boolean mIsGpsPosition;
    private GpsStatus mStatus;
    private long mGpsRxTime;
    private HashMap<GpsStatus, String> mStatusStrings = new HashMap<>();
    private boolean mStartUp = true;

    public static LocationHandler instance() throws NullPointerException
    {
        if (sInstance == null)
        {
            throw new NullPointerException("run init() before instance()");
        }
        return sInstance;
    }

    public synchronized static void init(MainActivity mainActivity)
    {
        if (mainActivity == null)
        {
            throw new NullPointerException("MainActivity must not be null");
        }
        else if (sInstance == null)
        {
            sInstance = new LocationHandler();
        }
        sInstance.refreshLocalizedStrings(mainActivity);
    }

    public synchronized void refreshLocalizedStrings(Context context)
    {
        if (context == null)
        {
            return;
        }
        mStatusStrings.put(GpsStatus.UNKNOWN, context.getString(R.string.gps_status_unknown));
        mStatusStrings.put(GpsStatus.NO_PERMISSION, context.getString(R.string.gps_status_nopermission));
        mStatusStrings.put(GpsStatus.DISABLED, context.getString(R.string.gps_status_disabled));
        mStatusStrings.put(GpsStatus.WAITING, context.getString(R.string.gps_status_waiting));
        mStatusStrings.put(GpsStatus.RECEIVED, context.getString(R.string.gps_status_received));
    }

    public static boolean hasLocationPermission(Context context)
    {
        if (context == null)
        {
            return false;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private LocationHandler()
    {
        mIsGpsPosition = false;
        mStatus = GpsStatus.UNKNOWN;
        mLatitude = Settings.instance().getLatitude();
        mLongitude = Settings.instance().getLongitude();
    }

    private String selectProvider(LocationManager manager, boolean hasFine)
    {
        if (manager == null)
        {
            return null;
        }
        List<String> providers = manager.getAllProviders();
        if (hasFine && providers.contains(LocationManager.GPS_PROVIDER)
                && manager.isProviderEnabled(LocationManager.GPS_PROVIDER))
        {
            return LocationManager.GPS_PROVIDER;
        }
        if (providers.contains(LocationManager.NETWORK_PROVIDER)
                && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
        {
            return LocationManager.NETWORK_PROVIDER;
        }
        if (hasFine && providers.contains(LocationManager.GPS_PROVIDER))
        {
            return LocationManager.GPS_PROVIDER;
        }
        if (providers.contains(LocationManager.PASSIVE_PROVIDER))
        {
            return LocationManager.PASSIVE_PROVIDER;
        }
        return null;
    }

    public void enableGps(MainActivity context, boolean isRestart)
    {
        mLatitude = Settings.instance().getLastGpsLatitude();
        mLongitude = Settings.instance().getLastGpsLongitude();
        mIsGpsPosition = false;
        boolean showInfo = mStartUp || isRestart;

        boolean hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (!hasFine && !hasCoarse)
        {
            pauseGps();
            mStatus = GpsStatus.NO_PERMISSION;
            if (showInfo)
            {
                Toast.makeText(context, R.string.gps_no_permission, Toast.LENGTH_LONG).show();
            }
            mStartUp = false;
            return;
        }

        mLocManager = (LocationManager) context.getApplicationContext().getSystemService(Context.LOCATION_SERVICE);
        if (mLocManager == null)
        {
            mStatus = GpsStatus.DISABLED;
            if (showInfo)
            {
                Toast.makeText(context, R.string.gps_disabled, Toast.LENGTH_LONG).show();
            }
            mStartUp = false;
            return;
        }

        String provider = selectProvider(mLocManager, hasFine);
        boolean providerEnabled = false;
        try
        {
            providerEnabled = provider != null && mLocManager.isProviderEnabled(provider);
        }
        catch (IllegalArgumentException | SecurityException e)
        {
            Log.w(MainActivity.LOG_TAG, "Unable to query location provider: " + e.getMessage());
        }

        if (!providerEnabled)
        {
            mStatus = GpsStatus.DISABLED;
            if (showInfo)
            {
                Toast.makeText(context, R.string.gps_disabled, Toast.LENGTH_LONG).show();
            }
        }

        pauseGps();
        Location loc = null;
        if (provider != null)
        {
            try
            {
                mLocListener = new LocationListener(context);
                mLocManager.requestLocationUpdates(provider, 1200000, 10000, mLocListener);
                loc = mLocManager.getLastKnownLocation(provider);
            }
            catch (SecurityException | IllegalArgumentException e)
            {
                Log.w(MainActivity.LOG_TAG, "Failed to start location updates: " + e.getMessage());
                mLocListener = null;
            }
        }

        if (loc != null)
        {
            if (showInfo)
            {
                Toast.makeText(context, R.string.gps_received, Toast.LENGTH_LONG).show();
            }
            mLatitude = loc.getLatitude();
            mLongitude = loc.getLongitude();
            mGpsRxTime = loc.getTime();
            mIsGpsPosition = true;
            mStatus = GpsStatus.RECEIVED;
            Settings.instance().setLastGpsLatLon((float) mLatitude, (float) mLongitude);
            context.update();
        }
        else if (providerEnabled)
        {
            mStatus = GpsStatus.WAITING;
            if (showInfo)
            {
                Toast.makeText(context, R.string.gps_waiting, Toast.LENGTH_LONG).show();
            }
        }
        mStartUp = false;
    }

    public void pauseGps()
    {
        if (mLocListener != null && mLocManager != null)
        {
            try
            {
                mLocManager.removeUpdates(mLocListener);
            }
            catch (SecurityException | IllegalArgumentException e)
            {
                Log.w(MainActivity.LOG_TAG, "Failed to remove location updates: " + e.getMessage());
            }
        }
        mLocListener = null;
    }

    public void disableGps(double settingsLatitude, double settingsLongitude)
    {
        pauseGps();
        mLatitude = settingsLatitude;
        mLongitude = settingsLongitude;
        mIsGpsPosition = false;
        mStatus = GpsStatus.UNKNOWN;
        mStartUp = true;
    }

    public double getLatitude()
    {
        return mLatitude;
    }

    public double getLongitude()
    {
        return mLongitude;
    }

    public boolean getIsGpsPosition()
    {
        return mIsGpsPosition;
    }

    public String getStatus()
    {
        String s = mStatusStrings.get(mStatus);
        return s != null ? s : "-";
    }

    public String getGpsTimestamp()
    {
        if (mStatus == GpsStatus.RECEIVED)
        {
            GregorianCalendar gc = new GregorianCalendar();
            gc.setTimeInMillis(mGpsRxTime);
            return Astro.formatCal(gc);
        }
        else
        {
            return "-";
        }
    }

    class LocationListener implements android.location.LocationListener
    {
        private final WeakReference<MainActivity> mMainActivityRef;

        public LocationListener(MainActivity mainActivity)
        {
            mMainActivityRef = new WeakReference<>(mainActivity);
        }

        @Override
        public void onLocationChanged(Location location)
        {
            if (location == null)
            {
                return;
            }
            MainActivity activity = mMainActivityRef.get();
            if (activity != null && activity.isRunning() && mStatus != GpsStatus.RECEIVED)
            {
                Toast.makeText(activity, R.string.gps_received_new, Toast.LENGTH_LONG).show();
            }
            mLatitude = location.getLatitude();
            mLongitude = location.getLongitude();
            mGpsRxTime = location.getTime();
            Settings.instance().setLastGpsLatLon((float) mLatitude, (float) mLongitude);
            mIsGpsPosition = true;
            mStatus = GpsStatus.RECEIVED;
            if (activity != null && !activity.isFinishing() && !activity.isDestroyed())
            {
                activity.update();
            }
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras)
        {
        }

        @Override
        public void onProviderEnabled(String provider)
        {
            if (mStatus == GpsStatus.DISABLED)
            {
                mStatus = GpsStatus.WAITING;
            }
        }

        @Override
        public void onProviderDisabled(String provider)
        {
            if (mStatus != GpsStatus.RECEIVED)
            {
                mStatus = GpsStatus.DISABLED;
            }
        }
    }
}
