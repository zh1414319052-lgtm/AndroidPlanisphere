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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Offline city & dark-sky preset database plus user-saved favorite locations.
 */
public class CityPresetDb
{
    public static class City
    {
        public final String nameZh;
        public final String nameEn;
        public final String regionZh;
        public final String regionEn;
        public final float latitude;
        public final float longitude;
        public final boolean isFavorite;

        public City(String nameZh, String nameEn, String regionZh, String regionEn,
                    float latitude, float longitude, boolean isFavorite)
        {
            this.nameZh = nameZh;
            this.nameEn = nameEn;
            this.regionZh = regionZh;
            this.regionEn = regionEn;
            this.latitude = latitude;
            this.longitude = longitude;
            this.isFavorite = isFavorite;
        }

        public String getPrimaryName(boolean isChinese)
        {
            if (isChinese)
            {
                return (nameZh != null && !nameZh.isEmpty()) ? nameZh : nameEn;
            }
            return (nameEn != null && !nameEn.isEmpty()) ? nameEn : nameZh;
        }

        public String getDisplayLabel(boolean isChinese)
        {
            String name = getPrimaryName(isChinese);
            String region = isChinese ? regionZh : regionEn;
            String coords = String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude);
            if (region != null && !region.isEmpty())
            {
                return name + " (" + region + ")  " + coords;
            }
            return name + "  " + coords;
        }

        public boolean matches(String queryLower)
        {
            if (queryLower == null || queryLower.isEmpty())
            {
                return true;
            }
            return containsLower(nameZh, queryLower)
                    || containsLower(nameEn, queryLower)
                    || containsLower(regionZh, queryLower)
                    || containsLower(regionEn, queryLower);
        }

        private static boolean containsLower(String value, String needleLower)
        {
            return value != null && value.toLowerCase(Locale.ROOT).contains(needleLower);
        }
    }

    private static CityPresetDb sInstance = null;
    private final ArrayList<City> mPresets = new ArrayList<>();

    public static CityPresetDb instance()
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
            sInstance = new CityPresetDb(stream);
        }
    }

    private CityPresetDb(InputStream stream) throws IOException
    {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null)
        {
            if (line.trim().isEmpty() || line.startsWith("#"))
            {
                continue;
            }
            String[] p = line.split("\t");
            if (p.length < 6)
            {
                continue;
            }
            mPresets.add(new City(
                    p[0].trim(),
                    p[1].trim(),
                    p[2].trim(),
                    p[3].trim(),
                    Float.parseFloat(p[4].trim()),
                    Float.parseFloat(p[5].trim()),
                    false
            ));
        }
    }

    public List<City> getPresets()
    {
        return mPresets;
    }

    public static List<City> loadFavorites(Settings settings)
    {
        ArrayList<City> result = new ArrayList<>();
        if (settings == null)
        {
            return result;
        }
        String json = settings.getFavoriteLocationsJson();
        if (json == null || json.trim().isEmpty())
        {
            return result;
        }
        try
        {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); ++i)
            {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null)
                {
                    continue;
                }
                String name = obj.optString("name", "").trim();
                double lat = obj.optDouble("lat", Double.NaN);
                double lon = obj.optDouble("lon", Double.NaN);
                if (!name.isEmpty() && !Double.isNaN(lat) && !Double.isNaN(lon))
                {
                    result.add(new City(name, name, "", "", (float) lat, (float) lon, true));
                }
            }
        }
        catch (JSONException ignored)
        {
        }
        return result;
    }

    public static void saveFavorites(Settings settings, List<City> favorites)
    {
        if (settings == null)
        {
            return;
        }
        JSONArray arr = new JSONArray();
        for (City c : favorites)
        {
            try
            {
                JSONObject obj = new JSONObject();
                obj.put("name", c.nameZh);
                obj.put("lat", c.latitude);
                obj.put("lon", c.longitude);
                arr.put(obj);
            }
            catch (JSONException ignored)
            {
            }
        }
        settings.setFavoriteLocationsJson(arr.toString());
    }

    public static void addOrUpdateFavorite(Settings settings, String name, float lat, float lon)
    {
        String trimmed = name != null ? name.trim() : "";
        if (trimmed.isEmpty())
        {
            return;
        }
        List<City> favs = loadFavorites(settings);
        ArrayList<City> updated = new ArrayList<>();
        updated.add(new City(trimmed, trimmed, "", "", lat, lon, true));
        for (City existing : favs)
        {
            if (!existing.nameZh.equalsIgnoreCase(trimmed))
            {
                updated.add(existing);
            }
        }
        saveFavorites(settings, updated);
    }

    public static void removeFavorite(Settings settings, String name)
    {
        if (name == null)
        {
            return;
        }
        List<City> favs = loadFavorites(settings);
        ArrayList<City> updated = new ArrayList<>();
        for (City existing : favs)
        {
            if (!existing.nameZh.equals(name))
            {
                updated.add(existing);
            }
        }
        saveFavorites(settings, updated);
    }
}
