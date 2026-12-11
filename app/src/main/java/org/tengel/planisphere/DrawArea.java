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

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import java.util.Vector;
import androidx.core.math.MathUtils;

/**
 * Vintage Celestial Atlas sky chart view: renders the circular Prussian-blue
 * lithograph sky plate, engraved 360-degree graduated bezel with serif cardinal
 * markers, floating heading capsule, animated camera locate/reset, and tactile
 * pinch-zoom + two-finger rotation gestures.
 */
public class DrawArea extends View
{
    public static int sHighlightColor = 0xFFC25438;
    public static int sPanelBgColor = 0xFFFAF6ED;
    public static int sPageBgColor = 0xFFF4EFE4;
    public static int sPlateBgColor = 0xFF162A45;
    public static int sPlateBgCenterColor = 0xFF1E385A;
    public static int sBezelBgColor = 0xFFEDE5D5;
    public static int sBezelStrokeColor = 0xFFB8AC96;
    public static int sBezelTextColor = 0xFF3A332A;
    public static int sInkPrimaryColor = 0xFF23201B;
    public static int sHairlineColor = 0xFFD5CBB8;

    private Vector<ChartObject> mObjects;
    private int mSize;
    private ScaleGestureDetector mScaleDetector;
    private GestureDetector mGestureDetector;
    private double mScaleFactor = 1.0;
    private double mScrollOffsetX = 0;
    private double mScrollOffsetY = 0;
    private MainActivity mMainActivity;
    private double mScrollMin = 0;
    private double mScrollMax = 0;
    private int mContentWidth = 0;
    private int mContentHeight = 0;
    private int mSafeInsetLeft = 0;
    private int mSafeInsetTop = 0;
    private int mSafeInsetRight = 0;
    private int mSafeInsetBottom = 0;
    private Settings mSettings;
    private int mRotate = 0;
    private boolean mCompassActive = false;

    // Two-finger rotation state
    private boolean mTwoFingerActive = false;
    private boolean mRotationEngaged = false;
    private double mLastPointerAngleDeg = 0.0;
    private double mAccumulatedRotationDeg = 0.0;
    private double mStartRotateDeg = 0.0;
    private boolean mIsActivelyRotating = false;

    // Search/Tonight highlight reticle
    private boolean mHasHighlight = false;
    private double mHighlightAz = 0.0;
    private double mHighlightEle = 0.0;
    private String mHighlightLabel = null;
    private boolean mPendingCenterOnHighlight = false;
    private float mReticlePulse = 0f;
    private ValueAnimator mCameraAnimator;
    private ValueAnimator mReticlePulseAnimator;

    // Cached paints & geometry
    private final Paint mPlateFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBezelFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBezelStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBezelTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBezelDegreePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mCardinalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHighlightHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHighlightTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHighlightTextBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBadgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBadgeStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBadgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mBadgeRect = new RectF();
    private final Path mDiskClipPath = new Path();

    private float mCachedGradCx = Float.NaN;
    private float mCachedGradCy = Float.NaN;
    private float mCachedGradR = Float.NaN;
    private int mCachedGradInner = 0;
    private int mCachedGradOuter = 0;

    private static final double SCALE_FACTOR_MAX = 100.0;
    private static final double ROTATION_DEADZONE_DEG = 6.0;

    public DrawArea(Context context)
    {
        super(context);
        init();
    }

    public DrawArea(Context context, AttributeSet attrs)
    {
        super(context, attrs);
        init();
    }

    public DrawArea(Context context, AttributeSet attrs, int defStyle)
    {
        super(context, attrs, defStyle);
        init();
    }

    private void init()
    {
        mScaleDetector = new ScaleGestureDetector(getContext(), new ScaleListener());
        mGestureDetector = new GestureDetector(getContext(), new GestureListener());

        float density = getResources().getDisplayMetrics().density;
        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        mPlateFillPaint.setStyle(Paint.Style.FILL);
        mBezelFillPaint.setStyle(Paint.Style.STROKE);
        mBezelStrokePaint.setStyle(Paint.Style.STROKE);
        mBezelTickPaint.setStyle(Paint.Style.STROKE);

        mBezelDegreePaint.setTextAlign(Paint.Align.CENTER);
        mBezelDegreePaint.setTextSize(9.5f * scaledDensity);
        mBezelDegreePaint.setTypeface(Typeface.SANS_SERIF);

        mCardinalPaint.setTextAlign(Paint.Align.CENTER);
        mCardinalPaint.setTextSize(13.5f * scaledDensity);
        mCardinalPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));

        mHighlightPaint.setStyle(Paint.Style.STROKE);
        mHighlightPaint.setStrokeWidth(1.8f * density);
        mHighlightHaloPaint.setStyle(Paint.Style.STROKE);
        mHighlightHaloPaint.setStrokeWidth(1.2f * density);
        mHighlightTextPaint.setTextAlign(Paint.Align.LEFT);
        mHighlightTextPaint.setTextSize(12f * scaledDensity);
        mHighlightTextPaint.setFakeBoldText(true);
        mHighlightTextBgPaint.setStyle(Paint.Style.FILL);

        mBadgeBgPaint.setStyle(Paint.Style.FILL);
        mBadgeStrokePaint.setStyle(Paint.Style.STROKE);
        mBadgeStrokePaint.setStrokeWidth(1.0f * density);
        mBadgeTextPaint.setTextAlign(Paint.Align.CENTER);
        mBadgeTextPaint.setTextSize(12.5f * scaledDensity);
        mBadgeTextPaint.setTypeface(Typeface.SANS_SERIF);
    }

    public void setSafeInsets(int left, int top, int right, int bottom)
    {
        if (mSafeInsetLeft != left || mSafeInsetTop != top
                || mSafeInsetRight != right || mSafeInsetBottom != bottom)
        {
            mSafeInsetLeft = left;
            mSafeInsetTop = top;
            mSafeInsetRight = right;
            mSafeInsetBottom = bottom;
            invalidate();
        }
    }

    public int getSafeInsetLeft()
    {
        return mSafeInsetLeft;
    }

    public int getSafeInsetTop()
    {
        return mSafeInsetTop;
    }

    public int getSafeInsetRight()
    {
        return mSafeInsetRight;
    }

    public int getSafeInsetBottom()
    {
        return mSafeInsetBottom;
    }

    public int getRotationDegrees()
    {
        return mRotate;
    }

    public void setCompassActive(boolean active)
    {
        if (mCompassActive != active)
        {
            mCompassActive = active;
            invalidate();
        }
    }

    public void setLiveRotation(int viewDirectionDeg)
    {
        mRotate = Settings.normalizeViewDirection(viewDirectionDeg);
        invalidate();
    }

    public void syncRotationFromSettings()
    {
        if (mSettings != null)
        {
            mRotate = mSettings.getViewDirection();
            invalidate();
        }
    }

    public void focusOnTarget(double azimuth, double elevation, String label)
    {
        mHasHighlight = true;
        mHighlightAz = azimuth;
        mHighlightEle = elevation;
        mHighlightLabel = label;
        startReticlePulse();

        double targetScale = MathUtils.clamp(Math.max(mScaleFactor, 2.5), 1.0, SCALE_FACTOR_MAX);
        if (mSize <= 1 || AtlasTheme.isReducedMotion(getContext()))
        {
            mScaleFactor = targetScale;
            mPendingCenterOnHighlight = true;
            invalidate();
            return;
        }

        double hpixel = (mSize * targetScale) / 2.0 / 90.0;
        double azimuthRad = Math.toRadians(mHighlightAz + mRotate);
        double targetOffX = Math.sin(azimuthRad) * (90.0 - mHighlightEle) * hpixel;
        double targetOffY = Math.cos(azimuthRad) * (90.0 - mHighlightEle) * hpixel;
        double maxScroll = (mSize / 2.0) * targetScale;
        targetOffX = MathUtils.clamp(targetOffX, -maxScroll, maxScroll);
        targetOffY = MathUtils.clamp(targetOffY, -maxScroll, maxScroll);
        animateCameraTo(targetScale, targetOffX, targetOffY, 380);
    }

    public void clearHighlight()
    {
        stopReticlePulse();
        if (mHasHighlight)
        {
            mHasHighlight = false;
            mHighlightLabel = null;
            mPendingCenterOnHighlight = false;
            invalidate();
        }
    }

    private void animateCameraTo(double targetScale, double targetX, double targetY, long durationMs)
    {
        cancelCameraAnimation();
        if (AtlasTheme.isReducedMotion(getContext()))
        {
            mScaleFactor = targetScale;
            mScrollOffsetX = targetX;
            mScrollOffsetY = targetY;
            updateScrollBounds();
            invalidate();
            return;
        }
        final double startScale = mScaleFactor;
        final double startX = mScrollOffsetX;
        final double startY = mScrollOffsetY;
        mCameraAnimator = ValueAnimator.ofFloat(0f, 1f);
        mCameraAnimator.setDuration(durationMs);
        mCameraAnimator.setInterpolator(new DecelerateInterpolator(2.0f));
        mCameraAnimator.addUpdateListener(anim -> {
            float t = (float) anim.getAnimatedValue();
            mScaleFactor = startScale + (targetScale - startScale) * t;
            mScrollOffsetX = startX + (targetX - startX) * t;
            mScrollOffsetY = startY + (targetY - startY) * t;
            updateScrollBounds();
            invalidate();
        });
        mCameraAnimator.start();
    }

    private void cancelCameraAnimation()
    {
        if (mCameraAnimator != null)
        {
            mCameraAnimator.cancel();
            mCameraAnimator = null;
        }
    }

    private void startReticlePulse()
    {
        stopReticlePulse();
        if (AtlasTheme.isReducedMotion(getContext()))
        {
            mReticlePulse = 0f;
            return;
        }
        mReticlePulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        mReticlePulseAnimator.setDuration(1800);
        mReticlePulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        mReticlePulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        mReticlePulseAnimator.addUpdateListener(anim -> {
            mReticlePulse = (float) anim.getAnimatedValue();
            invalidate();
        });
        mReticlePulseAnimator.start();
    }

    private void stopReticlePulse()
    {
        if (mReticlePulseAnimator != null)
        {
            mReticlePulseAnimator.cancel();
            mReticlePulseAnimator = null;
        }
        mReticlePulse = 0f;
    }

    @Override
    protected void onDetachedFromWindow()
    {
        super.onDetachedFromWindow();
        cancelCameraAnimation();
        stopReticlePulse();
    }

    private void updateScrollBounds()
    {
        mScrollMin = (mSize / -2.0) * mScaleFactor;
        mScrollMax = (mSize / 2.0) * mScaleFactor;
        mScrollOffsetX = MathUtils.clamp(mScrollOffsetX, mScrollMin, mScrollMax);
        mScrollOffsetY = MathUtils.clamp(mScrollOffsetY, mScrollMin, mScrollMax);
    }

    private float getBezelWidthPx()
    {
        return AtlasTheme.dpf(getContext(), 24f);
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        canvas.drawColor(sPageBgColor);

        mContentWidth = getWidth();
        mContentHeight = getHeight();
        float density = getResources().getDisplayMetrics().density;
        float bezelW = getBezelWidthPx();
        float badgeReserve = 34f * density;
        float sidePad = 14f * density;

        int usableWidth = Math.max(0, mContentWidth - mSafeInsetLeft - mSafeInsetRight
                - Math.round(2f * (bezelW + sidePad)));
        int usableHeight = Math.max(0, mContentHeight - mSafeInsetTop - mSafeInsetBottom
                - Math.round(2f * bezelW + badgeReserve + 14f * density));
        mSize = Math.max(1, Math.min(usableWidth, usableHeight));

        if (mPendingCenterOnHighlight && mHasHighlight)
        {
            double hpixel = (mSize * mScaleFactor) / 2.0 / 90.0;
            double azimuthRad = Math.toRadians(mHighlightAz + mRotate);
            mScrollOffsetX = Math.sin(azimuthRad) * (90.0 - mHighlightEle) * hpixel;
            mScrollOffsetY = Math.cos(azimuthRad) * (90.0 - mHighlightEle) * hpixel;
            mPendingCenterOnHighlight = false;
        }

        updateScrollBounds();

        int[] center = horizontal2area(0, 90);
        int[] south = horizontal2area(0, 0);
        float diskCx = center[0];
        float diskCy = center[1];
        float diskR = (float) Math.hypot(south[0] - diskCx, south[1] - diskCy);

        // 1. Prussian-blue celestial lithograph disk backdrop
        if (diskR > 1f)
        {
            ensurePlateGradient(diskCx, diskCy, diskR);
            canvas.drawCircle(diskCx, diskCy, diskR, mPlateFillPaint);
        }

        // 2. Clipped interior celestial sky chart (keeps stars/grids razor-clean inside plate)
        if (mObjects != null && diskR > 1f)
        {
            canvas.save();
            mDiskClipPath.reset();
            mDiskClipPath.addCircle(diskCx, diskCy, diskR, Path.Direction.CW);
            canvas.clipPath(mDiskClipPath);
            for (ChartObject co : mObjects)
            {
                if (!(co instanceof InfoText) && !(co instanceof Horizon))
                {
                    co.draw(this, canvas);
                }
            }
            canvas.restore();
        }

        // 3. Engraved 360-degree archival bezel ring + serif cardinal markers
        boolean horizonOn = (mSettings == null) || mSettings.isHorizonEnabled();
        if (horizonOn && diskR > 1f)
        {
            drawEngravedBezel(canvas, diskCx, diskCy, diskR, bezelW);
        }

        // 4. Target highlight reticle (drawn above bezel so below-horizon targets stay findable)
        if (mHasHighlight)
        {
            drawHighlightReticle(canvas);
        }

        // 5. Minimal InfoText only when editorial header is hidden (fullscreen viewing)
        if (mObjects != null && mSettings != null && !mSettings.getToolbarIsVisible())
        {
            for (ChartObject co : mObjects)
            {
                if (co instanceof InfoText)
                {
                    co.draw(this, canvas);
                }
            }
        }

        // 6. Floating archival heading capsule cleanly below bottom bezel edge
        drawHeadingCapsule(canvas, diskCx, diskCy, diskR, bezelW);
    }

    private void ensurePlateGradient(float cx, float cy, float r)
    {
        if (Float.isNaN(mCachedGradR)
                || Math.abs(mCachedGradCx - cx) > 0.5f
                || Math.abs(mCachedGradCy - cy) > 0.5f
                || Math.abs(mCachedGradR - r) > 0.5f
                || mCachedGradInner != sPlateBgCenterColor
                || mCachedGradOuter != sPlateBgColor)
        {
            mPlateFillPaint.setShader(new RadialGradient(
                    cx, cy, Math.max(1f, r),
                    sPlateBgCenterColor, sPlateBgColor, Shader.TileMode.CLAMP));
            mCachedGradCx = cx;
            mCachedGradCy = cy;
            mCachedGradR = r;
            mCachedGradInner = sPlateBgCenterColor;
            mCachedGradOuter = sPlateBgColor;
        }
    }

    private void drawEngravedBezel(Canvas canvas, float cx, float cy, float diskR, float bezelW)
    {
        float density = getResources().getDisplayMetrics().density;
        float midR = diskR + bezelW * 0.5f;
        float outerR = diskR + bezelW;

        // Annular archival bezel fill
        mBezelFillPaint.setColor(sBezelBgColor);
        mBezelFillPaint.setStrokeWidth(bezelW);
        canvas.drawCircle(cx, cy, midR, mBezelFillPaint);

        // Engraved concentric hairlines (inner, inner-track, outer-double)
        mBezelStrokePaint.setColor(sBezelStrokeColor);
        mBezelStrokePaint.setStrokeWidth(1.2f * density);
        canvas.drawCircle(cx, cy, diskR, mBezelStrokePaint);
        canvas.drawCircle(cx, cy, outerR, mBezelStrokePaint);
        mBezelStrokePaint.setStrokeWidth(0.75f * density);
        canvas.drawCircle(cx, cy, diskR + 3.2f * density, mBezelStrokePaint);
        canvas.drawCircle(cx, cy, outerR + 3.2f * density, mBezelStrokePaint);

        // 360-degree graduation ticks & sequential numerals rotating live with chart
        // Internal Planisphere convention (looking up at sky, mRotate=0 facing South):
        // az=180 is North (top), az=270 is East (left), az=0 is South (bottom), az=90 is West (right).
        // True sky azimuth from North (0=N, 90=E, 180=S, 270=W) runs counter-clockwise
        // looking up: internalAz = (180 + bearing) % 360.
        mBezelTickPaint.setColor(sBezelStrokeColor);
        mBezelDegreePaint.setColor(sBezelTextColor);
        mCardinalPaint.setColor(sInkPrimaryColor);

        float textMidR = diskR + bezelW * 0.57f;
        float degBaselineOffset = -(mBezelDegreePaint.ascent() + mBezelDegreePaint.descent()) * 0.5f;
        float cardBaselineOffset = -(mCardinalPaint.ascent() + mCardinalPaint.descent()) * 0.5f;

        for (int bearing = 0; bearing < 360; bearing += 2)
        {
            double screenAngleRad = Math.toRadians(bezelScreenAngleDeg(bearing, mRotate));
            float sinA = (float) Math.sin(screenAngleRad);
            float cosA = (float) Math.cos(screenAngleRad);

            boolean isCardinal = (bearing % 90 == 0);
            boolean isMajor = (bearing % 10 == 0);
            boolean isMid = (bearing % 5 == 0);

            float tickInner = diskR;
            float tickLen = isMajor ? (5.2f * density) : (isMid ? (3.6f * density) : (2.2f * density));
            mBezelTickPaint.setStrokeWidth(isMajor ? (1.0f * density) : (0.65f * density));
            mBezelTickPaint.setAlpha(isMajor ? 220 : 150);

            canvas.drawLine(
                    cx + sinA * tickInner, cy + cosA * tickInner,
                    cx + sinA * (tickInner + tickLen), cy + cosA * (tickInner + tickLen),
                    mBezelTickPaint);

            if (isCardinal)
            {
                String label;
                if (bearing == 0) label = getContext().getString(R.string.direction_n);
                else if (bearing == 90) label = getContext().getString(R.string.direction_e);
                else if (bearing == 180) label = getContext().getString(R.string.direction_s);
                else label = getContext().getString(R.string.direction_w);

                float lx = cx + sinA * textMidR;
                float ly = cy + cosA * textMidR + cardBaselineOffset;
                canvas.drawText(label, lx, ly, mCardinalPaint);
            }
            else if (isMajor && diskR >= 90f * density)
            {
                float lx = cx + sinA * textMidR;
                float ly = cy + cosA * textMidR;
                // Keep degree labels tangentially aligned and upright-readable
                float tangentDeg = (float) Math.toDegrees(Math.atan2(sinA, -cosA));
                if (tangentDeg > 90f) tangentDeg -= 180f;
                if (tangentDeg < -90f) tangentDeg += 180f;
                canvas.save();
                canvas.translate(lx, ly);
                canvas.rotate(tangentDeg);
                canvas.drawText(String.valueOf(bearing), 0f, degBaselineOffset, mBezelDegreePaint);
                canvas.restore();
            }
        }
    }

    private void drawHighlightReticle(Canvas canvas)
    {
        int[] pxy = horizontal2area(mHighlightAz, mHighlightEle);
        float density = getResources().getDisplayMetrics().density;
        float pulseExpand = mReticlePulse * 3.5f * density;
        float rOuter = 14f * density;
        float rInner = 7f * density;
        float gap = 5f * density;

        mHighlightPaint.setColor(sHighlightColor);
        mHighlightHaloPaint.setColor(sHighlightColor);
        mHighlightHaloPaint.setAlpha(Math.round(140 * (1f - mReticlePulse * 0.65f)));

        // Subtle animated outer ring breath (M02)
        canvas.drawCircle(pxy[0], pxy[1], rOuter + pulseExpand, mHighlightHaloPaint);
        canvas.drawCircle(pxy[0], pxy[1], rOuter * 0.72f, mHighlightPaint);
        canvas.drawLine(pxy[0] - rOuter - gap, pxy[1], pxy[0] - rInner, pxy[1], mHighlightPaint);
        canvas.drawLine(pxy[0] + rInner, pxy[1], pxy[0] + rOuter + gap, pxy[1], mHighlightPaint);
        canvas.drawLine(pxy[0], pxy[1] - rOuter - gap, pxy[0], pxy[1] - rInner, mHighlightPaint);
        canvas.drawLine(pxy[0], pxy[1] + rInner, pxy[0], pxy[1] + rOuter + gap, mHighlightPaint);

        if (mHighlightLabel != null && !mHighlightLabel.isEmpty())
        {
            float padH = 9f * density;
            float padV = 4f * density;
            float textW = mHighlightTextPaint.measureText(mHighlightLabel);
            float textH = mHighlightTextPaint.descent() - mHighlightTextPaint.ascent();
            float badgeW = textW + 2 * padH;
            float badgeH = textH + 2 * padV;
            float bx = pxy[0] - badgeW * 0.5f;
            bx = Math.max(8f * density, Math.min(bx, mContentWidth - badgeW - 8f * density));
            // Place callout cleanly above the reticle so it never overlaps the object's own right-side chart label
            float by = pxy[1] - rOuter - 10f * density - badgeH;
            if (by < mSafeInsetTop + 6f * density)
            {
                by = pxy[1] + rOuter + 10f * density;
            }
            mBadgeRect.set(bx, by, bx + badgeW, by + badgeH);
            mHighlightTextBgPaint.setColor(sPlateBgColor);
            mHighlightTextBgPaint.setAlpha(238);
            canvas.drawRoundRect(mBadgeRect, badgeH * 0.5f, badgeH * 0.5f, mHighlightTextBgPaint);
            mBadgeStrokePaint.setColor(sHighlightColor);
            mBadgeStrokePaint.setStrokeWidth(1.0f * density);
            canvas.drawRoundRect(mBadgeRect, badgeH * 0.5f, badgeH * 0.5f, mBadgeStrokePaint);
            mHighlightTextPaint.setColor(0xFFF3C677);
            if (sHighlightColor == 0xFFFF5252)
            {
                mHighlightTextPaint.setColor(sHighlightColor);
            }
            float baseline = mBadgeRect.centerY() - ((mHighlightTextPaint.ascent() + mHighlightTextPaint.descent()) * 0.5f);
            canvas.drawText(mHighlightLabel, bx + padH, baseline, mHighlightTextPaint);
        }
    }

    /**
     * Maps compass sky bearing (0=N, 90=E, 180=S, 270=W) into Planisphere's screen angle
     * (where sin/cos maps 180=top, 270=left, 0=bottom, 90=right) with current view rotation.
     */
    static int bezelScreenAngleDeg(int compassBearingDeg, int viewRotateDeg)
    {
        return ((180 + compassBearingDeg + viewRotateDeg) % 360 + 360) % 360;
    }

    private void drawHeadingCapsule(Canvas canvas, float diskCx, float diskCy, float diskR, float bezelW)
    {
        float density = getResources().getDisplayMetrics().density;
        int compassAz = (180 - mRotate + 360) % 360;
        String cardinal = cardinalForViewDirection(mRotate);
        String text = getContext().getString(R.string.heading_badge, compassAz, cardinal);
        float textW = mBadgeTextPaint.measureText(text);
        float padH = 14f * density;
        float padV = 6f * density;
        float height = (mBadgeTextPaint.descent() - mBadgeTextPaint.ascent()) + (2 * padV);

        float cx = (float) getChartCenterX();
        float idealTop = diskCy + diskR + bezelW + 8f * density;
        float maxBottom = mContentHeight - mSafeInsetBottom - 6f * density;
        float top = Math.min(idealTop, maxBottom - height);
        top = Math.max(mSafeInsetTop + 4f * density, top);

        mBadgeRect.set(cx - textW / 2f - padH, top, cx + textW / 2f + padH, top + height);

        boolean emphasized = mIsActivelyRotating || mCompassActive;
        mBadgeBgPaint.setColor(sPanelBgColor);
        mBadgeBgPaint.setAlpha(245);
        mBadgeStrokePaint.setColor(emphasized ? sHighlightColor : sHairlineColor);
        mBadgeStrokePaint.setStrokeWidth((emphasized ? 1.4f : 1.0f) * density);
        mBadgeTextPaint.setColor(emphasized ? sHighlightColor : sInkPrimaryColor);

        float radius = height * 0.5f;
        canvas.drawRoundRect(mBadgeRect, radius, radius, mBadgeBgPaint);
        canvas.drawRoundRect(mBadgeRect, radius, radius, mBadgeStrokePaint);
        float textBaseline = mBadgeRect.centerY() - ((mBadgeTextPaint.ascent() + mBadgeTextPaint.descent()) * 0.5f);
        canvas.drawText(text, cx, textBaseline, mBadgeTextPaint);
    }

    private String cardinalForViewDirection(int dir)
    {
        int d = Settings.normalizeViewDirection(dir);
        Context ctx = getContext();
        // 0=S, 90=E, 180=N, 270=W
        if (d < 23 || d >= 338) return ctx.getString(R.string.direction_s);
        if (d < 68) return ctx.getString(R.string.direction_se);
        if (d < 113) return ctx.getString(R.string.direction_e);
        if (d < 158) return ctx.getString(R.string.direction_ne);
        if (d < 203) return ctx.getString(R.string.direction_n);
        if (d < 248) return ctx.getString(R.string.direction_nw);
        if (d < 293) return ctx.getString(R.string.direction_w);
        return ctx.getString(R.string.direction_sw);
    }

    public void setObjects(Vector<ChartObject> objects)
    {
        mObjects = objects;
        invalidate();
    }

    private double getChartCenterX()
    {
        return mSafeInsetLeft + ((mContentWidth - mSafeInsetLeft - mSafeInsetRight) / 2.0);
    }

    private double getChartCenterY()
    {
        float density = getResources().getDisplayMetrics().density;
        float badgeShift = 14f * density;
        return mSafeInsetTop + ((mContentHeight - mSafeInsetTop - mSafeInsetBottom) / 2.0) - badgeShift;
    }

    /**
     * Convert horizontal coordinates to paint area.
     * Returns (x, y).
     */
    public int[] horizontal2area(double azimuth, double elevation)
    {
        double hpixel = (mSize * mScaleFactor) / 2.0 / 90.0;
        double azimuthRad = Math.toRadians(azimuth + mRotate);
        double xoff = Math.sin(azimuthRad) * (90 - elevation) * hpixel;
        double yoff = Math.cos(azimuthRad) * (90 - elevation) * hpixel;
        int x = (int) (getChartCenterX() + xoff - mScrollOffsetX);
        int y = (int) (getChartCenterY() + yoff - mScrollOffsetY);
        return new int[]{x, y};
    }

    public int[] horizontal2area(double[] azEle)
    {
        return horizontal2area(azEle[0], azEle[1]);
    }

    /**
     * Convert paint area coordinates to horizontal coordinates.
     * Returns (azimuth, elevation) in degrees, accounting for current view rotation.
     */
    public double[] area2horizontal(float x, float y)
    {
        double hpixel = (mSize * mScaleFactor) / 2.0 / 90.0;
        if (hpixel <= 0.0)
        {
            return new double[]{0.0, 90.0};
        }
        double xoff = x - getChartCenterX() + mScrollOffsetX;
        double yoff = y - getChartCenterY() + mScrollOffsetY;
        double hy = Math.hypot(xoff, yoff);
        if (hy == 0.0)
        {
            return new double[]{0.0, 90.0};
        }
        double azRotated = Math.toDegrees(Math.atan2(xoff, yoff));
        double az = ((azRotated - mRotate) % 360.0 + 360.0) % 360.0;
        double ele = 90.0 - (hy / hpixel);
        return new double[]{az, ele};
    }

    public int size()
    {
        return mSize;
    }

    public void setMainActivity(MainActivity m, Settings s)
    {
        mMainActivity = m;
        mSettings = s;
        if (mSettings != null)
        {
            mRotate = mSettings.getViewDirection();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev)
    {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN)
        {
            cancelCameraAnimation();
        }
        handleTwoFingerRotation(ev);
        boolean result = mScaleDetector.onTouchEvent(ev);
        result = mGestureDetector.onTouchEvent(ev) || result;
        return result || super.onTouchEvent(ev);
    }

    private void handleTwoFingerRotation(MotionEvent ev)
    {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_POINTER_DOWN && ev.getPointerCount() == 2)
        {
            mTwoFingerActive = true;
            mRotationEngaged = false;
            mAccumulatedRotationDeg = 0.0;
            mStartRotateDeg = mRotate;
            mLastPointerAngleDeg = computePointerAngleDeg(ev);
        }
        else if (action == MotionEvent.ACTION_MOVE && mTwoFingerActive && ev.getPointerCount() >= 2)
        {
            double angle = computePointerAngleDeg(ev);
            double delta = angle - mLastPointerAngleDeg;
            if (delta > 180.0) delta -= 360.0;
            if (delta < -180.0) delta += 360.0;
            mLastPointerAngleDeg = angle;
            mAccumulatedRotationDeg += delta;
            if (!mRotationEngaged && Math.abs(mAccumulatedRotationDeg) >= ROTATION_DEADZONE_DEG)
            {
                mRotationEngaged = true;
                mIsActivelyRotating = true;
                if (mMainActivity != null)
                {
                    mMainActivity.onUserManualRotateStarted();
                }
            }
            if (mRotationEngaged)
            {
                mRotate = Settings.normalizeViewDirection(
                        (int) Math.round(mStartRotateDeg - mAccumulatedRotationDeg));
                invalidate();
            }
        }
        else if (action == MotionEvent.ACTION_POINTER_UP
                || action == MotionEvent.ACTION_UP
                || action == MotionEvent.ACTION_CANCEL)
        {
            if (mTwoFingerActive && ev.getPointerCount() <= 2)
            {
                if (mRotationEngaged && mSettings != null)
                {
                    mSettings.setViewDirection(mRotate);
                }
                mTwoFingerActive = false;
                mRotationEngaged = false;
                mIsActivelyRotating = false;
                invalidate();
            }
        }
    }

    private static double computePointerAngleDeg(MotionEvent ev)
    {
        double dx = ev.getX(1) - ev.getX(0);
        double dy = ev.getY(1) - ev.getY(0);
        return Math.toDegrees(Math.atan2(dy, dx));
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener
    {
        @Override
        public boolean onScale(ScaleGestureDetector detector)
        {
            double oldScale = mScaleFactor;
            double factor = detector.getScaleFactor();
            if (Double.isNaN(factor) || Double.isInfinite(factor) || factor <= 0.0)
            {
                return false;
            }
            double newScale = MathUtils.clamp(oldScale * factor, 1.0, SCALE_FACTOR_MAX);
            double appliedRatio = newScale / oldScale;
            mScaleFactor = newScale;

            double dx = detector.getFocusX() - getChartCenterX();
            double dy = detector.getFocusY() - getChartCenterY();
            mScrollOffsetX = (mScrollOffsetX + dx) * appliedRatio - dx;
            mScrollOffsetY = (mScrollOffsetY + dy) * appliedRatio - dy;
            updateScrollBounds();
            invalidate();
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener
    {
        @Override
        public boolean onSingleTapConfirmed(MotionEvent e)
        {
            Settings.instance().toggleToolbarIsVisible();
            if (mMainActivity != null)
            {
                mMainActivity.syncHeaderVisibility(true);
            }
            return super.onSingleTapConfirmed(e);
        }

        @Override
        public void onLongPress(MotionEvent e)
        {
            if (mMainActivity != null)
            {
                mMainActivity.showNearbyObjects(e.getX(), e.getY());
            }
        }

        @Override
        public boolean onDoubleTap(MotionEvent e)
        {
            clearHighlight();
            animateCameraTo(1.0, 0.0, 0.0, 280);
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2,
                                float distanceX, float distanceY)
        {
            if (mRotationEngaged)
            {
                return true;
            }
            mScrollOffsetX = MathUtils.clamp(mScrollOffsetX + distanceX,
                                             mScrollMin, mScrollMax);
            mScrollOffsetY = MathUtils.clamp(mScrollOffsetY + distanceY,
                                             mScrollMin, mScrollMax);
            invalidate();
            return true;
        }
    }
}
