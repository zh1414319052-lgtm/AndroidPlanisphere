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
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import java.util.List;
import java.util.Locale;

/**
 * Resolves the application UI locale strictly from the first entry of the
 * operating system's preferred language list:
 * - Any Chinese variant ("zh", "zh-CN", "zh-TW", "zh-HK", "zh-Hans", "zh-Hant", etc.)
 *   maps to Simplified Chinese (zh-CN).
 * - English ("en" and any region/variant) maps to English (en).
 * - Any other primary language or unavailable locale falls back to English (en),
 *   without scanning lower-priority candidate languages.
 */
public final class AppLocaleHelper
{
    private AppLocaleHelper()
    {
    }

    public static Locale resolvePrimaryLanguageTag(String... orderedLanguageTags)
    {
        if (orderedLanguageTags == null || orderedLanguageTags.length == 0)
        {
            return Locale.ENGLISH;
        }
        String first = orderedLanguageTags[0];
        if (first == null)
        {
            return Locale.ENGLISH;
        }
        String normalized = first.trim().replace('_', '-').toLowerCase(Locale.ROOT);
        if (normalized.isEmpty())
        {
            return Locale.ENGLISH;
        }
        int sep = normalized.indexOf('-');
        String primarySubtag = (sep >= 0) ? normalized.substring(0, sep) : normalized;
        if ("zh".equals(primarySubtag))
        {
            return Locale.SIMPLIFIED_CHINESE;
        }
        return Locale.ENGLISH;
    }

    public static Locale resolvePrimaryLocale(List<Locale> orderedLocales)
    {
        if (orderedLocales == null || orderedLocales.isEmpty() || orderedLocales.get(0) == null)
        {
            return Locale.ENGLISH;
        }
        return resolvePrimaryLanguageTag(orderedLocales.get(0).getLanguage());
    }

    public static Locale getSystemPrimaryLocale()
    {
        try
        {
            Configuration sysConfig = Resources.getSystem().getConfiguration();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            {
                LocaleList list = sysConfig.getLocales();
                if (list != null && !list.isEmpty())
                {
                    return list.get(0);
                }
            }
            @SuppressWarnings("deprecation")
            Locale legacy = sysConfig.locale;
            return legacy;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    public static Locale resolveSystemPrimaryTargetLocale()
    {
        Locale primary = getSystemPrimaryLocale();
        if (primary == null)
        {
            return Locale.ENGLISH;
        }
        return resolvePrimaryLanguageTag(primary.getLanguage());
    }

    public static boolean isSimplifiedChinese(Locale locale)
    {
        return locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
    }

    public static String getTargetLanguageCode()
    {
        return isSimplifiedChinese(resolveSystemPrimaryTargetLocale()) ? "zh" : "en";
    }

    public static Context wrapContext(Context base)
    {
        Locale target = resolveSystemPrimaryTargetLocale();
        Locale.setDefault(target);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
        {
            LocaleList singleLocaleList = new LocaleList(target);
            LocaleList.setDefault(singleLocaleList);
            config.setLocales(singleLocaleList);
            config.setLocale(target);
        }
        else
        {
            config.setLocale(target);
        }
        return base.createConfigurationContext(config);
    }
}
