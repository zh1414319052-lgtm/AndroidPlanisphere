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

import java.util.ArrayList;
import java.util.List;

public class TonightSummary
{
    public static class Row
    {
        public final String label;
        public final String detail;
        public final SearchItem locateTarget;

        public Row(String label, String detail, SearchItem locateTarget)
        {
            this.label = label;
            this.detail = detail;
            this.locateTarget = locateTarget;
        }
    }

    public String headerText;
    public String sunRiseShort;
    public String sunSetShort;
    public String astroDuskShort;
    public String astroDawnShort;
    public String moonPhaseName;
    public double moonPhasePercent;
    public boolean moonIsWaxing = true;
    public String moonRiseShort;
    public String moonSetShort;
    public SearchItem sunTarget;
    public SearchItem moonTarget;
    public final List<Row> sunRows = new ArrayList<>();
    public final List<Row> moonRows = new ArrayList<>();
    public final List<Row> planetRows = new ArrayList<>();
    public final List<Row> messierRows = new ArrayList<>();
}
