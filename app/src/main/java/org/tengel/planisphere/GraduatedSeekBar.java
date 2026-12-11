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
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import androidx.appcompat.widget.AppCompatSeekBar;

/**
 * Vintage Celestial Atlas graduated instrument slider with fine vertical tick marks,
 * terracotta active fill, and tactile circular knob.
 */
public class GraduatedSeekBar extends AppCompatSeekBar
{
    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mThumbRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int mTickCount = 24;
    private int mMajorStep = 6;
    private boolean mCenterAnchor = false;

    public GraduatedSeekBar(Context context)
    {
        super(context);
        init();
    }

    public GraduatedSeekBar(Context context, AttributeSet attrs)
    {
        super(context, attrs);
        init();
    }

    public GraduatedSeekBar(Context context, AttributeSet attrs, int defStyleAttr)
    {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init()
    {
        // Hide stock Android track/thumb so our calibrated atlas scale renders cleanly
        setBackground(null);
        setProgressDrawable(null);
        setThumb(null);
        setSplitTrack(false);

        int padH = AtlasTheme.dp(getContext(), 12);
        int padV = AtlasTheme.dp(getContext(), 8);
        setPadding(padH, padV, padH, padV);
        setMinimumHeight(AtlasTheme.dp(getContext(), 36));
        refreshPalette();
    }

    public void configureScale(int tickCount, int majorStep, boolean centerAnchor)
    {
        mTickCount = Math.max(4, tickCount);
        mMajorStep = Math.max(1, majorStep);
        mCenterAnchor = centerAnchor;
        invalidate();
    }

    public void refreshPalette()
    {
        Context ctx = getContext();
        int hairline = AtlasTheme.color(ctx, R.attr.atlasHairline);
        int accent = AtlasTheme.color(ctx, R.attr.atlasAccent);
        int cardBg = AtlasTheme.color(ctx, R.attr.atlasSurfaceCard);

        mTrackPaint.setColor(hairline);
        mTrackPaint.setStrokeWidth(AtlasTheme.dpf(ctx, 2.0f));
        mTrackPaint.setStrokeCap(Paint.Cap.ROUND);

        mActivePaint.setColor(accent);
        mActivePaint.setStrokeWidth(AtlasTheme.dpf(ctx, 2.5f));
        mActivePaint.setStrokeCap(Paint.Cap.ROUND);

        mTickPaint.setColor(hairline);
        mTickPaint.setStrokeWidth(AtlasTheme.dpf(ctx, 1.1f));
        mTickPaint.setStrokeCap(Paint.Cap.ROUND);

        mThumbPaint.setColor(accent);
        mThumbPaint.setStyle(Paint.Style.FILL);

        mThumbRingPaint.setColor(cardBg);
        mThumbRingPaint.setStyle(Paint.Style.STROKE);
        mThumbRingPaint.setStrokeWidth(AtlasTheme.dpf(ctx, 1.5f));
        invalidate();
    }

    @Override
    protected synchronized void onDraw(Canvas canvas)
    {
        int w = getWidth();
        int h = getHeight();
        float left = getPaddingLeft();
        float right = w - getPaddingRight();
        if (right <= left)
        {
            return;
        }
        float cy = h / 2f;
        float span = right - left;
        int max = Math.max(1, getMax());
        float fraction = Math.max(0f, Math.min(1f, getProgress() / (float) max));
        float thumbX = left + span * fraction;

        float minorHalf = AtlasTheme.dpf(getContext(), 3.2f);
        float majorHalf = AtlasTheme.dpf(getContext(), 5.8f);
        int accent = AtlasTheme.color(getContext(), R.attr.atlasAccent);
        int hairline = AtlasTheme.color(getContext(), R.attr.atlasHairline);

        // Draw vertical instrument graduation ticks
        for (int i = 0; i <= mTickCount; ++i)
        {
            float tx = left + (span * i / (float) mTickCount);
            boolean isMajor = (i % mMajorStep == 0) || (i == mTickCount);
            float half = isMajor ? majorHalf : minorHalf;
            boolean inActive = mCenterAnchor
                    ? (tx >= Math.min(left + span * 0.5f, thumbX) && tx <= Math.max(left + span * 0.5f, thumbX))
                    : (tx <= thumbX);
            mTickPaint.setColor(inActive ? accent : hairline);
            mTickPaint.setAlpha(inActive ? 170 : 210);
            canvas.drawLine(tx, cy - half, tx, cy + half, mTickPaint);
        }

        // Base hairline track
        canvas.drawLine(left, cy, right, cy, mTrackPaint);

        // Active terracotta track
        if (mCenterAnchor)
        {
            float midX = left + span * 0.5f;
            canvas.drawLine(Math.min(midX, thumbX), cy, Math.max(midX, thumbX), cy, mActivePaint);
        }
        else
        {
            canvas.drawLine(left, cy, thumbX, cy, mActivePaint);
        }

        // Subtle pressed halo
        float thumbR = AtlasTheme.dpf(getContext(), isPressed() ? 8.5f : 7.5f);
        if (isPressed())
        {
            Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
            halo.setColor(Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent)));
            canvas.drawCircle(thumbX, cy, thumbR + AtlasTheme.dpf(getContext(), 5f), halo);
        }

        canvas.drawCircle(thumbX, cy, thumbR, mThumbPaint);
        canvas.drawCircle(thumbX, cy, thumbR, mThumbRingPaint);
    }
}
