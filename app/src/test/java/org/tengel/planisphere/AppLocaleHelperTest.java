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

import org.junit.Test;
import org.tengel.planisphere.dialog.LocationDialog;
import java.util.Locale;
import static org.junit.Assert.*;

public class AppLocaleHelperTest
{
    @Test
    public void primaryChineseVariantsMapToSimplifiedChinese()
    {
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh-CN", "en-US"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh-SG", "en-US"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh-TW", "en-US"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh-HK", "en-US"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh-Hans-CN", "en-US"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("zh-Hant-TW", "en-US"));
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLocaleHelper.resolvePrimaryLanguageTag("ZH_tw", "en_US"));
    }

    @Test
    public void primaryNonChineseDoesNotScanSecondaryChinese()
    {
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("en", "zh-CN"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("en-US", "zh-CN"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("en-GB", "zh-TW"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("ja-JP", "zh-CN"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("ja-JP", "zh-TW"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("de-DE", "zh-CN"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("fr-FR", "zh-Hans"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag((String) null, "zh-CN"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag("", "zh-CN"));
        assertEquals(Locale.ENGLISH, AppLocaleHelper.resolvePrimaryLanguageTag());
    }

    @Test
    public void numericInputAndViewDirectionHelpers()
    {
        assertNull(LocationDialog.parseFiniteFloat(""));
        assertNull(LocationDialog.parseFiniteFloat("-"));
        assertNull(LocationDialog.parseFiniteFloat("."));
        assertNull(LocationDialog.parseFiniteFloat("NaN"));
        assertNull(LocationDialog.parseFiniteFloat("Infinity"));
        assertEquals(40.0f, LocationDialog.parseFiniteFloat("40.0"), 0.0001f);
        assertEquals(-116.5f, LocationDialog.parseFiniteFloat(" -116,5 "), 0.0001f);

        assertEquals(0, Settings.normalizeViewDirection(0));
        assertEquals(270, Settings.normalizeViewDirection(-90));
        assertEquals(90, Settings.normalizeViewDirection(450));

        assertEquals(0.0, CompassController.compassToViewDirection(180.0), 0.001);
        assertEquals(90.0, CompassController.compassToViewDirection(90.0), 0.001);
        assertEquals(180.0, CompassController.compassToViewDirection(0.0), 0.001);
        assertEquals(270.0, CompassController.compassToViewDirection(270.0), 0.001);
    }
}
