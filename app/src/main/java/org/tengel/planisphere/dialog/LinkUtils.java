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

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.Layout;
import android.text.Spannable;
import android.text.method.LinkMovementMethod;
import android.text.style.URLSpan;
import android.view.MotionEvent;
import android.widget.TextView;
import android.widget.Toast;
import org.tengel.planisphere.R;

public final class LinkUtils
{
    private LinkUtils()
    {
    }

    public static void openExternalUri(Context context, String url)
    {
        if (context == null || url == null || url.trim().isEmpty())
        {
            return;
        }
        try
        {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            context.startActivity(intent);
        }
        catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e)
        {
            // Retry without CATEGORY_BROWSABLE for non-HTTP URIs such as geo:
            try
            {
                Intent fallback = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
                context.startActivity(fallback);
            }
            catch (ActivityNotFoundException | SecurityException | IllegalArgumentException ex)
            {
                Toast.makeText(context, R.string.error_open_link_failed, Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static final class SafeLinkMovementMethod extends LinkMovementMethod
    {
        private static SafeLinkMovementMethod sInstance;

        public static SafeLinkMovementMethod getInstance()
        {
            if (sInstance == null)
            {
                sInstance = new SafeLinkMovementMethod();
            }
            return sInstance;
        }

        @Override
        public boolean onTouchEvent(TextView widget, Spannable buffer, MotionEvent event)
        {
            if (event.getAction() == MotionEvent.ACTION_UP)
            {
                int x = (int) event.getX() - widget.getTotalPaddingLeft() + widget.getScrollX();
                int y = (int) event.getY() - widget.getTotalPaddingTop() + widget.getScrollY();
                Layout layout = widget.getLayout();
                if (layout != null && y >= 0 && y <= layout.getHeight())
                {
                    int line = layout.getLineForVertical(y);
                    int off = layout.getOffsetForHorizontal(line, x);
                    URLSpan[] links = buffer.getSpans(off, off, URLSpan.class);
                    if (links != null && links.length > 0)
                    {
                        openExternalUri(widget.getContext(), links[0].getURL());
                        return true;
                    }
                }
            }
            return super.onTouchEvent(widget, buffer, event);
        }
    }
}
