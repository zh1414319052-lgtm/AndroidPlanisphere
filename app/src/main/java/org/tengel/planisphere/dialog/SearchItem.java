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

public class SearchItem
{
    public enum Kind
    {
        SUN, MOON, PLANET, CONSTELLATION, MESSIER, STAR
    }

    public final Kind kind;
    public final String refKey;
    public final String title;
    public final String subtitle;
    public final double azimuth;
    public final double elevation;
    public final double magnitude;
    public final boolean hasMagnitude;

    public SearchItem(Kind kind, String refKey, String title, String subtitle,
                      double azimuth, double elevation, double magnitude, boolean hasMagnitude)
    {
        this.kind = kind;
        this.refKey = refKey;
        this.title = title;
        this.subtitle = subtitle;
        this.azimuth = azimuth;
        this.elevation = elevation;
        this.magnitude = magnitude;
        this.hasMagnitude = hasMagnitude;
    }

    @Override
    public String toString()
    {
        if (subtitle != null && !subtitle.isEmpty())
        {
            return title + "\n" + subtitle;
        }
        return title;
    }
}
