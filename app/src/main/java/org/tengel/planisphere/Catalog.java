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
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.regex.Pattern;

public class Catalog
{
    static Pattern sPattern = Pattern.compile(" +");

    public class Entry
    {
        public int hr;
        public String name;
        public String nameZh;
        public String bayerFlamsteed;
        public double rightAscension;
        public double declination;
        public double apparentMagnitude;
        public Double bvColor;
        public String spectralType;
        public Double parallaxArcsec;

        public Entry(String s)
        {
            hr = Integer.parseInt(substr(s, 0, 4).trim());
            name = mNames.get(hr);
            nameZh = mNamesZh.get(hr);
            String bfRaw = substr(s, 5, 14);
            bayerFlamsteed = bfRaw != null ? sPattern.matcher(bfRaw.trim()).replaceAll(" ") : "";
            int RAh = Integer.parseInt(substr(s, 75, 77).trim());
            int RAm = Integer.parseInt(substr(s, 77, 79).trim());
            double RAs = Double.parseDouble(substr(s, 79, 83).trim());
            rightAscension = RAh + (RAm / 60.0) + (RAs / 60.0 / 60.0);
            int DE_ = 1;
            if ("-".equals(substr(s, 83, 84)))
            {
                DE_ = -1;
            }
            int DEd = Integer.parseInt(substr(s, 84, 86).trim());
            int DEm = Integer.parseInt(substr(s, 86, 88).trim());
            int DEs = Integer.parseInt(substr(s, 88, 90).trim());
            declination = (DEd + (DEm / 60.0) + (DEs / 60.0 / 60.0)) * DE_;
            apparentMagnitude = Double.parseDouble(substr(s, 102, 107).trim());

            // Optional Yale BSC V/50 astrophysical fields: B-V (110-114), SpType (128-147), Parallax (162-166)
            bvColor = parseOptionalDouble(substr(s, 109, 114));
            String spRaw = substr(s, 127, 147);
            spectralType = (spRaw != null && !spRaw.trim().isEmpty()) ? spRaw.trim() : null;
            parallaxArcsec = parseOptionalDouble(substr(s, 161, 166));
        }

        public String getDisplayName(boolean isChinese)
        {
            if (isChinese && nameZh != null && !nameZh.isEmpty())
            {
                return nameZh;
            }
            return name;
        }

        public Double getDistanceLightYears()
        {
            if (parallaxArcsec != null && parallaxArcsec > 0.0005)
            {
                return 3.26156 / parallaxArcsec;
            }
            return null;
        }

        private Double parseOptionalDouble(String raw)
        {
            if (raw == null)
            {
                return null;
            }
            String trimmed = raw.trim();
            if (trimmed.isEmpty())
            {
                return null;
            }
            try
            {
                double val = Double.parseDouble(trimmed);
                return (Double.isNaN(val) || Double.isInfinite(val)) ? null : val;
            }
            catch (NumberFormatException e)
            {
                return null;
            }
        }

        private String substr(String s, int beginIndex, int endIndex)
        {
            if (s != null && s.length() > beginIndex && s.length() >= endIndex)
            {
                return s.substring(beginIndex, endIndex);
            }
            else
            {
                return null;
            }
        }
    }

    private HashMap<Integer, Entry> mEntires = new HashMap<>();
    private HashMap<Integer, String> mNames = new HashMap<>();
    private HashMap<Integer, String> mNamesZh = new HashMap<>();
    private static Catalog sInstance = null;

    public static Catalog instance() throws NullPointerException
    {
        if (sInstance == null)
        {
            throw new NullPointerException("run init() before instance()");
        }
        return sInstance;
    }

    public synchronized static void init(InputStream catalogStream,
                                         InputStream nameStream) throws IOException
    {
        init(catalogStream, nameStream, null);
    }

    public synchronized static void init(InputStream catalogStream,
                                         InputStream nameStream,
                                         InputStream zhNameStream) throws IOException
    {
        if (catalogStream == null)
        {
            throw new NullPointerException("stream must not be null");
        }
        else if (sInstance == null)
        {
            sInstance = new Catalog(catalogStream, nameStream, zhNameStream);
        }
    }

    private Catalog(InputStream catalogStream,
                    InputStream namesStream,
                    InputStream zhNamesStream) throws IOException
    {
        if (namesStream != null)
        {
            BufferedReader nameReader = new BufferedReader(new InputStreamReader(
                    namesStream, StandardCharsets.UTF_8));
            String line;
            while ((line = nameReader.readLine()) != null)
            {
                if (line.trim().isEmpty())
                {
                    continue;
                }
                String[] lItems = line.split("\t");
                if (lItems.length >= 2)
                {
                    mNames.put(Integer.valueOf(lItems[1].trim()), lItems[0].trim());
                }
            }
        }

        if (zhNamesStream != null)
        {
            BufferedReader zhReader = new BufferedReader(new InputStreamReader(
                    zhNamesStream, StandardCharsets.UTF_8));
            String line;
            while ((line = zhReader.readLine()) != null)
            {
                if (line.trim().isEmpty() || line.startsWith("#"))
                {
                    continue;
                }
                String[] lItems = line.split("\t");
                if (lItems.length >= 2)
                {
                    mNamesZh.put(Integer.valueOf(lItems[0].trim()), lItems[1].trim());
                }
            }
        }

        BufferedReader catalogReader = new BufferedReader(new InputStreamReader(
                catalogStream, StandardCharsets.UTF_8));
        String line;
        while ((line = catalogReader.readLine()) != null)
        {
            try
            {
                Entry e = new Entry(line);
                mEntires.put(e.hr, e);
            }
            catch (Exception ignored)
            {
            }
        }
    }

    public final Collection<Entry> get()
    {
        return mEntires.values();
    }

    public Entry get(int id)
    {
        return mEntires.get(id);
    }
}
