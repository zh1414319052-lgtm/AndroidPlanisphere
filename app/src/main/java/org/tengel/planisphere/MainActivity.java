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

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import org.tengel.planisphere.dialog.AtlasMenuSheet;
import org.tengel.planisphere.dialog.DisplayOptionsDialog;
import org.tengel.planisphere.dialog.InfoDialog;
import org.tengel.planisphere.dialog.LinkUtils;
import org.tengel.planisphere.dialog.LocationDialog;
import org.tengel.planisphere.dialog.MagnitudeDialog;
import org.tengel.planisphere.dialog.ObjectDetailsDialog;
import org.tengel.planisphere.dialog.ObjectDetailsListener;
import org.tengel.planisphere.dialog.ObjectsNearbyDialog;
import org.tengel.planisphere.dialog.SearchDialog;
import org.tengel.planisphere.dialog.SearchItem;
import org.tengel.planisphere.dialog.SetLocationListener;
import org.tengel.planisphere.dialog.SetTimeListener;
import org.tengel.planisphere.dialog.SettingsDialog;
import org.tengel.planisphere.dialog.ThemeDialog;
import org.tengel.planisphere.dialog.TimeDialog;
import org.tengel.planisphere.dialog.TonightDialog;
import org.tengel.planisphere.dialog.TonightSummary;
import org.tengel.planisphere.dialog.UpdateListener;
import org.tengel.planisphere.updates.HaokeUpdateModels;
import org.tengel.planisphere.updates.HaokeUpdateRuntime;
import org.tengel.planisphere.updates.UpdateAvailableDialog;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity
        implements UpdateListener, SetLocationListener, SetTimeListener,
                   ObjectDetailsListener, SearchDialog.Listener, TonightDialog.Listener,
                   AtlasMenuSheet.Listener
{
    public static String LOG_TAG = "Planisphere";
    private static final long UPDATE_DELAY_MS = 60000;
    private static final long TIMELAPSE_STEP_MS = 120;
    private static final int TIMELAPSE_MINUTES_PER_TICK = 15;
    private static final int REQ_LOCATION_PERMISSION = 1001;
    private static final int SEARCH_RESULT_LIMIT = 60;

    private Engine mEngine;
    private DrawArea mDrawArea;
    private View mAppBarLayout;
    private TextView mAtlasSubtitle;
    private ImageButton mBtnHeaderSearch;
    private ImageButton mBtnHeaderTonight;
    private ImageButton mBtnHeaderCompass;
    private ImageButton mBtnHeaderLayers;
    private View mQuickTimeBarWrapper;
    private View mQuickTimeBar;
    private TextView mQuickTimeLabel;
    private TextView mQuickTimeModeBadge;
    private GraduatedSeekBar mQuickTimeSeekBar;
    private ImageButton mBtnTimePlay;
    private Settings mSettings;
    private ConstellationDb mConstDb;
    private Catalog mCatalog;
    private MessierDb mMessierDb;
    private LocationHandler mLocHandler;
    private CompassController mCompassController;
    private HaokeUpdateRuntime mUpdateRuntime;
    private AlertDialog mUpdateDialog;
    private boolean mCompassActive = false;
    private Locale mAppliedLocale;
    private int mInsetLeft = 0;
    private int mInsetTop = 0;
    private int mInsetRight = 0;
    private int mInsetBottom = 0;
    private boolean mIsRunningUpdateTask = false;
    private boolean mIsRunning = false;
    private boolean mIsPlayingTimelapse = false;
    private long mQuickTimeAnchorMillis = 0L;
    private boolean mUpdatingSeekBarInternally = false;
    private int mTimeOffsetVolume = 0;
    private Toast mTimeOffsetVolumeToast = null;
    private final Handler mTimerHandler = new Handler(Looper.getMainLooper());
    private final Runnable mAutoUpdateTask = new Runnable() {
        public void run() {
            Log.i(LOG_TAG, "running AutoUpdateTask");
            mSettings.setCurrentTime(new GregorianCalendar());
            update();
            mTimerHandler.postDelayed(mAutoUpdateTask, UPDATE_DELAY_MS);
        }
    };
    private final Runnable mTimelapseTask = new Runnable() {
        @Override
        public void run()
        {
            if (!mIsPlayingTimelapse || mSettings == null)
            {
                return;
            }
            GregorianCalendar gc = (GregorianCalendar) mSettings.getCurrentTime().clone();
            gc.add(Calendar.MINUTE, TIMELAPSE_MINUTES_PER_TICK);
            mSettings.setFixedTime(gc);
            mQuickTimeAnchorMillis = gc.getTimeInMillis();
            syncQuickTimeBarDisplay(true);
            update();
            mTimerHandler.postDelayed(mTimelapseTask, TIMELAPSE_STEP_MS);
        }
    };

    @Override
    protected void attachBaseContext(Context newBase)
    {
        super.attachBaseContext(AppLocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        mAppliedLocale = AppLocaleHelper.resolveSystemPrimaryTargetLocale();
        super.onCreate(savedInstanceState);
        try
        {
            Settings.init(this);
            mSettings = Settings.instance();
            mSettings.refreshLocalizedResources(this);

            Catalog.init(getResources().openRawResource(R.raw.bs_catalog),
                         getResources().openRawResource(R.raw.star_names),
                         getResources().openRawResource(R.raw.star_names_zh));
            mCatalog = Catalog.instance();

            ConstellationDb.init(getResources().openRawResource(R.raw.constellation_lines),
                                 getResources().openRawResource(R.raw.constellation_names),
                                 getResources().openRawResource(R.raw.constellation_boundaries),
                                 mCatalog);
            mConstDb = ConstellationDb.instance();

            MessierDb.init(getResources().openRawResource(R.raw.messier_catalog));
            mMessierDb = MessierDb.instance();

            CityPresetDb.init(getResources().openRawResource(R.raw.city_presets));

            PlanetCsv.init(getResources().openRawResource(R.raw.horizons_jupiter),
                           getResources().openRawResource(R.raw.horizons_saturn),
                           getResources().openRawResource(R.raw.horizons_uranus),
                           getResources().openRawResource(R.raw.horizons_neptune));

            setTheme(mSettings.getStyle());
            setTitle(R.string.app_name);
            configureSystemBars();
            mEngine = new Engine(this, mSettings, mCatalog, mConstDb, mMessierDb);
            setContentView(R.layout.activity_main);
            mAppBarLayout = findViewById(R.id.appBarLayout);

            mDrawArea = findViewById(R.id.drawArea);
            mDrawArea.setMainActivity(this, mSettings);
            resolveThemeColors();
            setupEditorialHeader();
            setupQuickTimeBar();
            setupWindowInsets();
            syncHeaderVisibility(false);

            LocationHandler.init(this);
            mLocHandler = LocationHandler.instance();
            mLocHandler.refreshLocalizedStrings(this);

            mCompassController = new CompassController(this, viewDirDeg -> runOnUiThread(() -> {
                if (mCompassActive && mDrawArea != null)
                {
                    mDrawArea.setLiveRotation(viewDirDeg);
                }
            }));

            mUpdateRuntime = new HaokeUpdateRuntime(this, new HaokeUpdateRuntime.UiCallbacks()
            {
                @Override
                public boolean canPresentOfferNow()
                {
                    return isSafeToPresentUpdateDialog();
                }

                @Override
                public void showUpdateOffer(HaokeUpdateModels.Release release, HaokeUpdateRuntime runtime)
                {
                    if (!isSafeToPresentUpdateDialog())
                    {
                        throw new IllegalStateException("Route not eligible for update modal");
                    }
                    if (mUpdateDialog != null && mUpdateDialog.isShowing())
                    {
                        mUpdateDialog.dismiss();
                    }
                    mUpdateDialog = UpdateAvailableDialog.show(MainActivity.this, release, runtime);
                }

                @Override
                public void showManualStatus(HaokeUpdateModels.ResultKind kind, String errorCode)
                {
                    if (isFinishing() || isDestroyed())
                    {
                        return;
                    }
                    int msgRes;
                    if (kind == HaokeUpdateModels.ResultKind.INCOMPATIBLE)
                    {
                        msgRes = R.string.update_status_incompatible;
                    }
                    else if (kind == HaokeUpdateModels.ResultKind.ERROR)
                    {
                        msgRes = R.string.update_status_failed;
                    }
                    else
                    {
                        msgRes = R.string.update_status_up_to_date;
                    }
                    Toast.makeText(MainActivity.this, msgRes, Toast.LENGTH_LONG).show();
                }

                @Override
                public void openExternalUrl(String url)
                {
                    LinkUtils.openExternalUri(MainActivity.this, url);
                }
            });
        }
        catch (Exception e)
        {
            Log.e(LOG_TAG, Log.getStackTraceString(e));
            String trace = (e.getStackTrace() != null && e.getStackTrace().length > 0)
                    ? ("\n" + e.getStackTrace()[0].toString()) : "";
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(getString(R.string.init_failed_title, getString(R.string.app_name)));
            builder.setMessage(getString(R.string.init_failed_message, e.toString() + trace));
            builder.setPositiveButton(R.string.ok, null);
            builder.create().show();
        }
    }

    private void resolveThemeColors()
    {
        TypedValue typedValue = new TypedValue();
        Resources.Theme theme = mDrawArea.getContext().getTheme();
        theme.resolveAttribute(R.attr.gridAz, typedValue, true);
        AzGrid.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.star, typedValue, true);
        Star.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.starText, typedValue, true);
        Star.sTextColor = typedValue.data;
        theme.resolveAttribute(R.attr.gridEq, typedValue, true);
        EqGrid.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.horizon, typedValue, true);
        Horizon.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.equator, typedValue, true);
        Equator.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.ecliptic, typedValue, true);
        Ecliptic.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.const_lines, typedValue, true);
        ConstLines.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.const_bounds, typedValue, true);
        ConstBoundaries.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.infotext, typedValue, true);
        InfoText.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.planet, typedValue, true);
        ChartPlanet.sColor = typedValue.data;
        Sun.sColor = typedValue.data;
        Moon.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.planetText, typedValue, true);
        ChartPlanet.sTextColor = typedValue.data;
        Sun.sTextColor = typedValue.data;
        Moon.sTextColor = typedValue.data;
        theme.resolveAttribute(R.attr.dso, typedValue, true);
        ChartMessier.sColor = typedValue.data;
        theme.resolveAttribute(R.attr.highlight, typedValue, true);
        DrawArea.sHighlightColor = typedValue.data;
        theme.resolveAttribute(R.attr.panelBackground, typedValue, true);
        DrawArea.sPanelBgColor = typedValue.data;
        DrawArea.sPageBgColor = AtlasTheme.color(this, R.attr.atlasPageBg);
        DrawArea.sPlateBgColor = AtlasTheme.color(this, R.attr.atlasPlateBg);
        DrawArea.sPlateBgCenterColor = AtlasTheme.color(this, R.attr.atlasPlateBgCenter);
        DrawArea.sBezelBgColor = AtlasTheme.color(this, R.attr.atlasBezelBg);
        DrawArea.sBezelStrokeColor = AtlasTheme.color(this, R.attr.atlasBezelStroke);
        DrawArea.sBezelTextColor = AtlasTheme.color(this, R.attr.atlasBezelText);
        DrawArea.sInkPrimaryColor = AtlasTheme.color(this, R.attr.atlasInkPrimary);
        DrawArea.sHairlineColor = AtlasTheme.color(this, R.attr.atlasHairline);
    }

    private void configureSystemBars()
    {
        Window window = getWindow();
        if (window == null)
        {
            return;
        }
        int pageBg = AtlasTheme.color(this, R.attr.atlasPageBg);
        window.setStatusBarColor(pageBg);
        window.setNavigationBarColor(pageBg);
        boolean isLight = mSettings != null && mSettings.getStyle() == R.style.AppThemeLight;
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(isLight);
        controller.setAppearanceLightNavigationBars(isLight);
    }

    private void setupEditorialHeader()
    {
        mAtlasSubtitle = findViewById(R.id.atlasSubtitle);
        mBtnHeaderSearch = findViewById(R.id.btnHeaderSearch);
        mBtnHeaderTonight = findViewById(R.id.btnHeaderTonight);
        mBtnHeaderCompass = findViewById(R.id.btnHeaderCompass);
        mBtnHeaderLayers = findViewById(R.id.btnHeaderLayers);
        View titleGroup = findViewById(R.id.headerTitleGroup);

        int inkPrimary = AtlasTheme.color(this, R.attr.atlasInkPrimary);
        int accent = AtlasTheme.color(this, R.attr.atlasAccent);

        styleHeaderIconButton(mBtnHeaderSearch, R.drawable.ic_action_search, inkPrimary, accent);
        styleHeaderIconButton(mBtnHeaderTonight, R.drawable.ic_action_tonight, inkPrimary, accent);
        styleHeaderIconButton(mBtnHeaderLayers, R.drawable.ic_action_layers, inkPrimary, accent);
        updateCompassIcon();

        if (titleGroup != null)
        {
            titleGroup.setOnClickListener(v -> handleMenuAction(R.id.action_location));
        }
        if (mBtnHeaderSearch != null)
        {
            mBtnHeaderSearch.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                handleMenuAction(R.id.action_search);
            });
        }
        if (mBtnHeaderTonight != null)
        {
            mBtnHeaderTonight.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                handleMenuAction(R.id.action_tonight);
            });
        }
        if (mBtnHeaderCompass != null)
        {
            mBtnHeaderCompass.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                toggleCompass();
            });
        }
        if (mBtnHeaderLayers != null)
        {
            mBtnHeaderLayers.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                new AtlasMenuSheet().show(getSupportFragmentManager(), "AtlasMenuSheet");
            });
        }
    }

    private void styleHeaderIconButton(ImageButton btn, int iconRes, int iconTint, int rippleColor)
    {
        if (btn == null)
        {
            return;
        }
        btn.setImageDrawable(AtlasTheme.tintedIcon(this, iconRes, iconTint));
        btn.setBackground(AtlasTheme.rippleSurface(this,
                AtlasTheme.circle(this, Color.TRANSPARENT, 0, 0f), rippleColor));
    }

    public void syncHeaderVisibility(boolean animate)
    {
        if (mAppBarLayout == null || mSettings == null)
        {
            return;
        }
        boolean show = mSettings.getToolbarIsVisible();
        mAppBarLayout.animate().cancel();
        if (!animate || AtlasTheme.isReducedMotion(this))
        {
            mAppBarLayout.setVisibility(show ? View.VISIBLE : View.GONE);
            mAppBarLayout.setAlpha(1f);
            mAppBarLayout.setTranslationY(0f);
            updateSafeInsetsForToolbar();
            return;
        }
        if (show)
        {
            mAppBarLayout.setVisibility(View.VISIBLE);
            mAppBarLayout.setAlpha(0f);
            mAppBarLayout.setTranslationY(-AtlasTheme.dpf(this, 14f));
            mAppBarLayout.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(200)
                    .setInterpolator(new DecelerateInterpolator())
                    .setListener(null)
                    .start();
            updateSafeInsetsForToolbar();
        }
        else
        {
            mAppBarLayout.animate()
                    .alpha(0f)
                    .translationY(-AtlasTheme.dpf(this, 14f))
                    .setDuration(160)
                    .setInterpolator(new AccelerateInterpolator())
                    .setListener(new AnimatorListenerAdapter()
                    {
                        @Override
                        public void onAnimationEnd(Animator animation)
                        {
                            mAppBarLayout.setVisibility(View.GONE);
                            mAppBarLayout.setAlpha(1f);
                            mAppBarLayout.setTranslationY(0f);
                            updateSafeInsetsForToolbar();
                        }
                    })
                    .start();
        }
    }

    private void setupQuickTimeBar()
    {
        mQuickTimeBarWrapper = findViewById(R.id.quickTimeBarWrapper);
        mQuickTimeBar = findViewById(R.id.quickTimeBar);
        mQuickTimeLabel = findViewById(R.id.quickTimeLabel);
        mQuickTimeModeBadge = findViewById(R.id.quickTimeModeBadge);
        mQuickTimeSeekBar = findViewById(R.id.quickTimeSeekBar);
        mBtnTimePlay = findViewById(R.id.btnTimePlay);
        TextView btnNow = findViewById(R.id.btnTimeNow);
        ImageButton btnClose = findViewById(R.id.btnTimeClose);
        TextView btnMinusDay = findViewById(R.id.btnTimeMinusDay);
        TextView btnMinusHour = findViewById(R.id.btnTimeMinusHour);
        TextView btnPlusHour = findViewById(R.id.btnTimePlusHour);
        TextView btnPlusDay = findViewById(R.id.btnTimePlusDay);

        int cardBg = AtlasTheme.color(this, R.attr.atlasSurfaceCard);
        int pageBg = AtlasTheme.color(this, R.attr.atlasPageBg);
        int hairline = AtlasTheme.color(this, R.attr.atlasHairline);
        int accent = AtlasTheme.color(this, R.attr.atlasAccent);
        int accentInk = AtlasTheme.color(this, R.attr.atlasAccentInk);
        int inkSecondary = AtlasTheme.color(this, R.attr.atlasInkSecondary);

        if (mQuickTimeBar != null)
        {
            mQuickTimeBar.setBackground(AtlasTheme.roundedRect(this, cardBg, hairline, 1.0f, 16f));
        }
        if (mQuickTimeSeekBar != null)
        {
            mQuickTimeSeekBar.configureScale(24, 6, true);
            mQuickTimeSeekBar.refreshPalette();
        }
        if (btnNow != null)
        {
            btnNow.setBackground(AtlasTheme.rippleSurface(this,
                    AtlasTheme.roundedRect(this, pageBg, hairline, 1.0f, 8f), accent));
        }
        if (btnClose != null)
        {
            btnClose.setImageDrawable(AtlasTheme.tintedIcon(this, R.drawable.ic_action_close, inkSecondary));
            btnClose.setBackground(AtlasTheme.rippleSurface(this,
                    AtlasTheme.circle(this, Color.TRANSPARENT, 0, 0f), inkSecondary));
        }

        TextView[] stepBtns = {btnMinusDay, btnMinusHour, btnPlusHour, btnPlusDay};
        for (TextView b : stepBtns)
        {
            if (b != null)
            {
                b.setBackground(AtlasTheme.rippleSurface(this,
                        AtlasTheme.roundedRect(this, pageBg, hairline, 1.0f, 9f), accent));
            }
        }
        if (mBtnTimePlay != null)
        {
            mBtnTimePlay.setBackground(AtlasTheme.rippleSurface(this,
                    AtlasTheme.circle(this, accent, 0, 0f), accentInk));
            mBtnTimePlay.setImageDrawable(AtlasTheme.tintedIcon(this, R.drawable.ic_action_play, accentInk));
        }

        if (btnClose != null)
        {
            btnClose.setOnClickListener(v -> hideQuickTimeBar());
        }
        if (btnNow != null)
        {
            btnNow.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                stopTimelapse();
                mTimeOffsetVolume = 0;
                GregorianCalendar now = new GregorianCalendar();
                mSettings.setAutoUpdate(true);
                mSettings.setCurrentTime(now);
                mQuickTimeAnchorMillis = now.getTimeInMillis();
                changeAutoUpdate(true);
                syncQuickTimeBarDisplay(true);
            });
        }

        if (btnMinusDay != null)
        {
            btnMinusDay.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                stepQuickTime(Calendar.DAY_OF_MONTH, -1);
            });
        }
        if (btnMinusHour != null)
        {
            btnMinusHour.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                stepQuickTime(Calendar.HOUR_OF_DAY, -1);
            });
        }
        if (btnPlusHour != null)
        {
            btnPlusHour.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                stepQuickTime(Calendar.HOUR_OF_DAY, 1);
            });
        }
        if (btnPlusDay != null)
        {
            btnPlusDay.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                stepQuickTime(Calendar.DAY_OF_MONTH, 1);
            });
        }

        if (mBtnTimePlay != null)
        {
            mBtnTimePlay.setOnClickListener(v -> {
                AtlasTheme.pulseTap(v);
                if (mIsPlayingTimelapse)
                {
                    stopTimelapse();
                }
                else
                {
                    startTimelapse();
                }
            });
        }

        mQuickTimeAnchorMillis = mSettings.getCurrentTime().getTimeInMillis();
        syncQuickTimeBarDisplay(true);

        if (mQuickTimeSeekBar != null)
        {
            mQuickTimeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
            {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser)
                {
                    if (!fromUser || mUpdatingSeekBarInternally || mSettings == null)
                    {
                        return;
                    }
                    stopTimelapse();
                    stopTimer();
                    int offsetMinutes = (progress - 72) * 10;
                    GregorianCalendar gc = new GregorianCalendar();
                    gc.setTimeInMillis(mQuickTimeAnchorMillis + (offsetMinutes * 60_000L));
                    mSettings.setFixedTime(gc);
                    syncQuickTimeBarDisplay(false);
                    update();
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar)
                {
                    stopTimelapse();
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar)
                {
                    if (mSettings != null)
                    {
                        mQuickTimeAnchorMillis = mSettings.getCurrentTime().getTimeInMillis();
                        syncQuickTimeBarDisplay(true);
                    }
                }
            });
        }
    }

    private void toggleQuickTimeBar()
    {
        if (mQuickTimeBarWrapper == null)
        {
            return;
        }
        if (mQuickTimeBarWrapper.getVisibility() == View.VISIBLE)
        {
            hideQuickTimeBar();
        }
        else
        {
            mQuickTimeAnchorMillis = mSettings.getCurrentTime().getTimeInMillis();
            syncQuickTimeBarDisplay(true);
            mQuickTimeBarWrapper.animate().cancel();
            mQuickTimeBarWrapper.setVisibility(View.VISIBLE);
            if (!AtlasTheme.isReducedMotion(this))
            {
                mQuickTimeBarWrapper.setAlpha(0f);
                mQuickTimeBarWrapper.setTranslationY(AtlasTheme.dpf(this, 24f));
                mQuickTimeBarWrapper.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(240)
                        .setInterpolator(new DecelerateInterpolator())
                        .setListener(null)
                        .start();
            }
            updateSafeInsetsForToolbar();
        }
    }

    private void hideQuickTimeBar()
    {
        stopTimelapse();
        if (mQuickTimeBarWrapper == null)
        {
            return;
        }
        mQuickTimeBarWrapper.animate().cancel();
        if (AtlasTheme.isReducedMotion(this))
        {
            mQuickTimeBarWrapper.setVisibility(View.GONE);
            updateSafeInsetsForToolbar();
            return;
        }
        mQuickTimeBarWrapper.animate()
                .alpha(0f)
                .translationY(AtlasTheme.dpf(this, 24f))
                .setDuration(180)
                .setInterpolator(new AccelerateInterpolator())
                .setListener(new AnimatorListenerAdapter()
                {
                    @Override
                    public void onAnimationEnd(Animator animation)
                    {
                        mQuickTimeBarWrapper.setVisibility(View.GONE);
                        mQuickTimeBarWrapper.setAlpha(1f);
                        mQuickTimeBarWrapper.setTranslationY(0f);
                        updateSafeInsetsForToolbar();
                    }
                })
                .start();
    }

    private void stepQuickTime(int calendarField, int amount)
    {
        stopTimelapse();
        stopTimer();
        GregorianCalendar gc = (GregorianCalendar) mSettings.getCurrentTime().clone();
        gc.add(calendarField, amount);
        mSettings.setFixedTime(gc);
        mQuickTimeAnchorMillis = gc.getTimeInMillis();
        syncQuickTimeBarDisplay(true);
        update();
    }

    private void startTimelapse()
    {
        stopTimer();
        mIsPlayingTimelapse = true;
        if (mBtnTimePlay != null)
        {
            mBtnTimePlay.setImageDrawable(AtlasTheme.tintedIcon(this,
                    R.drawable.ic_action_pause, AtlasTheme.color(this, R.attr.atlasAccentInk)));
        }
        mTimerHandler.removeCallbacks(mTimelapseTask);
        mTimerHandler.post(mTimelapseTask);
    }

    private void stopTimelapse()
    {
        mIsPlayingTimelapse = false;
        mTimerHandler.removeCallbacks(mTimelapseTask);
        if (mBtnTimePlay != null)
        {
            mBtnTimePlay.setImageDrawable(AtlasTheme.tintedIcon(this,
                    R.drawable.ic_action_play, AtlasTheme.color(this, R.attr.atlasAccentInk)));
        }
    }

    private void syncQuickTimeBarDisplay(boolean resetSliderCenter)
    {
        if (mQuickTimeLabel == null || mSettings == null)
        {
            return;
        }
        GregorianCalendar curr = mSettings.getCurrentTime();
        boolean live = mSettings.getAutoUpdate();
        mQuickTimeLabel.setText(Astro.formatCal(curr));
        if (mQuickTimeModeBadge != null)
        {
            mQuickTimeModeBadge.setText(live ? R.string.quick_time_mode_live : R.string.quick_time_mode_fixed);
            if (live)
            {
                mQuickTimeModeBadge.setBackground(AtlasTheme.roundedRect(this,
                        AtlasTheme.color(this, R.attr.atlasAccentSoft), 0, 0f, 99f));
                mQuickTimeModeBadge.setTextColor(AtlasTheme.color(this, R.attr.atlasAccent));
            }
            else
            {
                mQuickTimeModeBadge.setBackground(AtlasTheme.roundedRect(this,
                        AtlasTheme.color(this, R.attr.atlasSurfaceSubtle),
                        AtlasTheme.color(this, R.attr.atlasHairline), 0.8f, 99f));
                mQuickTimeModeBadge.setTextColor(AtlasTheme.color(this, R.attr.atlasInkSecondary));
            }
        }
        if (resetSliderCenter && mQuickTimeSeekBar != null)
        {
            mUpdatingSeekBarInternally = true;
            mQuickTimeSeekBar.setProgress(72);
            mUpdatingSeekBarInternally = false;
        }
    }

    private void setupWindowInsets()
    {
        View root = findViewById(R.id.mainRoot);
        if (root == null)
        {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets safe = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            mInsetLeft = safe.left;
            mInsetTop = safe.top;
            mInsetRight = safe.right;
            mInsetBottom = safe.bottom;
            if (mAppBarLayout != null)
            {
                mAppBarLayout.setPadding(mInsetLeft, mInsetTop, mInsetRight, 0);
            }
            updateSafeInsetsForToolbar();
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public void updateSafeInsetsForToolbar()
    {
        if (mDrawArea == null || mSettings == null)
        {
            return;
        }
        int drawTop = mSettings.getToolbarIsVisible() ? 0 : mInsetTop;
        boolean timeBarVisible = mQuickTimeBarWrapper != null
                && mQuickTimeBarWrapper.getVisibility() == View.VISIBLE;
        if (mQuickTimeBarWrapper != null)
        {
            int padH = AtlasTheme.dp(this, 16);
            int padTop = AtlasTheme.dp(this, 4);
            int padBot = AtlasTheme.dp(this, 10);
            mQuickTimeBarWrapper.setPadding(padH + mInsetLeft, padTop,
                    padH + mInsetRight, padBot + mInsetBottom);
        }
        int drawBottom = timeBarVisible ? 0 : mInsetBottom;
        mDrawArea.setSafeInsets(mInsetLeft, drawTop, mInsetRight, drawBottom);
    }

    public void onUserManualRotateStarted()
    {
        if (mCompassActive)
        {
            setCompassEnabled(false, false);
        }
    }

    private void toggleCompass()
    {
        setCompassEnabled(!mCompassActive, true);
    }

    private void setCompassEnabled(boolean enable, boolean showToast)
    {
        if (enable)
        {
            if (mCompassController == null || !mCompassController.isAvailable())
            {
                mCompassActive = false;
                if (showToast)
                {
                    Toast.makeText(this, R.string.compass_unavailable, Toast.LENGTH_SHORT).show();
                }
                updateCompassIcon();
                return;
            }
            mCompassActive = mCompassController.start();
            if (showToast && mCompassActive)
            {
                Toast.makeText(this, R.string.compass_enabled_toast, Toast.LENGTH_SHORT).show();
            }
        }
        else
        {
            mCompassActive = false;
            if (mCompassController != null)
            {
                mCompassController.stop();
            }
            if (mDrawArea != null && mSettings != null)
            {
                mSettings.setViewDirection(mDrawArea.getRotationDegrees());
            }
            if (showToast)
            {
                Toast.makeText(this, R.string.compass_disabled_toast, Toast.LENGTH_SHORT).show();
            }
        }
        if (mDrawArea != null)
        {
            mDrawArea.setCompassActive(mCompassActive);
        }
        updateCompassIcon();
    }

    private void updateCompassIcon()
    {
        if (mBtnHeaderCompass == null)
        {
            return;
        }
        int accent = AtlasTheme.color(this, R.attr.atlasAccent);
        int accentSoft = AtlasTheme.color(this, R.attr.atlasAccentSoft);
        int inkPrimary = AtlasTheme.color(this, R.attr.atlasInkPrimary);
        if (mCompassActive)
        {
            mBtnHeaderCompass.setImageDrawable(AtlasTheme.tintedIcon(this, R.drawable.ic_action_compass, accent));
            mBtnHeaderCompass.setBackground(AtlasTheme.rippleSurface(this,
                    AtlasTheme.circle(this, accentSoft, accent, 1.0f), accent));
        }
        else
        {
            mBtnHeaderCompass.setImageDrawable(AtlasTheme.tintedIcon(this, R.drawable.ic_action_compass, inkPrimary));
            mBtnHeaderCompass.setBackground(AtlasTheme.rippleSurface(this,
                    AtlasTheme.circle(this, Color.TRANSPARENT, 0, 0f), accent));
        }
    }

    private void refreshEditorialSubtitle()
    {
        if (mAtlasSubtitle == null || mLocHandler == null || mSettings == null)
        {
            return;
        }
        double lat = mLocHandler.getLatitude();
        double lon = mLocHandler.getLongitude();
        String latStr = String.format(Locale.US, "%.1f°%s", Math.abs(lat), lat >= 0 ? "N" : "S");
        String lonStr = String.format(Locale.US, "%.1f°%s", Math.abs(lon), lon >= 0 ? "E" : "W");
        String city = findNearestCityName(lat, lon, mSettings.isChineseUi());
        String magStr = String.format(Locale.US, "%.1f mag", mSettings.getMaxMagnitudeFloat());
        if (city != null && !city.isEmpty())
        {
            mAtlasSubtitle.setText(city + " · " + latStr + " " + lonStr + " · " + magStr);
        }
        else
        {
            String prefix = mLocHandler.getIsGpsPosition() ? "GPS · " : "";
            mAtlasSubtitle.setText(prefix + latStr + " " + lonStr + " · " + magStr);
        }
    }

    private String findNearestCityName(double lat, double lon, boolean isChinese)
    {
        try
        {
            double bestDist = 0.40;
            String bestName = null;
            for (CityPresetDb.City c : CityPresetDb.loadFavorites(mSettings))
            {
                double d = Math.hypot(c.latitude - lat, c.longitude - lon);
                if (d < bestDist)
                {
                    bestDist = d;
                    bestName = c.getPrimaryName(isChinese);
                }
            }
            for (CityPresetDb.City c : CityPresetDb.instance().getPresets())
            {
                double d = Math.hypot(c.latitude - lat, c.longitude - lon);
                if (d < bestDist)
                {
                    bestDist = d;
                    bestName = c.getPrimaryName(isChinese);
                }
            }
            return bestName;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        if (mSettings == null || !mSettings.getAdjustTimeVolume() ||
            event.getAction() != KeyEvent.ACTION_DOWN ||
            (event.getKeyCode() != KeyEvent.KEYCODE_VOLUME_UP &&
             event.getKeyCode() != KeyEvent.KEYCODE_VOLUME_DOWN))
        {
            return super.dispatchKeyEvent(event);
        }

        stopTimelapse();
        int hoursToAdd = (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP) ? 1 : -1;
        mTimeOffsetVolume += hoursToAdd;

        boolean autoUpdate = false;
        if (mTimeOffsetVolume == 0)
        {
            autoUpdate = mSettings.getAutoUpdate();
        }
        changeAutoUpdate(autoUpdate);

        GregorianCalendar gc = mSettings.getCurrentTime();
        gc.add(Calendar.HOUR, hoursToAdd);
        mSettings.setCurrentTime(gc);

        if (mTimeOffsetVolumeToast != null)
        {
            mTimeOffsetVolumeToast.cancel();
        }
        DecimalFormat df = new DecimalFormat("+#;-#");
        int toastRes = autoUpdate ? R.string.volume_time_toast_on : R.string.volume_time_toast_off;
        mTimeOffsetVolumeToast = Toast.makeText(
                this,
                getString(toastRes, Astro.formatCal(gc), df.format(mTimeOffsetVolume)),
                Toast.LENGTH_SHORT);
        mTimeOffsetVolumeToast.show();

        update();
        return true;
    }

    @Override
    public void update()
    {
        if (mEngine == null || mDrawArea == null || mLocHandler == null || mSettings == null)
        {
            return;
        }
        if (!mCompassActive)
        {
            mDrawArea.syncRotationFromSettings();
        }
        mEngine.setLocation(mLocHandler.getLatitude(), mLocHandler.getLongitude(),
                            mLocHandler.getIsGpsPosition());
        mEngine.update();
        mDrawArea.setObjects(mEngine.getObjects());
        refreshEditorialSubtitle();
        if (mQuickTimeBarWrapper != null && mQuickTimeBarWrapper.getVisibility() == View.VISIBLE)
        {
            syncQuickTimeBarDisplay(false);
        }
        if (mSettings.getKeepScreenOn())
        {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        else
        {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu)
    {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item)
    {
        if (handleMenuAction(item.getItemId()))
        {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onAtlasMenuSelected(int actionId)
    {
        handleMenuAction(actionId);
    }

    private boolean handleMenuAction(int id)
    {
        if (id == R.id.action_search)
        {
            SearchDialog d = new SearchDialog();
            d.show(getSupportFragmentManager(), "SearchDialog");
            return true;
        }
        else if (id == R.id.action_tonight)
        {
            TonightDialog d = new TonightDialog();
            d.show(getSupportFragmentManager(), "TonightDialog");
            return true;
        }
        else if (id == R.id.action_time_bar)
        {
            toggleQuickTimeBar();
            return true;
        }
        else if (id == R.id.action_compass)
        {
            toggleCompass();
            return true;
        }
        else if (id == R.id.action_display_options)
        {
            DisplayOptionsDialog d = new DisplayOptionsDialog();
            d.show(getSupportFragmentManager(), "DisplayOptionsDialog");
            return true;
        }
        else if (id == R.id.action_time)
        {
            stopTimelapse();
            mTimeOffsetVolume = 0;
            TimeDialog d = new TimeDialog();
            d.show(getSupportFragmentManager(), "TimeDialog");
            return true;
        }
        else if (id == R.id.action_magnitude)
        {
            MagnitudeDialog d = new MagnitudeDialog();
            d.show(getSupportFragmentManager(), "MagnitudePickerDialog");
            return true;
        }
        else if (id == R.id.action_location)
        {
            LocationDialog d = new LocationDialog();
            d.show(getSupportFragmentManager(), "LocationDialog");
            return true;
        }
        else if (id == R.id.action_theme)
        {
            ThemeDialog d = new ThemeDialog();
            d.show(getSupportFragmentManager(), "ThemeDialog");
            return true;
        }
        else if (id == R.id.action_settings)
        {
            SettingsDialog d = new SettingsDialog();
            d.show(getSupportFragmentManager(), "SettingsDialog");
            return true;
        }
        else if (id == R.id.action_check_updates)
        {
            triggerManualUpdateCheck();
            return true;
        }
        else if (id == R.id.action_about)
        {
            InfoDialog d = new InfoDialog();
            d.show(getSupportFragmentManager(), "InfoDialog");
            return true;
        }
        return false;
    }

    public void focusObjectFromDetails(double azimuth, double elevation, String label)
    {
        if (mDrawArea == null)
        {
            return;
        }
        mDrawArea.focusOnTarget(azimuth, elevation, label);
        String msg = elevation >= 0
                ? getString(R.string.locate_toast_visible, label, azimuth, elevation)
                : getString(R.string.locate_toast_below, label, azimuth, elevation);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    @Override
    public void changeLocationSettings(boolean useGps, double latitude, double longitude)
    {
        if (useGps)
        {
            if (!LocationHandler.hasLocationPermission(this))
            {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                        },
                        REQ_LOCATION_PERMISSION);
            }
            else
            {
                mLocHandler.enableGps(this, true);
            }
        }
        else
        {
            mLocHandler.disableGps(latitude, longitude);
            mEngine.setLocation(latitude, longitude, false);
        }
        update();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults)
    {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION_PERMISSION)
        {
            boolean granted = false;
            for (int res : grantResults)
            {
                if (res == PackageManager.PERMISSION_GRANTED)
                {
                    granted = true;
                    break;
                }
            }
            if (granted && mSettings != null && mSettings.isGpsEnabled())
            {
                mLocHandler.enableGps(this, true);
            }
            else if (!granted)
            {
                Toast.makeText(this, R.string.gps_permission_denied, Toast.LENGTH_LONG).show();
            }
            update();
        }
    }

    private void startTimer()
    {
        if (!mIsRunningUpdateTask)
        {
            mIsRunningUpdateTask = true;
            mTimerHandler.postDelayed(mAutoUpdateTask, UPDATE_DELAY_MS);
        }
    }

    private void stopTimer()
    {
        mTimerHandler.removeCallbacks(mAutoUpdateTask);
        mIsRunningUpdateTask = false;
    }

    @Override
    protected void onPause()
    {
        super.onPause();
        mIsRunning = false;
        stopTimer();
        stopTimelapse();
        if (mCompassController != null)
        {
            mCompassController.stop();
        }
        if (mLocHandler != null)
        {
            mLocHandler.pauseGps();
        }
        if (mUpdateRuntime != null)
        {
            mUpdateRuntime.updateLifecycle(false, false);
        }
    }

    @Override
    protected void onDestroy()
    {
        if (mUpdateDialog != null && mUpdateDialog.isShowing())
        {
            mUpdateDialog.dismiss();
        }
        mUpdateDialog = null;
        if (mUpdateRuntime != null)
        {
            mUpdateRuntime.dispose();
            mUpdateRuntime = null;
        }
        super.onDestroy();
    }

    private boolean isSafeToPresentUpdateDialog()
    {
        return !isFinishing()
                && !isDestroyed()
                && mIsRunning
                && !mIsPlayingTimelapse
                && getSupportFragmentManager().getFragments().isEmpty();
    }

    public void triggerManualUpdateCheck()
    {
        if (mUpdateRuntime == null || isFinishing() || isDestroyed())
        {
            return;
        }
        Toast.makeText(this, R.string.update_status_checking, Toast.LENGTH_SHORT).show();
        mUpdateRuntime.checkManual();
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        Locale currentTarget = AppLocaleHelper.resolveSystemPrimaryTargetLocale();
        if (mAppliedLocale != null && !mAppliedLocale.equals(currentTarget))
        {
            recreate();
            return;
        }
        mIsRunning = true;
        if (mSettings == null || mLocHandler == null)
        {
            return;
        }
        if (mSettings.getAutoUpdate())
        {
            mSettings.setCurrentTime(new GregorianCalendar());
            startTimer();
        }
        if (mSettings.isGpsEnabled())
        {
            mLocHandler.enableGps(this, false);
        }
        if (mCompassActive && mCompassController != null)
        {
            mCompassController.start();
        }
        update();
        if (mUpdateRuntime != null)
        {
            mUpdateRuntime.updateLifecycle(true, isSafeToPresentUpdateDialog());
        }
    }

    @Override
    public void changeAutoUpdate(boolean enabled)
    {
        if (enabled)
        {
            startTimer();
        }
        else
        {
            stopTimer();
        }
        update();
    }

    public boolean isRunning()
    {
        return mIsRunning;
    }

    // ------------------------------------------------------------------------
    // Offline Search & Tonight's Sky
    // ------------------------------------------------------------------------

    @Override
    public List<SearchItem> searchCelestialObjects(String rawQuery)
    {
        ArrayList<SearchItem> results = new ArrayList<>();
        if (mEngine == null || mSettings == null)
        {
            return results;
        }
        boolean isChinese = mSettings.isChineseUi();
        String q = rawQuery != null ? rawQuery.trim().toLowerCase(Locale.ROOT) : "";
        boolean emptyQuery = q.isEmpty();

        // 1. Sun & Moon
        Sun sun = mEngine.createSunSnapshot();
        if (emptyQuery || matchesAny(q, sun.getText(), "sun", "太阳"))
        {
            results.add(makeSearchItem(SearchItem.Kind.SUN, "Sun", sun.getText(),
                    getString(R.string.sun), sun.getAzimuth(), sun.getElevation(),
                    sun.getApparentMagnitude(), true));
        }

        Moon moon = mEngine.createMoonSnapshot();
        if (emptyQuery || matchesAny(q, moon.getText(), "moon", "月亮", "月球"))
        {
            results.add(makeSearchItem(SearchItem.Kind.MOON, "Moon", moon.getText(),
                    getString(R.string.moon), moon.getAzimuth(), moon.getElevation(),
                    moon.getApparentMagnitude(), true));
        }

        // 2. Solar System Planets
        if (Planet.sPlanets != null)
        {
            for (Planet p : Planet.sPlanets)
            {
                ChartPlanet cp = mEngine.createPlanetSnapshot(p);
                if (emptyQuery || matchesAny(q, cp.getText(), p.mName))
                {
                    results.add(makeSearchItem(SearchItem.Kind.PLANET, p.mName, cp.getText(),
                            getString(R.string.planet), cp.getAzimuth(), cp.getElevation(),
                            cp.getApparentMagnitude(), true));
                }
            }
        }

        // 3. Featured or matched Messier objects
        if (mMessierDb != null)
        {
            for (MessierDb.Entry entry : mMessierDb.get())
            {
                if (emptyQuery)
                {
                    if (!("M31".equals(entry.id) || "M42".equals(entry.id)
                            || "M45".equals(entry.id) || "M13".equals(entry.id)))
                    {
                        continue;
                    }
                }
                else if (!matchesAny(q, entry.id, entry.nameEn, entry.nameZh, entry.constellationAbbr))
                {
                    continue;
                }
                double[] azEle = mEngine.equatorial2horizontal(entry.rightAscension, entry.declination);
                results.add(makeSearchItem(SearchItem.Kind.MESSIER, entry.id,
                        entry.getDisplayName(isChinese), getString(entry.getTypeStringRes()),
                        azEle[0], azEle[1], entry.apparentMagnitude, true));
            }
        }

        // 4. Constellations (deduplicated by abbreviation)
        if (mConstDb != null)
        {
            HashSet<String> seenConst = new HashSet<>();
            for (ConstellationDb.Constellation c : mConstDb.get())
            {
                if (c.mName == null || c.mName.isEmpty() || "cru1".equals(c.mName)
                        || !seenConst.add(c.mName))
                {
                    continue;
                }
                String[] row = mConstDb.getNameRow(c.mName);
                if (row == null)
                {
                    continue;
                }
                if (emptyQuery)
                {
                    if (!("ori".equals(c.mName) || "uma".equals(c.mName)
                            || "cas".equals(c.mName) || "sco".equals(c.mName)))
                    {
                        continue;
                    }
                }
                else if (!matchesAny(q, row))
                {
                    continue;
                }
                double[] raDec = mConstDb.getConstellationCenterRaDec(c.mName);
                if (raDec == null)
                {
                    continue;
                }
                double[] azEle = mEngine.equatorial2horizontal(raDec[0], raDec[1]);
                String title = isChinese ? (row[4] + " (" + row[1] + ")") : (row[1] + " (" + row[0] + ")");
                results.add(makeSearchItem(SearchItem.Kind.CONSTELLATION, c.mName, title,
                        getString(R.string.search_type_constellation),
                        azEle[0], azEle[1], 0.0, false));
            }
        }

        // 5. Named Bright Stars + direct HR lookup
        if (mCatalog != null)
        {
            Integer directHr = parseHrQuery(q);
            ArrayList<Catalog.Entry> matchedStars = new ArrayList<>();
            for (Catalog.Entry ce : mCatalog.get())
            {
                if (emptyQuery)
                {
                    if (ce.hr == 2491 || ce.hr == 424 || ce.hr == 2061
                            || ce.hr == 7001 || ce.hr == 7557)
                    {
                        matchedStars.add(ce);
                    }
                }
                else if ((directHr != null && ce.hr == directHr)
                        || matchesAny(q, ce.name, ce.nameZh, ce.bayerFlamsteed))
                {
                    matchedStars.add(ce);
                }
            }
            Collections.sort(matchedStars, (a, b) -> Double.compare(a.apparentMagnitude, b.apparentMagnitude));
            int limit = Math.min(matchedStars.size(), 30);
            for (int i = 0; i < limit; ++i)
            {
                Catalog.Entry ce = matchedStars.get(i);
                double[] azEle = mEngine.equatorial2horizontal(ce.rightAscension, ce.declination);
                String display = ce.getDisplayName(isChinese);
                String title;
                if (display != null)
                {
                    title = (isChinese && ce.name != null && !ce.name.equals(display))
                            ? (display + " / " + ce.name) : display;
                }
                else
                {
                    title = "HR " + ce.hr;
                }
                if (ce.bayerFlamsteed != null && !ce.bayerFlamsteed.isEmpty())
                {
                    title += " (" + ce.bayerFlamsteed + ")";
                }
                results.add(makeSearchItem(SearchItem.Kind.STAR, String.valueOf(ce.hr),
                        title, getString(R.string.star),
                        azEle[0], azEle[1], ce.apparentMagnitude, true));
            }
        }

        if (results.size() > SEARCH_RESULT_LIMIT)
        {
            return new ArrayList<>(results.subList(0, SEARCH_RESULT_LIMIT));
        }
        return results;
    }

    private SearchItem makeSearchItem(SearchItem.Kind kind, String refKey, String title,
                                      String category, double az, double ele,
                                      double mag, boolean hasMag)
    {
        String vis = ele >= 0
                ? getString(R.string.search_above_horizon, ele)
                : getString(R.string.search_below_horizon, ele);
        String subtitle = hasMag
                ? String.format(Locale.getDefault(), "%s · %.1f mag · %s", category, mag, vis)
                : String.format(Locale.getDefault(), "%s · %s", category, vis);
        return new SearchItem(kind, refKey, title, subtitle, az, ele, mag, hasMag);
    }

    private static boolean matchesAny(String qLower, String... candidates)
    {
        if (candidates == null)
        {
            return false;
        }
        for (String c : candidates)
        {
            if (c != null && c.toLowerCase(Locale.ROOT).contains(qLower))
            {
                return true;
            }
        }
        return false;
    }

    private static Integer parseHrQuery(String q)
    {
        if (q == null || q.isEmpty())
        {
            return null;
        }
        String s = q.startsWith("hr") ? q.substring(2).trim() : q;
        if (s.isEmpty() || s.length() > 5)
        {
            return null;
        }
        for (int i = 0; i < s.length(); ++i)
        {
            if (!Character.isDigit(s.charAt(i)))
            {
                return null;
            }
        }
        try
        {
            return Integer.parseInt(s);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    @Override
    public void onSearchItemSelected(SearchItem item, boolean openDetails)
    {
        if (item == null || mDrawArea == null)
        {
            return;
        }
        mDrawArea.focusOnTarget(item.azimuth, item.elevation, item.title);
        String msg = item.elevation >= 0
                ? getString(R.string.locate_toast_visible, item.title, item.azimuth, item.elevation)
                : getString(R.string.locate_toast_below, item.title, item.azimuth, item.elevation);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();

        if (openDetails)
        {
            ChartObject obj = resolveChartObjectForSearch(item);
            if (obj != null)
            {
                showObjectDetailsDialog(obj);
            }
        }
    }

    private ChartObject resolveChartObjectForSearch(SearchItem item)
    {
        if (item == null || mEngine == null)
        {
            return null;
        }
        switch (item.kind)
        {
            case SUN:
                return mEngine.createSunSnapshot();
            case MOON:
                return mEngine.createMoonSnapshot();
            case PLANET:
                if (Planet.sPlanets != null)
                {
                    for (Planet p : Planet.sPlanets)
                    {
                        if (p.mName.equals(item.refKey))
                        {
                            return mEngine.createPlanetSnapshot(p);
                        }
                    }
                }
                return null;
            case MESSIER:
                if (mMessierDb != null)
                {
                    for (MessierDb.Entry e : mMessierDb.get())
                    {
                        if (e.id.equals(item.refKey))
                        {
                            return mEngine.createMessierSnapshot(e);
                        }
                    }
                }
                return null;
            case STAR:
                try
                {
                    Catalog.Entry ce = mCatalog.get(Integer.parseInt(item.refKey));
                    return ce != null ? mEngine.createStarSnapshot(ce) : null;
                }
                catch (NumberFormatException e)
                {
                    return null;
                }
            default:
                return null;
        }
    }

    @Override
    public TonightSummary buildTonightSummary()
    {
        TonightSummary summary = new TonightSummary();
        if (mEngine == null || mSettings == null)
        {
            return summary;
        }
        boolean isChinese = mSettings.isChineseUi();
        String city = findNearestCityName(mEngine.getLatitude(), mEngine.getLongitude(), isChinese);
        String latStr = String.format(Locale.US, "%.1f°%s",
                Math.abs(mEngine.getLatitude()), mEngine.getLatitude() >= 0 ? "N" : "S");
        String lonStr = String.format(Locale.US, "%.1f°%s",
                Math.abs(mEngine.getLongitude()), mEngine.getLongitude() >= 0 ? "E" : "W");
        String datePart = Astro.formatCal(mSettings.getCurrentTime()).split(" ")[0];
        summary.headerText = (city != null && !city.isEmpty())
                ? (datePart + " · " + city + " " + latStr + " " + lonStr)
                : (datePart + " · " + latStr + " " + lonStr);

        // Sun & Twilight
        Sun sun = mEngine.createSunSnapshot();
        SearchItem sunItem = makeSearchItem(SearchItem.Kind.SUN, "Sun", sun.getText(),
                getString(R.string.sun), sun.getAzimuth(), sun.getElevation(),
                sun.getApparentMagnitude(), true);
        String sunRiseFull = mEngine.calcRiseSetSun(true, RiseSetType.RISE);
        String sunSetFull = mEngine.calcRiseSetSun(true, RiseSetType.SET);
        String duskFull = mEngine.calcRiseSetSun(true, RiseSetType.ASTRO_DUSK);
        String dawnFull = mEngine.calcRiseSetSun(true, RiseSetType.ASTRO_DAWN);
        summary.sunTarget = sunItem;
        summary.sunRiseShort = extractShortTime(sunRiseFull);
        summary.sunSetShort = extractShortTime(sunSetFull);
        summary.astroDuskShort = extractShortTime(duskFull);
        summary.astroDawnShort = extractShortTime(dawnFull);
        summary.sunRows.add(new TonightSummary.Row(
                getString(R.string.tonight_sun_rise_set),
                getString(R.string.rise) + ": " + sunRiseFull
                        + "\n" + getString(R.string.set) + ": " + sunSetFull,
                sunItem));
        summary.sunRows.add(new TonightSummary.Row(
                getString(R.string.tonight_astro_darkness),
                getString(R.string.astroDusk) + ": " + duskFull
                        + "\n" + getString(R.string.astroDawn) + ": " + dawnFull,
                null));

        // Moon
        Moon moon = mEngine.createMoonSnapshot();
        SearchItem moonItem = makeSearchItem(SearchItem.Kind.MOON, "Moon", moon.getText(),
                getString(R.string.moon), moon.getAzimuth(), moon.getElevation(),
                moon.getApparentMagnitude(), true);
        summary.moonTarget = moonItem;
        summary.moonPhaseName = getString(moon.getPhaseNameRes());
        summary.moonPhasePercent = moon.mPhase;
        summary.moonIsWaxing = moon.mIsWaxing;
        String moonRiseFull = mEngine.calcRiseMoon(true);
        String moonSetFull = mEngine.calcSetMoon(true);
        summary.moonRiseShort = extractShortTime(moonRiseFull);
        summary.moonSetShort = extractShortTime(moonSetFull);
        String moonStatus = moon.getElevation() >= 0
                ? getString(R.string.search_above_horizon, moon.getElevation())
                : getString(R.string.search_below_horizon, moon.getElevation());
        summary.moonRows.add(new TonightSummary.Row(
                summary.moonPhaseName + String.format(Locale.getDefault(), " (%.1f%%)", moon.mPhase),
                moonStatus + "\n"
                        + getString(R.string.rise) + ": " + moonRiseFull + "\n"
                        + getString(R.string.set) + ": " + moonSetFull + "\n"
                        + getString(R.string.nextFullMoon) + ": " + mEngine.nextFullMoon() + "\n"
                        + getString(R.string.nextNewMoon) + ": " + mEngine.nextNewMoon(),
                moonItem));

        // Planets
        if (Planet.sPlanets != null)
        {
            for (Planet p : Planet.sPlanets)
            {
                ChartPlanet cp = mEngine.createPlanetSnapshot(p);
                SearchItem pItem = makeSearchItem(SearchItem.Kind.PLANET, p.mName, cp.getText(),
                        getString(R.string.planet), cp.getAzimuth(), cp.getElevation(),
                        cp.getApparentMagnitude(), true);
                String vis = cp.getElevation() >= 0
                        ? (isChinese ? "地平以上" : "Above horizon")
                        : (isChinese ? "地平以下" : "Below horizon");
                String pRise = extractShortTime(mEngine.calcRise(p, true));
                String pSet = extractShortTime(mEngine.calcSet(p, true));
                String detail = String.format(Locale.getDefault(), "%.1f mag · %s · ↑ %s · ↓ %s",
                        cp.getApparentMagnitude(), vis, pRise, pSet);
                summary.planetRows.add(new TonightSummary.Row(cp.getText(), detail, pItem));
            }
        }

        // Featured bright Messier objects above 10 deg elevation
        if (mMessierDb != null)
        {
            ArrayList<ChartMessier> visibleDso = new ArrayList<>();
            for (MessierDb.Entry entry : mMessierDb.get())
            {
                ChartMessier cm = mEngine.createMessierSnapshot(entry);
                if (cm.getElevation() >= 10.0)
                {
                    visibleDso.add(cm);
                }
            }
            Collections.sort(visibleDso, Comparator.comparingDouble(ChartObject::getApparentMagnitude));
            int limit = Math.min(8, visibleDso.size());
            for (int i = 0; i < limit; ++i)
            {
                ChartMessier cm = visibleDso.get(i);
                MessierDb.Entry entry = cm.getEntry();
                SearchItem dsoItem = makeSearchItem(SearchItem.Kind.MESSIER, entry.id,
                        entry.getDisplayName(isChinese), cm.getTypeString(),
                        cm.getAzimuth(), cm.getElevation(), entry.apparentMagnitude, true);
                String detail = String.format(Locale.getDefault(), "%s · %.1f mag · %s: %.0f°  %s: %.0f°",
                        cm.getTypeString(), entry.apparentMagnitude,
                        getString(R.string.azimuth), cm.getAzimuth(),
                        getString(R.string.elevation), cm.getElevation());
                summary.messierRows.add(new TonightSummary.Row(entry.getDisplayName(isChinese), detail, dsoItem));
            }
        }

        return summary;
    }

    // ------------------------------------------------------------------------
    // Nearby Objects & Object Details
    // ------------------------------------------------------------------------

    public void showNearbyObjects(float chartX, float chartY)
    {
        ChartObject[] nearbyObjects = mEngine.findObjectsNear(chartX, chartY);
        Settings.instance().setNearbyObjects(nearbyObjects);
        ArrayList<String> nameArray = new ArrayList<>();
        for (ChartObject co : nearbyObjects)
        {
            nameArray.add(
                String.format(Locale.getDefault(), "%s;  %.1f mag",
                              co.getTextLong(), co.getApparentMagnitude()));
        }
        double[] azEle = mDrawArea.area2horizontal(chartX, chartY);
        Bundle data = new Bundle();
        data.putStringArrayList("nameArray", nameArray);
        data.putDouble("azimuth", azEle[0]);
        data.putDouble("elevation", azEle[1]);
        ObjectsNearbyDialog d = new ObjectsNearbyDialog();
        d.setArguments(data);
        d.show(getSupportFragmentManager(), "ObjectsNearbyDialog");
    }

    @Override
    public void showObjectDetails(int idx)
    {
        ChartObject[] nearby = (mSettings != null) ? mSettings.getNearbyObjects() : null;
        if (nearby == null || idx < 0 || idx >= nearby.length || nearby[idx] == null)
        {
            return;
        }
        showObjectDetailsDialog(nearby[idx]);
    }

    private void showObjectDetailsDialog(ChartObject chartObject)
    {
        Bundle data = new Bundle();
        ArrayList<String> links = new ArrayList<>();
        ArrayList<String> keys = new ArrayList<>();
        ArrayList<String> values = new ArrayList<>();
        keys.add(getString(R.string.type));
        values.add(String.valueOf(chartObject.getTypeString()));
        keys.add(getString(R.string.azimuth));
        values.add(String.format(Locale.getDefault(), "%.1f°", chartObject.getAzimuth()));
        keys.add(getString(R.string.elevation));
        values.add(String.format(Locale.getDefault(), "%.1f°", chartObject.getElevation()));
        keys.add(getString(R.string.apparent_magnitude));
        values.add(String.format(Locale.getDefault(), "%.1f mag", chartObject.getApparentMagnitude()));
        if (chartObject.getType() == ObjectType.STAR)
        {
            Catalog.Entry ce = ((Star) chartObject).getCatalogEntry();
            keys.add(getString(R.string.bayerFlamsteed));
            values.add(ce.bayerFlamsteed);
            keys.add(getString(R.string.brightStarCatalogue));
            values.add(String.format(Locale.US, "HR %d", ce.hr));
            if (ce.spectralType != null && !ce.spectralType.isEmpty())
            {
                keys.add(getString(R.string.spectral_type));
                values.add(ce.spectralType);
            }
            Double distLy = ce.getDistanceLightYears();
            if (distLy != null)
            {
                keys.add(getString(R.string.distance_light_years));
                values.add(getString(R.string.distance_ly_value, distLy));
            }
            keys.add(getString(R.string.RA));
            values.add(String.format(Locale.getDefault(), "%.4f h", ce.rightAscension));
            keys.add(getString(R.string.DEC));
            values.add(String.format(Locale.getDefault(), "%.4f°", ce.declination));
            keys.add(getString(R.string.riseUtc));
            values.add(mEngine.calcRise(ce, false));
            keys.add(getString(R.string.setUtc));
            values.add(mEngine.calcSet(ce, false));
            keys.add(getString(R.string.rise));
            values.add(mEngine.calcRise(ce, true));
            keys.add(getString(R.string.set));
            values.add(mEngine.calcSet(ce, true));
            links.add(String.format(Locale.US,
                    "<a href=\"https://simbad.u-strasbg.fr/simbad/sim-id?Ident=HR+%d\">&#8599; SIMBAD</a>",
                    ce.hr));
            links.add(String.format(Locale.US,
                    "<a href=\"https://m.wikidata.org/w/index.php?search=%%22HR+%d%%22\">&#8599; Wikidata</a>",
                    ce.hr));
        }
        else if (chartObject.getType() == ObjectType.DSO)
        {
            MessierDb.Entry me = ((ChartMessier) chartObject).getEntry();
            keys.add(getString(R.string.messier_id));
            values.add(me.id);
            keys.add(getString(R.string.RA));
            values.add(String.format(Locale.getDefault(), "%.4f h", me.rightAscension));
            keys.add(getString(R.string.DEC));
            values.add(String.format(Locale.getDefault(), "%.4f°", me.declination));
            keys.add(getString(R.string.riseUtc));
            values.add(mEngine.calcRise(me, false));
            keys.add(getString(R.string.setUtc));
            values.add(mEngine.calcSet(me, false));
            keys.add(getString(R.string.rise));
            values.add(mEngine.calcRise(me, true));
            keys.add(getString(R.string.set));
            values.add(mEngine.calcSet(me, true));
            if (me.wikidataId != null && !me.wikidataId.isEmpty())
            {
                links.add(String.format(Locale.US,
                        "<a href=\"https://m.wikidata.org/wiki/%s\">&#8599; Wikidata</a>",
                        me.wikidataId));
            }
        }
        else if (chartObject.getType() == ObjectType.PLANET)
        {
            Planet p = ((ChartPlanet) chartObject).getPlanet();
            keys.add(getString(R.string.helio_ecliptic_lat));
            values.add(String.format(Locale.getDefault(), "%.4f°", p.mHelio_lat));
            keys.add(getString(R.string.helio_ecliptic_lon));
            values.add(String.format(Locale.getDefault(), "%.4f°", p.mHelio_lon));
            keys.add(getString(R.string.distance_sun));
            values.add(String.format(Locale.getDefault(), "%.4f AU", p.mDistance_sun));
            keys.add(getString(R.string.geo_ecliptic_lat));
            values.add(String.format(Locale.getDefault(), "%.4f°", p.mEcliptic_lat));
            keys.add(getString(R.string.geo_ecliptic_lon));
            values.add(String.format(Locale.getDefault(), "%.4f°", p.mEcliptic_lon));
            keys.add(getString(R.string.distance_earth));
            values.add(String.format(Locale.getDefault(), "%.4f AU", p.mDistance_earth));
            keys.add(getString(R.string.RA));
            values.add(String.format(Locale.getDefault(), "%.4f°", p.mRa));
            keys.add(getString(R.string.DEC));
            values.add(String.format(Locale.getDefault(), "%.4f°", p.mDeclination));
            keys.add(getString(R.string.riseUtc));
            values.add(mEngine.calcRise(p, false));
            keys.add(getString(R.string.setUtc));
            values.add(mEngine.calcSet(p, false));
            keys.add(getString(R.string.rise));
            values.add(mEngine.calcRise(p, true));
            keys.add(getString(R.string.set));
            values.add(mEngine.calcSet(p, true));
            keys.add(getString(R.string.phase));
            values.add(String.format(Locale.getDefault(), "%.1f %%", p.mPhase));
            links.add(String.format(Locale.US,
                    "<a href=\"https://m.wikidata.org/wiki/%s\">&#8599; Wikidata</a>",
                    p.mWikidataId));
        }
        else if (chartObject.getType() == ObjectType.SUN)
        {
            Sun s = ((Sun) chartObject);
            keys.add(getString(R.string.geo_ecliptic_lat));
            values.add(String.format(Locale.getDefault(), "%.4f°", 0.0));
            keys.add(getString(R.string.geo_ecliptic_lon));
            values.add(String.format(Locale.getDefault(), "%.4f°", s.mEcliptic_lon));
            keys.add(getString(R.string.distance_earth));
            values.add(String.format(Locale.getDefault(), "%.4f AU", 1.0));
            keys.add(getString(R.string.RA));
            values.add(String.format(Locale.getDefault(), "%.4f°", s.mRa));
            keys.add(getString(R.string.DEC));
            values.add(String.format(Locale.getDefault(), "%.4f°", s.mDeclination));
            keys.add(getString(R.string.riseUtc));
            values.add(mEngine.calcRiseSetSun(false, RiseSetType.RISE));
            keys.add(getString(R.string.setUtc));
            values.add(mEngine.calcRiseSetSun(false, RiseSetType.SET));
            keys.add(getString(R.string.astroDawn));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.ASTRO_DAWN));
            keys.add(getString(R.string.nauticalDawn));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.NAUTICAL_DAWN));
            keys.add(getString(R.string.civilDawn));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.CIVIL_DAWN));
            keys.add(getString(R.string.rise));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.RISE));
            keys.add(getString(R.string.set));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.SET));
            keys.add(getString(R.string.civilDusk));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.CIVIL_DUSK));
            keys.add(getString(R.string.nauticalDusk));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.NAUTICAL_DUSK));
            keys.add(getString(R.string.astroDusk));
            values.add(mEngine.calcRiseSetSun(true, RiseSetType.ASTRO_DUSK));
            links.add(String.format(Locale.US,
                    "<a href=\"https://m.wikidata.org/wiki/%s\">&#8599; Wikidata</a>",
                    Sun.sWikidataId));
        }
        else if (chartObject.getType() == ObjectType.MOON)
        {
            Moon m = ((Moon) chartObject);
            keys.add(getString(R.string.riseUtc));
            values.add(mEngine.calcRiseMoon(false));
            keys.add(getString(R.string.setUtc));
            values.add(mEngine.calcSetMoon(false));
            keys.add(getString(R.string.rise));
            values.add(mEngine.calcRiseMoon(true));
            keys.add(getString(R.string.set));
            values.add(mEngine.calcSetMoon(true));
            keys.add(getString(R.string.distance_sun));
            values.add(String.format(Locale.getDefault(), "%.6f AU", m.mDistance_sun));
            keys.add(getString(R.string.distance_earth));
            values.add(String.format(Locale.getDefault(), "%.6f AU", m.mDistance_earth));
            keys.add(getString(R.string.phase));
            values.add(getString(m.getPhaseNameRes())
                    + String.format(Locale.getDefault(), " (%.1f %%)", m.mPhase));
            keys.add(getString(R.string.previousFullMoon));
            values.add(mEngine.prevFullMoon());
            keys.add(getString(R.string.previousNewMoon));
            values.add(mEngine.prevNewMoon());
            keys.add(getString(R.string.nextFullMoon));
            values.add(mEngine.nextFullMoon());
            keys.add(getString(R.string.nextNewMoon));
            values.add(mEngine.nextNewMoon());
            links.add(String.format(Locale.US,
                    "<a href=\"https://m.wikidata.org/wiki/%s\">&#8599; Wikidata</a>",
                    Moon.sWikidataId));
        }
        data.putString("name", chartObject.getText() != null ? chartObject.getText() : chartObject.getTextLong());
        String subText = chartObject.getTextLong();
        if (subText != null && subText.equals(chartObject.getText()))
        {
            subText = null;
        }
        data.putString("subtitle", subText);
        data.putString("typeBadge", chartObject.getTypeString());
        data.putBoolean("hasCoords", true);
        data.putDouble("azimuth", chartObject.getAzimuth());
        data.putDouble("elevation", chartObject.getElevation());

        if (chartObject.getType() == ObjectType.STAR)
        {
            Catalog.Entry ce = ((Star) chartObject).getCatalogEntry();
            int tint = (ce.bvColor != null) ? Star.bvToStarColor(ce.bvColor, false) : 0xFFFFD88A;
            data.putString("specimenKind", "STAR");
            data.putInt("glyphTint", tint);
            StringBuilder sb = new StringBuilder();
            if (ce.name != null && !ce.name.equals(chartObject.getText()))
            {
                sb.append(ce.name);
            }
            if (ce.bayerFlamsteed != null && !ce.bayerFlamsteed.isEmpty())
            {
                if (sb.length() > 0) sb.append(" · ");
                sb.append(ce.bayerFlamsteed);
            }
            if (sb.length() > 0) sb.append(" · ");
            sb.append("HR ").append(ce.hr);
            data.putString("subtitle", sb.toString());
        }
        else if (chartObject.getType() == ObjectType.DSO)
        {
            MessierDb.Entry me = ((ChartMessier) chartObject).getEntry();
            data.putString("specimenKind", "MESSIER");
            data.putInt("glyphTint", 0xFF9AC2E6);
            data.putString("subtitle", me.id + (me.nameEn != null && !me.nameEn.isEmpty() ? " · " + me.nameEn : ""));
        }
        else if (chartObject.getType() == ObjectType.PLANET)
        {
            Planet p = ((ChartPlanet) chartObject).getPlanet();
            boolean isSaturn = "Saturn".equalsIgnoreCase(p.mName);
            data.putString("specimenKind", isSaturn ? "RINGED_PLANET" : "PLANET");
            data.putInt("glyphTint", "Mars".equalsIgnoreCase(p.mName) ? 0xFFD96B4C : 0xFFE3B45A);
            data.putString("subtitle", p.mName);
        }
        else if (chartObject.getType() == ObjectType.SUN)
        {
            data.putString("specimenKind", "SUN");
            data.putInt("glyphTint", 0xFFFFC95C);
            data.putString("subtitle", "Sol");
        }
        else if (chartObject.getType() == ObjectType.MOON)
        {
            Moon m = (Moon) chartObject;
            data.putString("specimenKind", "MOON");
            data.putDouble("moonPhase", m.mPhase);
            data.putBoolean("moonWaxing", m.mIsWaxing);
            data.putString("subtitle", getString(m.getPhaseNameRes())
                    + String.format(Locale.getDefault(), " · %.0f%%", m.mPhase));
        }

        data.putStringArrayList("keys", keys);
        data.putStringArrayList("values", values);
        data.putStringArrayList("links", links);
        ObjectDetailsDialog d = new ObjectDetailsDialog();
        d.setArguments(data);
        d.show(getSupportFragmentManager(), "ObjectDetailsDialog");
    }

    private static String extractShortTime(String formatted)
    {
        if (formatted == null)
        {
            return "--:--";
        }
        String trimmed = formatted.trim();
        int sp = trimmed.indexOf(' ');
        if (sp >= 0 && sp + 1 < trimmed.length())
        {
            String rest = trimmed.substring(sp + 1).trim();
            if (rest.length() >= 5)
            {
                return rest.substring(0, 5);
            }
            return rest;
        }
        return trimmed;
    }
}
