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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class ConstellationDb
{
    class Constellation
    {
        String mName = new String();
        ArrayList<Catalog.Entry> mLine = new ArrayList<Catalog.Entry>();
    }

    private ArrayList<Constellation> mEntries = new ArrayList<Constellation>();
    private HashMap<String, String[]> mNames = new HashMap<String, String[]>();
    private HashMap<String, ArrayList<Double[]>> mBoundaries = new HashMap<>();
    private static ConstellationDb sInstance = null;

    public static ConstellationDb instance() throws NullPointerException
    {
        if (sInstance == null)
        {
            throw new NullPointerException("run init() before instance()");
        }
        return sInstance;
    }

    public synchronized static void init(InputStream lineStream, InputStream nameStream,
                                         InputStream boundStream,
                                         Catalog catalog) throws IOException
    {
        if (lineStream == null || nameStream == null || boundStream == null || catalog == null)
        {
            throw new NullPointerException("parameter must not be null");
        }
        else if(sInstance == null)
        {
            sInstance = new ConstellationDb(lineStream, nameStream, boundStream, catalog);
        }
    }


    private ConstellationDb(InputStream lineStream, InputStream nameStream,
                            InputStream boundStream,
                            Catalog catalog) throws IOException
    {
        BufferedReader fileReader = new BufferedReader(new InputStreamReader(lineStream));
        while (true)
        {
            String line = fileReader.readLine();
            if (line == null)
            {
                break;
            }
            if (line.startsWith("#") || line.length() == 0)
            {
                continue;
            }
            String[] lItems = line.split(" +");
            Constellation con = new Constellation();
            con.mName = lItems[0].trim().toLowerCase(Locale.ROOT);
            int pointId;
            for (int i = 2; i < lItems.length; ++i)
            {
                pointId = Integer.valueOf(lItems[i].trim());
                con.mLine.add(catalog.get(pointId));
            }
            mEntries.add(con);
        }

        fileReader = new BufferedReader(new InputStreamReader(nameStream));
        while (true)
        {
            String line = fileReader.readLine();
            if (line == null)
            {
                break;
            }
            String[] lItems = line.split("\t");
            mNames.put(lItems[0].trim().toLowerCase(Locale.ROOT),
                       new String[] {lItems[0].trim(), lItems[1].trim(), lItems[2].trim(),
                                     lItems[3].trim(), lItems[4].trim(), lItems[5].trim(),
                                     lItems[6].trim(), lItems[7].trim(), lItems[8].trim(),
                                     lItems[9].trim()});
        }

        fileReader = new BufferedReader(new InputStreamReader(boundStream));
        while(true)
        {
            String line = fileReader.readLine();
            if (line == null)
            {
                break;
            }
            String[] lItems = line.split("\\|");
            String rightAscension = lItems[0].trim();
            String[] raItems = rightAscension.split(" ");
            Integer raH = Integer.valueOf(raItems[0].trim());
            Integer raM = Integer.valueOf(raItems[1].trim());
            Double raS = Double.valueOf(raItems[2].trim());
            Double declination = Double.valueOf(lItems[1].trim());
            String name = lItems[2].trim().toLowerCase(Locale.ROOT);
            if (mBoundaries.get(name) == null)
            {
                mBoundaries.put(name, new ArrayList<Double[]>());
            }
            mBoundaries.get(name).add(new Double[] {raH + (raM / 60.0) + (raS / 60.0 / 60.0),
                                                    declination});
        }
    }

    public ArrayList<Constellation> get()
    {
        return mEntries;
    }

    public String getName(String abbr)
    {
        // 0=Abbrv; 1=Latin; 2=English; 3=German; 4=Chinese (Simplified); 5=Spanish;
        // 6=Norwegian 7=French 8=Italian 9=Russian 10=system default
        int langIdx = Settings.instance().getConstLanguage();
        if (langIdx == 10)
        {
            String lang = Settings.instance().getLanguage();
            if ("zh".equals(lang))
            {
                langIdx = 4;
            }
            else
            {
                langIdx = 1;
            }
        }
        String[] entry = mNames.get(abbr);
        if (entry == null || langIdx < 0 || langIdx >= entry.length)
        {
            return abbr != null ? abbr : "";
        }
        return entry[langIdx];
    }

    public ArrayList<Double[]> getBoundary(String name)
    {
        return mBoundaries.get(name);
    }

    public String[] getNameRow(String abbr)
    {
        return abbr != null ? mNames.get(abbr.toLowerCase(Locale.ROOT)) : null;
    }

    /**
     * Computes a spherical unit-vector centroid (RA in hours, Dec in degrees)
     * for the constellation's stars so Search can center directly on it.
     */
    public double[] getConstellationCenterRaDec(String abbr)
    {
        if (abbr == null)
        {
            return null;
        }
        String key = abbr.toLowerCase(Locale.ROOT);
        double sx = 0.0, sy = 0.0, sz = 0.0;
        int count = 0;
        for (Constellation c : mEntries)
        {
            if (key.equals(c.mName))
            {
                for (Catalog.Entry ce : c.mLine)
                {
                    if (ce == null)
                    {
                        continue;
                    }
                    double raRad = Math.toRadians(ce.rightAscension * 15.0);
                    double decRad = Math.toRadians(ce.declination);
                    sx += Math.cos(decRad) * Math.cos(raRad);
                    sy += Math.cos(decRad) * Math.sin(raRad);
                    sz += Math.sin(decRad);
                    count++;
                }
            }
        }
        if (count == 0)
        {
            return null;
        }
        double r = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (r == 0.0)
        {
            return null;
        }
        double decDeg = Math.toDegrees(Math.asin(sz / r));
        double raDeg = (Math.toDegrees(Math.atan2(sy, sx)) + 360.0) % 360.0;
        return new double[]{raDeg / 15.0, decDeg};
    }
}
