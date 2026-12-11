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
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Renders an authentic engraved lunar phase graphic (0..100% illumination, waxing/waning)
 * for the Prussian-blue hero plate in TonightDialog and ObjectDetailsDialog.
 */
public class MoonPhaseView extends View
{
    private double mPhasePercent = 50.0;
    private boolean mIsWaxing = true;
    private int mLitColor = 0xFFF2E8D2;
    private int mDarkColor = 0xFF223754;
    private int mRimColor = 0xFFCFA052;

    private final Paint mDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mCraterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPhasePath = new Path();
    private final RectF mOuterRect = new RectF();
    private final RectF mInnerRect = new RectF();

    public MoonPhaseView(Context context)
    {
        super(context);
        mDarkPaint.setStyle(Paint.Style.FILL);
        mLitPaint.setStyle(Paint.Style.FILL);
        mRimPaint.setStyle(Paint.Style.STROKE);
        mCraterPaint.setStyle(Paint.Style.FILL);
    }

    public void setLunarPhase(double phasePercent, boolean isWaxing, boolean isNightRed)
    {
        mPhasePercent = Math.max(0.0, Math.min(100.0, phasePercent));
        mIsWaxing = isWaxing;
        if (isNightRed)
        {
            mLitColor = 0xFFFF5252;
            mDarkColor = 0xFF28080A;
            mRimColor = 0xFFB71C1C;
        }
        else
        {
            mLitColor = 0xFFF3E9D2;
            mDarkColor = 0xFF213654;
            mRimColor = 0xFFD4B272;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) * 0.44f;
        if (r <= 1f)
        {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;

        mDarkPaint.setColor(mDarkColor);
        mLitPaint.setColor(mLitColor);
        mRimPaint.setColor(mRimColor);
        mRimPaint.setStrokeWidth(Math.max(1.2f, r * 0.06f));
        mRimPaint.setAlpha(155);

        canvas.drawCircle(cx, cy, r, mDarkPaint);

        double k = mPhasePercent / 100.0;
        if (k >= 0.98)
        {
            canvas.drawCircle(cx, cy, r, mLitPaint);
        }
        else if (k > 0.02)
        {
            float rx = (float) (r * Math.abs(1.0 - 2.0 * k));
            mOuterRect.set(cx - r, cy - r, cx + r, cy + r);
            mInnerRect.set(cx - rx, cy - r, cx + rx, cy + r);
            mPhasePath.reset();
            if (mIsWaxing)
            {
                mPhasePath.arcTo(mOuterRect, -90f, 180f, true);
                if (rx < 0.25f)
                {
                    mPhasePath.close();
                }
                else if (k < 0.5)
                {
                    mPhasePath.arcTo(mInnerRect, 90f, -180f, false);
                    mPhasePath.close();
                }
                else
                {
                    mPhasePath.arcTo(mInnerRect, 90f, 180f, false);
                    mPhasePath.close();
                }
            }
            else
            {
                mPhasePath.arcTo(mOuterRect, 90f, 180f, true);
                if (rx < 0.25f)
                {
                    mPhasePath.close();
                }
                else if (k < 0.5)
                {
                    mPhasePath.arcTo(mInnerRect, 270f, -180f, false);
                    mPhasePath.close();
                }
                else
                {
                    mPhasePath.arcTo(mInnerRect, 270f, 180f, false);
                    mPhasePath.close();
                }
            }
            canvas.save();
            canvas.clipPath(mPhasePath);
            canvas.drawCircle(cx, cy, r, mLitPaint);
            // Subtle engraved maria shading inside lit disc
            mCraterPaint.setColor(Color.argb(34, 60, 48, 32));
            canvas.drawCircle(cx - r * 0.22f, cy - r * 0.18f, r * 0.26f, mCraterPaint);
            canvas.drawCircle(cx + r * 0.24f, cy - r * 0.06f, r * 0.22f, mCraterPaint);
            canvas.drawCircle(cx + r * 0.05f, cy + r * 0.26f, r * 0.18f, mCraterPaint);
            canvas.restore();
        }

        canvas.drawCircle(cx, cy, r, mRimPaint);
    }
}
