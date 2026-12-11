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

import android.app.Activity;
import android.graphics.Point;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Vector;

public class Engine {
    private Catalog mCatalog;
    private Vector<ChartObject> mObjects = new Vector<>();
    private Activity mActivity;
    private Settings mSettings;
    private double mLatitude;
    private double mLongitude;
    private boolean mIsGpsPos;
    private GregorianCalendar mTime;
    private double mLocalSiderealTime;
    private ConstellationDb mConstDb;
    private MessierDb mMessierDb;

    public Engine(Activity activity, Settings settings, Catalog catalog,
                  ConstellationDb constDb, MessierDb messierDb)
    {
        mActivity = activity;
        mSettings = settings;
        mCatalog = catalog;
        mConstDb = constDb;
        mMessierDb = messierDb;
    }

    public void setLocation(double lat, double lon, boolean isGpsPos)
    {
        mLatitude = lat;
        mLongitude = lon;
        mIsGpsPos = isGpsPos;
    }

    public double getLatitude()
    {
        return mLatitude;
    }

    public double getLongitude()
    {
        return mLongitude;
    }

    public GregorianCalendar getTime()
    {
        return mTime;
    }

    public Catalog getCatalog()
    {
        return mCatalog;
    }

    public ConstellationDb getConstellationDb()
    {
        return mConstDb;
    }

    public MessierDb getMessierDb()
    {
        return mMessierDb;
    }

    /**
     * Return azimuth, elevation.
     */
    public double[] equatorial2horizontal(double rightAscension, double declination)
    {
        double hourAngle = (mLocalSiderealTime - rightAscension) * 15.0;
        return Astro.geoEqua2geoHori(hourAngle, mLatitude, declination);
    }

    public void update()
    {
        mTime = mSettings.getCurrentTime();
        double utcHour = mTime.get(Calendar.HOUR_OF_DAY) +
                         (mTime.get(Calendar.MINUTE) / 60.0) +
                         (mTime.get(Calendar.SECOND) / 60.0 / 60.0) -
                         (mTime.get(Calendar.DST_OFFSET) / 1000.0 / 60.0 / 60.0) -
                         (mTime.get(Calendar.ZONE_OFFSET) / 1000.0 / 60.0 / 60.0);
        double siderealTime = Astro.sidereal_time(mTime.get(Calendar.YEAR), mTime.get(Calendar.MONTH) + 1,
                                                  mTime.get(Calendar.DAY_OF_MONTH), utcHour);
        mLocalSiderealTime = siderealTime + (mLongitude / 15.0); // in h
        mObjects.clear();
        float maxMagnitude = mSettings.getMaxMagnitudeFloat();
        ConstBoundaries boundaries = null;
        Planet.sEarth.calcHeliocentric(mTime);

        if (mSettings.isConstLinesEnabled() || mSettings.isConstNamesEnabled() ||
            mSettings.isConstBoundEnabled())
        {
            boundaries = new ConstBoundaries(this, mConstDb, mSettings.isConstBoundEnabled());
            mObjects.add(boundaries);
        }
        if (mSettings.isConstLinesEnabled() || mSettings.isConstNamesEnabled())
        {
            mObjects.add(new ConstLines(this, mConstDb, boundaries, mSettings.isConstLinesEnabled(),
                                        mSettings.isConstNamesEnabled()));
        }
        if (mSettings.isStarsEnabled())
        {
            for (Catalog.Entry e : mCatalog.get())
            {
                if (e.apparentMagnitude > maxMagnitude)
                {
                    continue;
                }
                mObjects.add(new Star(this, e, mSettings.isStarNamesEnabled()));
            }
        }
        if (mSettings.isDsoEnabled() && mMessierDb != null)
        {
            for (MessierDb.Entry entry : mMessierDb.get())
            {
                if (entry.apparentMagnitude > maxMagnitude)
                {
                    continue;
                }
                mObjects.add(new ChartMessier(this, entry, mSettings.isDsoNamesEnabled()));
            }
        }
        if (mSettings.isSolarSystemEnabled())
        {
            for (Planet p : Planet.sPlanets)
            {
                p.calcHeliocentric(mTime);
                p.calcGeocentric(Planet.sEarth);
                ChartPlanet cp = new ChartPlanet(this, p, mSettings.isSolarNamesEnabled());
                if (!mSettings.getOnlyVisiblePlanets() ||
                    (p.mApparentMagnitude <= maxMagnitude && cp.mAzEle[1] >= 0))
                {
                    mObjects.add(cp);
                }
            }
            mObjects.add(new Sun(this, mSettings.isSolarNamesEnabled()));
            mObjects.add(new Moon(this, mSettings.isSolarNamesEnabled()));
        }
        else
        {
            // Keep planet positions up to date for Search and Tonight's Sky even if layer is toggled off
            for (Planet p : Planet.sPlanets)
            {
                p.calcHeliocentric(mTime);
                p.calcGeocentric(Planet.sEarth);
            }
        }
        if (mSettings.isAzGridEnabled())
        {
            mObjects.add(new AzGrid(this));
        }
        if (mSettings.isEqGridEnabled())
        {
            mObjects.add(new EqGrid(this));
        }
        if (mSettings.isHorizonEnabled())
        {
            mObjects.add(new Horizon(this));
        }
        if (mSettings.isEquatorEnabled())
        {
            mObjects.add(new Equator(this));
        }
        if (mSettings.isEclipticEnabled())
        {
            mObjects.add(new Ecliptic(this));
        }

        Calendar utcTime = (Calendar) mTime.clone();
        utcTime.add(Calendar.MILLISECOND,
                    -(mTime.get(Calendar.DST_OFFSET) + mTime.get(Calendar.ZONE_OFFSET)));
        String timePart = String.format(Locale.ROOT,
                "%04d-%02d-%02d  %02d:%02d %s  %02d:%02d UTC",
                mTime.get(Calendar.YEAR), (mTime.get(Calendar.MONTH) + 1),
                mTime.get(Calendar.DAY_OF_MONTH), mTime.get(Calendar.HOUR_OF_DAY),
                mTime.get(Calendar.MINUTE), mTime.getTimeZone().getID(),
                utcTime.get(Calendar.HOUR_OF_DAY), utcTime.get(Calendar.MINUTE));
        String locPart = String.format(Locale.ROOT,
                "%.2f; %.2f  GPS: %d  Mag: %.1f",
                mLatitude, mLongitude, mIsGpsPos ? 1 : 0, maxMagnitude);
        mObjects.add(new InfoText(this, timePart, locPart));
    }

    public Vector<ChartObject> getObjects()
    {
        return mObjects;
    }

    public Activity getActivity()
    {
        return mActivity;
    }

    public Sun createSunSnapshot()
    {
        return new Sun(this, true);
    }

    public Moon createMoonSnapshot()
    {
        return new Moon(this, true);
    }

    public ChartPlanet createPlanetSnapshot(Planet p)
    {
        return new ChartPlanet(this, p, true);
    }

    public Star createStarSnapshot(Catalog.Entry ce)
    {
        return new Star(this, ce, true);
    }

    public ChartMessier createMessierSnapshot(MessierDb.Entry entry)
    {
        return new ChartMessier(this, entry, true);
    }

    public ChartObject[] findObjectsNear(float chartX, float chartY)
    {
        Point displaySize = new Point();
        mActivity.getWindowManager().getDefaultDisplay().getSize(displaySize);
        int distanceMax = Math.max(100, Math.max(displaySize.x, displaySize.y) / 2);
        int distanceInc = Math.max(1, distanceMax / 200);
        LinkedHashSet<ChartObject> objects = new LinkedHashSet<>();
        double distance = distanceInc;
        while (objects.size() < 10 && distance < distanceMax)
        {
            for (ChartObject co : mObjects)
            {
                if (co.getType() != ObjectType.OTHER &&
                    co.getChartX() >= chartX - distance &&
                    co.getChartX() <= chartX + distance &&
                    co.getChartY() >= chartY - distance &&
                    co.getChartY() <= chartY + distance)
                {
                    objects.add(co);
                }
            }
            distance += distanceInc;
        }
        return objects.toArray(new ChartObject[0]);
    }

    public String calcRise(Catalog.Entry ce, boolean localTime)
    {
        return calcRiseByRaDec(ce.rightAscension, ce.declination, localTime);
    }

    public String calcSet(Catalog.Entry ce, boolean localTime)
    {
        return calcSetByRaDec(ce.rightAscension, ce.declination, localTime);
    }

    public String calcRise(MessierDb.Entry me, boolean localTime)
    {
        return calcRiseByRaDec(me.rightAscension, me.declination, localTime);
    }

    public String calcSet(MessierDb.Entry me, boolean localTime)
    {
        return calcSetByRaDec(me.rightAscension, me.declination, localTime);
    }

    private String calcRiseByRaDec(double raHours, double decDeg, boolean localTime)
    {
        Calendar c = Astro.calcRiseSet_star(mLongitude, mLatitude, mTime,
                                            raHours, decDeg, true);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    private String calcSetByRaDec(double raHours, double decDeg, boolean localTime)
    {
        Calendar c = Astro.calcRiseSet_star(mLongitude, mLatitude, mTime,
                                            raHours, decDeg, false);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    public String calcRise(Planet p, boolean localTime)
    {
        Calendar c = Kepler.calcRiseSet_planet(mLongitude, mLatitude, mTime,
                                               p, true);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    public String calcSet(Planet p, boolean localTime)
    {
        Calendar c = Kepler.calcRiseSet_planet(mLongitude, mLatitude, mTime,
                                               p, false);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    public String calcRiseSetSun(boolean localTime, RiseSetType type)
    {
        Calendar c = Astro.calcRiseSet_sun(mLongitude, mLatitude, mTime, type);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    public String calcRiseMoon(boolean localTime)
    {
        Calendar c = Astro.calcRiseSet_moon(mLongitude, mLatitude, mTime, true);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    public String calcSetMoon(boolean localTime)
    {
        Calendar c = Astro.calcRiseSet_moon(mLongitude, mLatitude, mTime, false);
        if (localTime && c != null)
        {
            c.setTimeZone(TimeZone.getDefault());
        }
        return Astro.formatCal(c);
    }

    public String nextFullMoon()
    {
        double jd = Astro.nextFullMoon(Astro.julian_date(mTime));
        return Astro.jd2str(jd, true);
    }

    public String nextNewMoon()
    {
        double jd = Astro.nextNewMoon(Astro.julian_date(mTime));
        return Astro.jd2str(jd, true);
    }

    public String prevFullMoon()
    {
        double jd = Astro.prevFullMoon(Astro.julian_date(mTime));
        return Astro.jd2str(jd, true);
    }

    public String prevNewMoon()
    {
        double jd = Astro.prevNewMoon(Astro.julian_date(mTime));
        return Astro.jd2str(jd, true);
    }
}
