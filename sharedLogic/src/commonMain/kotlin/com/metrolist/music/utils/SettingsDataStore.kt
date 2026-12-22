package com.metrolist.music.utils

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/** Platform-backed preferences store using the same Preferences file format on each target. */
expect fun createSettingsDataStore(path: String? = null): DataStore<Preferences>
