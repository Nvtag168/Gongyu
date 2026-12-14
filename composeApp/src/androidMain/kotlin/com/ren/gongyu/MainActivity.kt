package com.ren.gongyu

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsRepository
import com.ren.gongyu.data.db.createArenDatabase
import com.ren.gongyu.ui.ArenApp
import com.ren.gongyu.ui.WeReadContext

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#F4F6F8")))
        enableEdgeToEdge()
        WeReadContext.appContext = applicationContext

        val database = createArenDatabase(applicationContext)
        val container = AppContainer(
            database = database,
            settingsRepository = SettingsRepository(applicationContext.settingsDataStore)
        )

        setContent {
            ArenApp(container)
        }
    }
}
