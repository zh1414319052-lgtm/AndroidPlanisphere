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
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Miniature Prussian-blue circular astronomical specimen glyph used across
 * SearchDialog (D01), TonightDialog (D02), and ObjectDetailsDialog (D03).
 */
public class SpecimenGlyphView extends View
{
    public enum Kind { STAR, PLANET, RINGED_PLANET, SUN, MOON, MESSIER, CONSTELLATION }

    private Kind mKind = Kind.STAR;
    private int mTintColor = 0xFFFFD88A;
    private boolean mDrawDisk = true;

    private final Paint mBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mStarPath = new Path();
    private final RectF mOval = new RectF();

    public SpecimenGlyphView(Context context)
    {
        super(context);
        mStrokePaint.setStyle(Paint.Style.STROKE);
        mFillPaint.setStyle(Paint.Style.FILL);
    }

    public void configure(Kind kind, int tintColor, boolean drawDisk)
    {
        mKind = kind != null ? kind : Kind.STAR;
        mTintColor = tintColor;
        mDrawDisk = drawDisk;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) * 0.46f;
        if (r <= 1f)
        {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;

        if (mDrawDisk)
        {
            int diskBg = AtlasTheme.color(getContext(), R.attr.atlasPlateBg);
            int rimColor = AtlasTheme.color(getContext(), R.attr.atlasGold);
            mBgPaint.setColor(diskBg);
            canvas.drawCircle(cx, cy, r, mBgPaint);
            mStrokePaint.setColor(rimColor);
            mStrokePaint.setAlpha(110);
            mStrokePaint.setStrokeWidth(Math.max(1f, r * 0.06f));
            canvas.drawCircle(cx, cy, r - mStrokePaint.getStrokeWidth() * 0.5f, mStrokePaint);
        }

        mFillPaint.setColor(mTintColor);
        mStrokePaint.setColor(mTintColor);
        mStrokePaint.setAlpha(220);

        switch (mKind)
        {
            case SUN:
                drawGlowingStarburst(canvas, cx, cy, r * 0.68f, 8);
                break;
            case STAR:
                drawGlowingStarburst(canvas, cx, cy, r * 0.62f, 4);
                break;
            case MOON:
                mFillPaint.setColor(mTintColor);
                canvas.drawCircle(cx, cy, r * 0.46f, mFillPaint);
                Paint cutout = new Paint(Paint.ANTI_ALIAS_FLAG);
                cutout.setColor(mDrawDisk
                        ? AtlasTheme.color(getContext(), R.attr.atlasPlateBg)
                        : AtlasTheme.color(getContext(), R.attr.atlasSurfaceCard));
                canvas.drawCircle(cx + r * 0.22f, cy - r * 0.08f, r * 0.40f, cutout);
                break;
            case RINGED_PLANET:
                canvas.drawCircle(cx, cy, r * 0.34f, mFillPaint);
                canvas.save();
                canvas.rotate(-22f, cx, cy);
                mStrokePaint.setStrokeWidth(Math.max(1.5f, r * 0.10f));
                mOval.set(cx - r * 0.68f, cy - r * 0.20f, cx + r * 0.68f, cy + r * 0.20f);
                canvas.drawOval(mOval, mStrokePaint);
                canvas.restore();
                break;
            case PLANET:
                mGlowPaint.setShader(new RadialGradient(cx, cy, r * 0.65f,
                        Color.argb(90, Color.red(mTintColor), Color.green(mTintColor), Color.blue(mTintColor)),
                        Color.TRANSPARENT, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, cy, r * 0.65f, mGlowPaint);
                canvas.drawCircle(cx, cy, r * 0.40f, mFillPaint);
                break;
            case MESSIER:
                canvas.save();
                canvas.rotate(-28f, cx, cy);
                mStrokePaint.setStrokeWidth(Math.max(1.3f, r * 0.08f));
                mOval.set(cx - r * 0.56f, cy - r * 0.24f, cx + r * 0.56f, cy + r * 0.24f);
                canvas.drawOval(mOval, mStrokePaint);
                mOval.set(cx - r * 0.34f, cy - r * 0.14f, cx + r * 0.34f, cy + r * 0.14f);
                mStrokePaint.setAlpha(155);
                canvas.drawOval(mOval, mStrokePaint);
                canvas.drawCircle(cx, cy, r * 0.12f, mFillPaint);
                canvas.restore();
                break;
            case CONSTELLATION:
                float[][] pts = {
                        {cx - r * 0.40f, cy - r * 0.36f},
                        {cx + r * 0.30f, cy - r * 0.30f},
                        {cx - r * 0.06f, cy + r * 0.02f},
                        {cx - r * 0.32f, cy + r * 0.40f},
                        {cx + r * 0.34f, cy + r * 0.34f}
                };
                mStrokePaint.setStrokeWidth(Math.max(1.1f, r * 0.06f));
                mStrokePaint.setAlpha(175);
                canvas.drawLine(pts[0][0], pts[0][1], pts[2][0], pts[2][1], mStrokePaint);
                canvas.drawLine(pts[1][0], pts[1][1], pts[2][0], pts[2][1], mStrokePaint);
                canvas.drawLine(pts[2][0], pts[2][1], pts[3][0], pts[3][1], mStrokePaint);
                canvas.drawLine(pts[2][0], pts[2][1], pts[4][0], pts[4][1], mStrokePaint);
                for (float[] p : pts)
                {
                    canvas.drawCircle(p[0], p[1], r * 0.11f, mFillPaint);
                }
                break;
        }
    }

    private void drawGlowingStarburst(Canvas canvas, float cx, float cy, float radius, int points)
    {
        mGlowPaint.setShader(new RadialGradient(cx, cy, radius * 1.15f,
                Color.argb(120, Color.red(mTintColor), Color.green(mTintColor), Color.blue(mTintColor)),
                Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius * 1.15f, mGlowPaint);

        mStarPath.reset();
        float inner = radius * 0.24f;
        int total = points * 2;
        for (int i = 0; i < total; ++i)
        {
            double angle = (Math.PI * i / points) - (Math.PI / 2.0);
            float dist = (i % 2 == 0) ? radius : inner;
            float px = (float) (cx + Math.cos(angle) * dist);
            float py = (float) (cy + Math.sin(angle) * dist);
            if (i == 0) mStarPath.moveTo(px, py);
            else mStarPath.lineTo(px, py);
        }
        mStarPath.close();
        canvas.drawPath(mStarPath, mFillPaint);
    }
}
