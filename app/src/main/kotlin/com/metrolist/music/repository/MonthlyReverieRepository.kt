package com.metrolist.music.repository

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate as SharedLocalDate

@Singleton
class MonthlyReverieRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    database: MusicDatabase,
) {
    private val seenMonthsKey = stringSetPreferencesKey("reverie_seen_home_months")
    private val today = MutableStateFlow(LocalDate.now().toSharedDate())
    private val sharedStore = MonthlyReverieStore(
        database = database,
        today = today,
        installationDate = installationDate(context).toSharedDate(),
        contentFilters = context.dataStore.data.map { preferences ->
            ReverieContentFilters(
                hideVideo = preferences[HideVideoSongsKey] ?: false,
                hideExplicit = preferences[HideExplicitKey] ?: false,
            )
        },
        seenMonths = context.dataStore.data.map { preferences ->
            preferences[seenMonthsKey].orEmpty()
        },
        persistSeenMonth = { month ->
            context.dataStore.edit { preferences ->
                preferences[seenMonthsKey] = preferences[seenMonthsKey].orEmpty() + month
            }
        },
    )

    val listeningMonths = sharedStore.listeningMonths
        .map { months -> months.map { YearMonth.of(it.year, it.month) } }
        .distinctUntilChanged()

    val firstFullMonth = sharedStore.firstFullMonth
        .map { YearMonth.of(it.year, it.month) }
        .distinctUntilChanged()

    val completedMonths = sharedStore.completedMonths
        .map { months -> months.map { YearMonth.of(it.year, it.month) } }
        .distinctUntilChanged()

    val availableMonths = completedMonths

    val homeMonth = sharedStore.homeMonth
        .map { month -> month?.let { YearMonth.of(it.year, it.month) } }
        .distinctUntilChanged()

    init {
        (context.applicationContext as Application).registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                private val startedActivities = mutableSetOf<Activity>()

                override fun onActivityStarted(activity: Activity) {
                    startedActivities.add(activity)
                }

                override fun onActivityResumed(activity: Activity) {
                    startedActivities.add(activity)
                    today.value = LocalDate.now().toSharedDate()
                }

                override fun onActivityStopped(activity: Activity) {
                    startedActivities.remove(activity)
                    // Keep the card during navigation and rotation; retire it when the app closes.
                    if (startedActivities.isEmpty() && !activity.isChangingConfigurations) {
                        sharedStore.clearSession()
                    }
                }

                override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    suspend fun markHomeSeen(month: YearMonth) {
        sharedStore.markHomeSeen(com.metrolist.music.models.ReverieMonth(month.year, month.monthValue))
    }

    private fun installationDate(context: Context): LocalDate =
        Instant.ofEpochMilli(
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime,
        ).atZone(ZoneId.systemDefault()).toLocalDate()
}

private fun LocalDate.toSharedDate() = SharedLocalDate(year, monthValue, dayOfMonth)
