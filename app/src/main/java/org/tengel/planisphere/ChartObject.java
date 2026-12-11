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

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

enum ObjectType {STAR, PLANET, SUN, MOON, DSO, OTHER}

interface ChartObjectInterface
{
    void draw(DrawArea da, Canvas canvas);
}

public abstract class ChartObject implements ChartObjectInterface
{
    protected Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected Paint mPaintText = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected Engine mEngine;
    protected double[] mAzEle = {0.0, 0.0};
    protected String mText = null;
    protected String mTextLong = null;
    protected boolean mShowText = false;
    protected ObjectType mType;
    protected double mApparentMagnitude;
    protected float mFontScale;
    protected float mChartX;
    protected float mChartY;

    ChartObject(Engine e)
    {
        mEngine = e;
        mPaintText.setTextAlign(Paint.Align.CENTER);
        mFontScale = Settings.instance().getFontScale();
    }

    public double getAzimuth()
    {
        return mAzEle[0];
    }

    public double getElevation()
    {
        return mAzEle[1];
    }

    public String getText()
    {
        return mText;
    }

    public String getTextLong()
    {
        if (mTextLong == null)
        {
            return getText();
        }
        else
        {
            return mTextLong;
        }
    }

    public ObjectType getType()
    {
        return mType;
    }

    public String getTypeString()
    {
        int sid = R.string.unknown;
        switch (mType)
        {
            case STAR:
                sid = R.string.star;
                break;
            case PLANET:
                sid = R.string.planet;
                break;
            case SUN:
                sid = R.string.sun;
                break;
            case MOON:
                sid = R.string.moon;
                break;
            case DSO:
                sid = R.string.dso_type_other;
                break;
            default:
                break;
        }
        return mEngine.getActivity().getString(sid);
    }

    public double getApparentMagnitude()
    {
        return mApparentMagnitude;
    }

    public float getChartX()
    {
        return mChartX;
    }

    public float getChartY()
    {
        return mChartY;
    }
}

//-----------------------------------------------------------------------------

class AzGrid extends ChartObject
{
    public static int sColor;
    private float mAlignY;

    public AzGrid(Engine e)
    {
        super(e);
        float d = e.getActivity().getResources().getDisplayMetrics().density;
        mPaint.setColor(sColor);
        mPaint.setAlpha(125);
        mPaint.setStrokeWidth(0.75f * d);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaintText.setColor(sColor);
        mPaintText.setAlpha(165);
        mPaintText.setTextSize(Settings.instance().getTextSizeSmall() * mFontScale);
        mAlignY = (mPaintText.ascent() + mPaintText.descent()) / 2;
        mType = ObjectType.OTHER;
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        int[] center  = da.horizontal2area(0, 90);
        int[] pxy, pxyText;
        for (int az = 0; az < 360; az+=45)
        {
            pxy  = da.horizontal2area(az, 0);
            canvas.drawLine(center[0], center[1], pxy[0], pxy[1], mPaint);
            canvas.drawText(az + "°", pxy[0], pxy[1] - mAlignY,
                            mPaintText);
        }
        for (int ele = 0; ele < 90; ele+=30)
        {
            pxy  = da.horizontal2area(0, ele);
            pxyText  = da.horizontal2area(22.5, ele);
            float radius = (float) Math.sqrt(
                (pxy[1] - center[1]) * (pxy[1] - center[1]) +
                (pxy[0] - center[0]) * (pxy[0] - center[0]));
            canvas.drawCircle(center[0], center[1], radius, mPaint);
            canvas.drawText(ele + "°", pxyText[0], pxyText[1] - mAlignY, mPaintText);
        }
    }
}

//-----------------------------------------------------------------------------

class Horizon extends ChartObject
{
    public static int sColor = 0;
    private float mAlignY;
    private float mH;

    public Horizon(Engine e)
    {
        super(e);
        mPaint.setColor(sColor);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(e.getActivity().getResources().getDimension(R.dimen.horizon_width));
        mPaintText.setColor(sColor);
        mPaintText.setTextSize(Settings.instance().getTextSize() * mFontScale);
        mH = mPaintText.ascent() + mPaintText.descent();
        mAlignY = mH / 2;
        mType = ObjectType.OTHER;
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        // Engraved 360-degree bezel and serif cardinal markers are rendered
        // directly by DrawArea around the Prussian-blue lithograph sky disk.
    }
}

//-----------------------------------------------------------------------------

class InfoText extends ChartObject
{
    public static int sColor = 0;
    private final String mTimePart;
    private final String mLocationPart;

    public InfoText(Engine e, String timePart, String locationPart)
    {
        super(e);
        mTimePart = timePart != null ? timePart : "";
        mLocationPart = locationPart != null ? locationPart : "";
        mText = mTimePart + "  " + mLocationPart;
        mShowText = true;
        mPaintText.setColor(sColor);
        mPaintText.setTextSize(Settings.instance().getTextSizeSmall() * mFontScale);
        mPaintText.setTextAlign(Paint.Align.LEFT);
        mType = ObjectType.OTHER;
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        float d = da.getResources().getDisplayMetrics().density;
        float marginX = d * 10f;
        float marginY = d * 8f;
        float padH = d * 10f;
        float padV = d * 5f;
        float lineHeight = (mPaintText.descent() - mPaintText.ascent()) * 1.18f;
        float availableWidth = Math.max(0f,
                da.getWidth() - da.getSafeInsetLeft() - da.getSafeInsetRight() - (2 * (marginX + padH)));
        boolean singleLine = (mPaintText.measureText(mText) <= availableWidth) || mLocationPart.isEmpty();
        float contentW = singleLine
                ? Math.min(availableWidth, mPaintText.measureText(mText))
                : Math.min(availableWidth, Math.max(mPaintText.measureText(mTimePart), mPaintText.measureText(mLocationPart)));
        float contentH = singleLine
                ? (mPaintText.descent() - mPaintText.ascent())
                : (lineHeight + (mPaintText.descent() - mPaintText.ascent()));

        float left = da.getSafeInsetLeft() + marginX;
        float top = da.getSafeInsetTop() + marginY;
        android.graphics.RectF pill = new android.graphics.RectF(
                left, top, left + contentW + 2 * padH, top + contentH + 2 * padV);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setStyle(Paint.Style.FILL);
        bg.setColor(DrawArea.sPanelBgColor);
        bg.setAlpha(218);
        canvas.drawRoundRect(pill, d * 10f, d * 10f, bg);

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(d * 0.9f);
        border.setColor(DrawArea.sHairlineColor);
        canvas.drawRoundRect(pill, d * 10f, d * 10f, border);

        float x = left + padH;
        float baseline = top + padV - mPaintText.ascent();
        if (singleLine)
        {
            canvas.drawText(mText, x, baseline, mPaintText);
        }
        else
        {
            canvas.drawText(mTimePart, x, baseline, mPaintText);
            canvas.drawText(mLocationPart, x, baseline + lineHeight, mPaintText);
        }
    }
}

//-----------------------------------------------------------------------------

abstract class RoundObject extends ChartObject
{
    protected float mBaseSize;

    RoundObject(Engine e)
    {
        super(e);
        mBaseSize = Settings.instance().getStarSize();
        mPaintText.setTextAlign(Paint.Align.LEFT);
        mPaintText.setTextSize(Settings.instance().getTextSizeSmall() * mFontScale);
    }

    protected float calcRadius()
    {
        if (mApparentMagnitude <= -20)
        {
            return 9 * mBaseSize;
        }
        else if (mApparentMagnitude <= -10.0)
        {
            return 7 * mBaseSize;
        }
        else if (mApparentMagnitude <= -3.0)
        {
            return 5 * mBaseSize;
        }
        else if (mApparentMagnitude <= -1.0)
        {
            return 4 * mBaseSize;
        }
        else if (mApparentMagnitude <= 1.0)
        {
            return 3 * mBaseSize;
        }
        else if (mApparentMagnitude <= 3.0)
        {
            return 2 * mBaseSize;
        }
        else if (mApparentMagnitude <= 5.0)
        {
            return 1 * mBaseSize;
        }
        else
        {
            return 0.5f * mBaseSize;
        }
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        int[] center = da.horizontal2area(mAzEle[0], mAzEle[1]);
        mChartX = center[0];
        mChartY = center[1];
        float radius = calcRadius();
        canvas.drawCircle(center[0], center[1], radius, mPaint);

        if (mShowText && mText != null)
        {
            canvas.drawText(mText, center[0] + radius + (mBaseSize * 1.5f), center[1], mPaintText);
        }
    }
}

//-----------------------------------------------------------------------------

class Star extends RoundObject
{
    public static int sColor;
    public static int sTextColor;
    private Catalog.Entry mEntry;

    public Star(Engine engine, Catalog.Entry ce, boolean isNamesEnabled)
    {
        super(engine);
        mEntry = ce;
        mAzEle = mEngine.equatorial2horizontal(ce.rightAscension, ce.declination);
        mApparentMagnitude = ce.apparentMagnitude;

        Settings settings = Settings.instance();
        int style = settings.getStyle();
        if (settings.isStarColorsEnabled() && style != R.style.AppThemeNight && ce.bvColor != null)
        {
            // Both Light (Prussian-blue lithograph plate) and Dark (nocturnal Prussian plate)
            // render stars on a deep celestial blue disk, so luminous spectral colors apply to both.
            mPaint.setColor(bvToStarColor(ce.bvColor, false));
        }
        else
        {
            mPaint.setColor(sColor);
        }
        mPaintText.setColor(sTextColor);

        boolean isChinese = settings.isChineseUi();
        String localizedName = mEntry.getDisplayName(isChinese);
        if (localizedName != null)
        {
            mText = localizedName;
            mTextLong = localizedName;
            if (isChinese && mEntry.name != null && !mEntry.name.equals(localizedName))
            {
                mTextLong += " / " + mEntry.name;
            }
            if (mEntry.bayerFlamsteed != null && mEntry.bayerFlamsteed.length() > 0)
            {
                mTextLong += " (" + mEntry.bayerFlamsteed + ")";
            }
            mShowText = isNamesEnabled;
        }
        else
        {
            mText = "HR " + mEntry.hr;
            if (mEntry.bayerFlamsteed != null && mEntry.bayerFlamsteed.length() > 0)
            {
                mText += " (" + mEntry.bayerFlamsteed + ")";
            }
        }
        mType = ObjectType.STAR;
    }

    public Catalog.Entry getCatalogEntry()
    {
        return mEntry;
    }

    public static int bvToStarColor(double bv, boolean isLightTheme)
    {
        if (isLightTheme)
        {
            if (bv < 0.0) return Color.rgb(30, 86, 197);
            if (bv < 0.3) return Color.rgb(48, 74, 128);
            if (bv < 0.6) return Color.rgb(74, 66, 38);
            if (bv < 0.95) return Color.rgb(153, 107, 0);
            if (bv < 1.4) return Color.rgb(196, 90, 0);
            return Color.rgb(183, 40, 30);
        }
        else
        {
            if (bv < 0.0) return Color.rgb(155, 184, 255);
            if (bv < 0.3) return Color.rgb(220, 230, 255);
            if (bv < 0.6) return Color.rgb(255, 248, 231);
            if (bv < 0.95) return Color.rgb(255, 228, 156);
            if (bv < 1.4) return Color.rgb(255, 190, 118);
            return Color.rgb(255, 138, 101);
        }
    }
}

//-----------------------------------------------------------------------------

class ChartPlanet extends RoundObject
{
    public static int sColor;
    public static int sTextColor;
    private Planet mPlanet;

    public ChartPlanet(Engine e, Planet planet, boolean showName)
    {
        super(e);
        mPlanet = planet;
        mAzEle = mEngine.equatorial2horizontal(planet.mRa / 15, planet.mDeclination);
        mApparentMagnitude = mPlanet.mApparentMagnitude;
        mText = Settings.instance().translateName(mPlanet.mName);
        mShowText = showName;
        mPaint.setColor(sColor);
        mPaintText.setColor(sTextColor);
        mType = ObjectType.PLANET;
    }

    public Planet getPlanet()
    {
        return mPlanet;
    }
}

//-----------------------------------------------------------------------------

class Sun extends RoundObject
{
    public static int sColor;
    public static int sTextColor;
    public static final String sWikidataId = "Q525";
    public double mRa;
    public double mDeclination;
    public double mEcliptic_lon;

    public Sun(Engine e, boolean showName)
    {
        super(e);
        double[] latLonDist = Astro.calcPositionSunEcliptic(
            Astro.julian_date(mEngine.getTime()));
        mEcliptic_lon = latLonDist[1];
        double[] raDec = Astro.geoEcl2geoEqua(latLonDist[0], latLonDist[1]);
        mRa = raDec[0];
        mDeclination = raDec[1];
        mAzEle = mEngine.equatorial2horizontal(raDec[0] / 15, raDec[1]);
        mApparentMagnitude = -26.74;
        mText = Settings.instance().translateName("Sun");
        mShowText = showName;
        mPaint.setColor(sColor);
        mPaintText.setColor(sTextColor);
        mType = ObjectType.SUN;
    }
}

//-----------------------------------------------------------------------------

class Moon extends RoundObject
{
    public static int sColor;
    public static int sTextColor;
    public static final String sWikidataId = "Q405";
    public double mPhase;
    public double mDistance_sun;
    public double mDistance_earth;
    public double mElongationDeg;
    public boolean mIsWaxing;
    private final Paint mRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPhasePath = new Path();
    private final RectF mOuterRect = new RectF();
    private final RectF mInnerRect = new RectF();

    public Moon(Engine e, boolean showName)
    {
        super(e);
        double jd = Astro.julian_date(mEngine.getTime());
        double[] geoEclPos = Astro.calcPositionMoon(jd);
        double[] sunEclPos = Astro.calcPositionSunEcliptic(jd);
        mDistance_earth = geoEclPos[2];
        double[] raDec = Astro.geoEcl2geoEqua(geoEclPos[0], geoEclPos[1]);

        mAzEle = mEngine.equatorial2horizontal(raDec[0] / 15, raDec[1]);
        mApparentMagnitude = -12.7;
        mText = Settings.instance().translateName("Moon");
        mShowText = showName;
        mPaint.setColor(sColor);
        mPaintText.setColor(sTextColor);
        mRimPaint.setColor(sColor);
        mRimPaint.setStyle(Paint.Style.STROKE);
        mRimPaint.setStrokeWidth(Math.max(1.2f, mBaseSize * 0.8f));
        mRimPaint.setAlpha(110);
        mType = ObjectType.MOON;

        double[] helioEclPos = Astro.geoEcl2helioEcl(
                Planet.sEarth.mHelio_lon, Planet.sEarth.mHelio_lat, Planet.sEarth.mDistance_sun,
                geoEclPos[1], geoEclPos[0], geoEclPos[2]);
        mDistance_sun = helioEclPos[2];
        mPhase = Astro.calcPhase(mDistance_earth, mDistance_sun, Planet.sEarth.mDistance_sun);
        mElongationDeg = Astro.mod(geoEclPos[1] - sunEclPos[1], 360);
        mIsWaxing = mElongationDeg < 180.0;
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        int[] center = da.horizontal2area(mAzEle[0], mAzEle[1]);
        mChartX = center[0];
        mChartY = center[1];
        float r = Math.max(calcRadius(), 6.5f * mBaseSize);
        float cx = center[0];
        float cy = center[1];

        // Faint full lunar disc outline so even New/thin crescent Moon is easy to spot
        canvas.drawCircle(cx, cy, r, mRimPaint);

        double k = Math.max(0.0, Math.min(1.0, mPhase / 100.0));
        if (k >= 0.98)
        {
            canvas.drawCircle(cx, cy, r, mPaint);
        }
        else if (k > 0.02)
        {
            // Half-width of the inner terminator ellipse: r * |1 - 2k|
            float rx = (float) (r * Math.abs(1.0 - 2.0 * k));
            mOuterRect.set(cx - r, cy - r, cx + r, cy + r);
            mInnerRect.set(cx - rx, cy - r, cx + rx, cy + r);
            mPhasePath.reset();
            if (mIsWaxing)
            {
                // Lit on right limb (-90 -> +90 deg)
                mPhasePath.arcTo(mOuterRect, -90f, 180f, true);
                if (rx < 0.25f)
                {
                    mPhasePath.close();
                }
                else if (k < 0.5)
                {
                    // Crescent: terminator curves right (+90 -> -90 clockwise = -180)
                    mPhasePath.arcTo(mInnerRect, 90f, -180f, false);
                    mPhasePath.close();
                }
                else
                {
                    // Gibbous: terminator curves left (+90 -> +270 = +180)
                    mPhasePath.arcTo(mInnerRect, 90f, 180f, false);
                    mPhasePath.close();
                }
            }
            else
            {
                // Waning: lit on left limb (+90 -> +270 deg)
                mPhasePath.arcTo(mOuterRect, 90f, 180f, true);
                if (rx < 0.25f)
                {
                    mPhasePath.close();
                }
                else if (k < 0.5)
                {
                    // Crescent: terminator curves left (-90 -> +90 = -180 sweep from 270)
                    mPhasePath.arcTo(mInnerRect, 270f, -180f, false);
                    mPhasePath.close();
                }
                else
                {
                    // Gibbous: terminator curves right (270 -> 450 = +180)
                    mPhasePath.arcTo(mInnerRect, 270f, 180f, false);
                    mPhasePath.close();
                }
            }
            canvas.drawPath(mPhasePath, mPaint);
        }

        if (mShowText && mText != null)
        {
            canvas.drawText(mText, cx + r + (mBaseSize * 2f), cy, mPaintText);
        }
    }

    public int getPhaseNameRes()
    {
        if (mPhase < 2.5) return R.string.moon_phase_new;
        if (mPhase > 97.5) return R.string.moon_phase_full;
        if (mIsWaxing)
        {
            if (mPhase < 45.0) return R.string.moon_phase_waxing_crescent;
            if (mPhase <= 55.0) return R.string.moon_phase_first_quarter;
            return R.string.moon_phase_waxing_gibbous;
        }
        else
        {
            if (mPhase > 55.0) return R.string.moon_phase_waning_gibbous;
            if (mPhase >= 45.0) return R.string.moon_phase_last_quarter;
            return R.string.moon_phase_waning_crescent;
        }
    }
}

//-----------------------------------------------------------------------------

class ChartMessier extends ChartObject
{
    public static int sColor;
    private final MessierDb.Entry mEntry;
    private final float mBaseSize;
    private final Paint mDashedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mOvalRect = new RectF();

    public ChartMessier(Engine e, MessierDb.Entry entry, boolean showName)
    {
        super(e);
        mEntry = entry;
        mBaseSize = Settings.instance().getStarSize();
        mAzEle = mEngine.equatorial2horizontal(entry.rightAscension, entry.declination);
        mApparentMagnitude = entry.apparentMagnitude;
        boolean isChinese = Settings.instance().isChineseUi();
        mText = entry.getShortLabel(isChinese);
        mTextLong = entry.getDisplayName(isChinese);
        mShowText = showName;
        mType = ObjectType.DSO;

        mPaint.setColor(sColor);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(Math.max(1.2f, mBaseSize * 0.9f));

        mDashedPaint.setColor(sColor);
        mDashedPaint.setStyle(Paint.Style.STROKE);
        mDashedPaint.setStrokeWidth(Math.max(1.2f, mBaseSize * 0.9f));
        mDashedPaint.setPathEffect(new DashPathEffect(new float[]{mBaseSize * 2f, mBaseSize * 1.5f}, 0));

        mPaintText.setColor(sColor);
        mPaintText.setTextAlign(Paint.Align.LEFT);
        mPaintText.setTextSize(Settings.instance().getTextSizeSmall() * mFontScale);
    }

    public MessierDb.Entry getEntry()
    {
        return mEntry;
    }

    @Override
    public String getTypeString()
    {
        return mEngine.getActivity().getString(mEntry.getTypeStringRes());
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        int[] center = da.horizontal2area(mAzEle[0], mAzEle[1]);
        mChartX = center[0];
        mChartY = center[1];
        float cx = center[0];
        float cy = center[1];
        float r = Math.max(4.5f, 4.2f * mBaseSize);

        switch (mEntry.typeCode)
        {
            case "GX":
                canvas.save();
                canvas.rotate(-30f, cx, cy);
                mOvalRect.set(cx - r * 1.45f, cy - r * 0.7f, cx + r * 1.45f, cy + r * 0.7f);
                canvas.drawOval(mOvalRect, mPaint);
                canvas.restore();
                break;
            case "GC":
                canvas.drawCircle(cx, cy, r, mPaint);
                canvas.drawLine(cx - r, cy, cx + r, cy, mPaint);
                canvas.drawLine(cx, cy - r, cx, cy + r, mPaint);
                break;
            case "OC":
                canvas.drawCircle(cx, cy, r * 1.1f, mDashedPaint);
                break;
            case "PN":
                canvas.drawCircle(cx, cy, r * 0.75f, mPaint);
                canvas.drawLine(cx - r * 1.4f, cy, cx - r * 0.75f, cy, mPaint);
                canvas.drawLine(cx + r * 0.75f, cy, cx + r * 1.4f, cy, mPaint);
                canvas.drawLine(cx, cy - r * 1.4f, cx, cy - r * 0.75f, mPaint);
                canvas.drawLine(cx, cy + r * 0.75f, cx, cy + r * 1.4f, mPaint);
                break;
            case "NB":
            case "SR":
                mOvalRect.set(cx - r, cy - r, cx + r, cy + r);
                canvas.drawRoundRect(mOvalRect, r * 0.25f, r * 0.25f, mPaint);
                break;
            default:
                canvas.drawLine(cx, cy - r, cx + r, cy, mPaint);
                canvas.drawLine(cx + r, cy, cx, cy + r, mPaint);
                canvas.drawLine(cx, cy + r, cx - r, cy, mPaint);
                canvas.drawLine(cx - r, cy, cx, cy - r, mPaint);
                break;
        }

        if (mShowText && mText != null)
        {
            canvas.drawText(mText, cx + r * 1.5f, cy + (mPaintText.getTextSize() * 0.3f), mPaintText);
        }
    }
}

//=============================================================================

abstract class LineObject extends ChartObject
{
    protected ArrayList<ArrayList<double[]>> mLines = new ArrayList<>();
    protected ArrayList<double[]> mTextCoords = new ArrayList<>();
    protected ArrayList<String> mTexts = new ArrayList<>();
    protected ArrayList<String> mTextsCenter = new ArrayList<>();
    protected boolean mShowLines = true;

    public LineObject(Engine e)
    {
        super(e);
    }

    @Override
    public void draw(DrawArea da, Canvas canvas)
    {
        if (mShowLines)
        {
            for (ArrayList<double[]> line : mLines)
            {
                drawLine(da, canvas, line);
            }
        }

        int[] pxy;
        Iterator<double[]> coordIter = mTextCoords.iterator();
        Iterator<String> textIter = mTexts.iterator();
        while (coordIter.hasNext() && textIter.hasNext())
        {
            pxy = da.horizontal2area(coordIter.next());
            canvas.drawText(textIter.next(), pxy[0], pxy[1], mPaintText);
        }

        Iterator<ArrayList<double[]>> lineIter = mLines.iterator();
        Iterator<String> textCenterIter = mTextsCenter.iterator();
        while (lineIter.hasNext() && textCenterIter.hasNext())
        {
            ArrayList<double[]> linePoints = lineIter.next();
            String label = textCenterIter.next();
            if (linePoints.isEmpty())
            {
                continue;
            }
            float xMax = -Float.MAX_VALUE, xMin = Float.MAX_VALUE;
            float yMax = -Float.MAX_VALUE, yMin = Float.MAX_VALUE;
            for (double[] point : linePoints)
            {
                int[] pointXy = da.horizontal2area(point);
                xMax = Math.max(xMax, pointXy[0]);
                xMin = Math.min(xMin, pointXy[0]);
                yMax = Math.max(yMax, pointXy[1]);
                yMin = Math.min(yMin, pointXy[1]);
            }
            canvas.drawText(label,
                            xMin + ((xMax - xMin) / 2),
                            yMin + ((yMax - yMin) / 2), mPaintText);
        }
    }

    private void drawLine(DrawArea da, Canvas canvas, ArrayList<double[]> line)
    {
        if (line.isEmpty())
        {
            return;
        }
        int[] pFrom;
        int[] pTo;
        Iterator<double[]> iterator = line.iterator();
        pFrom = da.horizontal2area(iterator.next());
        while (iterator.hasNext())
        {
            pTo = da.horizontal2area(iterator.next());
            canvas.drawLine(pFrom[0], pFrom[1], pTo[0], pTo[1], mPaint);
            pFrom = pTo;
        }
    }
}

//-----------------------------------------------------------------------------

class EqGrid extends LineObject
{
    public static int sColor;

    public EqGrid(Engine e)
    {
        super(e);
        mType = ObjectType.OTHER;
        mPaint.setColor(sColor);
        mPaintText.setColor(sColor);
        mPaintText.setTextSize(Settings.instance().getTextSize() * mFontScale);
        ArrayList<double[]> line;
        for (int dec = -30; dec < 90; dec+=30)
        {
            line = new ArrayList<>();
            for (int ra = 0; ra <= 24; ++ra)
            {
                line.add(mEngine.equatorial2horizontal(ra, dec));
            }
            mLines.add(line);
            mTextCoords.add(mEngine.equatorial2horizontal(1, dec));
            mTexts.add(dec + "°");
        }
        for (int ra = 0; ra < 24; ra+=2)
        {
            line = new ArrayList<>();
            for (int dec = -30; dec <= 90; dec+=10)
            {
                line.add(mEngine.equatorial2horizontal(ra, dec));
            }
            mLines.add(line);
            mTextCoords.add(mEngine.equatorial2horizontal(ra, -30));
            mTexts.add(ra + " h");
        }
    }
}

//-----------------------------------------------------------------------------

class Equator extends LineObject
{
    public static int sColor;

    public Equator(Engine e)
    {
        super(e);
        mType = ObjectType.OTHER;
        mPaint.setColor(sColor);
        ArrayList<double[]> line = new ArrayList<>();
        for (int ra = 0; ra <= 24; ra++)
        {
            line.add(mEngine.equatorial2horizontal(ra, 0));
        }
        mLines.add(line);
    }
}

//-----------------------------------------------------------------------------

class Ecliptic extends LineObject
{
    public static int sColor;

    public Ecliptic(Engine e)
    {
        super(e);
        mType = ObjectType.OTHER;
        mPaint.setColor(sColor);
        mPaint.setStyle(Paint.Style.STROKE);
        float d = e.getActivity().getResources().getDisplayMetrics().density;
        mPaint.setStrokeWidth(1.2f * d);
        mPaint.setPathEffect(new DashPathEffect(new float[]{6f * d, 4.5f * d}, 0));
        mPaintText.setColor(sColor);
        mPaintText.setTextSize(Settings.instance().getTextSizeSmall() * mFontScale);
        double[] raDec;
        ArrayList<double[]> line = new ArrayList<>();
        double[] labelCoord = null;
        for (int lon = 0; lon <= 360; lon+=10)
        {
            raDec = Astro.geoEcl2geoEqua(0.0, lon);
            double[] hor = mEngine.equatorial2horizontal(raDec[0] / 15, raDec[1]);
            line.add(hor);
            if (labelCoord == null && hor[1] > 18.0 && hor[1] < 55.0)
            {
                labelCoord = hor;
            }
        }
        mLines.add(line);
        if (labelCoord != null)
        {
            mTextCoords.add(labelCoord);
            mTexts.add(e.getActivity().getString(R.string.ecliptic));
        }
    }
}

//-----------------------------------------------------------------------------

class ConstLines extends LineObject
{
    public static int sColor;

    public ConstLines(Engine e, ConstellationDb db, ConstBoundaries boundaries,
                      boolean isLinesEnabled, boolean isNamesEnabled)
    {
        super(e);
        mType = ObjectType.OTHER;
        float d = e.getActivity().getResources().getDisplayMetrics().density;
        mPaint.setColor(sColor);
        mPaint.setAlpha(185);
        mPaint.setStrokeWidth(0.95f * d);
        mPaintText.setColor(sColor);
        mPaintText.setAlpha(235);
        mPaintText.setTextSize(Settings.instance().getTextSizeSmall() * mFontScale);
        for (ConstellationDb.Constellation constellation : db.get())
        {
            if (!boundaries.isVisible(constellation.mName))
            {
                continue;
            }
            ArrayList<double[]> constLine = new ArrayList<>();
            for (Catalog.Entry ce : constellation.mLine)
            {
                constLine.add(mEngine.equatorial2horizontal(ce.rightAscension, ce.declination));
            }
            mShowLines = isLinesEnabled;
            mLines.add(constLine);
            if (isNamesEnabled)
            {
                mTextsCenter.add(db.getName(constellation.mName));
            }
        }
    }
}

//-----------------------------------------------------------------------------

class ConstBoundaries extends LineObject
{
    public static int sColor;
    private HashMap<String, Boolean> mVisibility = new HashMap<>();

    public ConstBoundaries(Engine e, ConstellationDb db, boolean isBoundEnabled)
    {
        super(e);
        mType = ObjectType.OTHER;
        mPaint.setColor(sColor);
        double[] azEle;
        double[] azEleFirst;
        boolean isVisible;
        for (ConstellationDb.Constellation constellation : db.get())
        {
            ArrayList<double[]> boundLine = new ArrayList<>();
            isVisible = false;
            azEleFirst = null;
            for (Double[] raDec : db.getBoundary(constellation.mName))
            {
                azEle = mEngine.equatorial2horizontal(raDec[0], raDec[1]);
                boundLine.add(azEle);
                if (azEleFirst == null)
                {
                    azEleFirst = azEle;
                }
                if (azEle[1] > 0)
                {
                    isVisible = true;
                }
            }
            if (azEleFirst != null)
            {
                boundLine.add(azEleFirst);
            }
            if (isVisible && isBoundEnabled)
            {
                mLines.add(boundLine);
            }
            mVisibility.put(constellation.mName, isVisible);
        }
    }

    public boolean isVisible(String name)
    {
        Boolean vis = mVisibility.get(name);
        return vis != null && vis;
    }
}
