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
import java.util.ArrayList;
import java.util.List;

/**
 * Offline catalog of all 110 Messier deep-sky objects (M1-M110).
 */
public class MessierDb
{
    public static class Entry
    {
        public final String id;
        public final double rightAscension; // hours
        public final double declination;    // degrees
        public final double apparentMagnitude;
        public final String typeCode;       // GX, OC, GC, NB, PN, SR, OT
        public final String constellationAbbr;
        public final String nameEn;
        public final String nameZh;
        public final String wikidataId;

        public Entry(String id, double raHours, double decDeg, double mag,
                     String typeCode, String constellationAbbr,
                     String nameEn, String nameZh, String wikidataId)
        {
            this.id = id;
            this.rightAscension = raHours;
            this.declination = decDeg;
            this.apparentMagnitude = mag;
            this.typeCode = typeCode;
            this.constellationAbbr = constellationAbbr;
            this.nameEn = nameEn;
            this.nameZh = nameZh;
            this.wikidataId = wikidataId;
        }

        public String getDisplayName(boolean isChinese)
        {
            if (isChinese)
            {
                if (nameZh != null && !nameZh.isEmpty())
                {
                    if (nameZh.startsWith(id + " "))
                    {
                        return nameZh;
                    }
                    return id + " " + nameZh;
                }
                return id;
            }
            if (nameEn != null && !nameEn.isEmpty() && !nameEn.equals("Messier " + id.substring(1)))
            {
                return id + " " + nameEn;
            }
            return id;
        }

        public String getShortLabel(boolean isChinese)
        {
            if (isChinese && nameZh != null && !nameZh.isEmpty() && !nameZh.startsWith(id + " "))
            {
                return id + " " + nameZh;
            }
            return id;
        }

        public int getTypeStringRes()
        {
            switch (typeCode)
            {
                case "GX":
                    return R.string.dso_type_galaxy;
                case "OC":
                    return R.string.dso_type_open_cluster;
                case "GC":
                    return R.string.dso_type_globular_cluster;
                case "NB":
                    return R.string.dso_type_nebula;
                case "PN":
                    return R.string.dso_type_planetary_nebula;
                case "SR":
                    return R.string.dso_type_supernova_remnant;
                default:
                    return R.string.dso_type_other;
            }
        }
    }

    private static MessierDb sInstance = null;
    private final ArrayList<Entry> mEntries = new ArrayList<>();

    public static MessierDb instance()
    {
        if (sInstance == null)
        {
            throw new NullPointerException("run init() before instance()");
        }
        return sInstance;
    }

    public synchronized static void init(InputStream stream) throws IOException
    {
        if (stream == null)
        {
            throw new NullPointerException("stream must not be null");
        }
        if (sInstance == null)
        {
            sInstance = new MessierDb(stream);
        }
    }

    private MessierDb(InputStream stream) throws IOException
    {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null)
        {
            if (line.trim().isEmpty() || line.startsWith("#"))
            {
                continue;
            }
            String[] parts = line.split("\t");
            if (parts.length < 9)
            {
                continue;
            }
            mEntries.add(new Entry(
                    parts[0].trim(),
                    Double.parseDouble(parts[1].trim()),
                    Double.parseDouble(parts[2].trim()),
                    Double.parseDouble(parts[3].trim()),
                    parts[4].trim(),
                    parts[5].trim(),
                    parts[6].trim(),
                    parts[7].trim(),
                    parts[8].trim()
            ));
        }
    }

    public List<Entry> get()
    {
        return mEntries;
    }
}
