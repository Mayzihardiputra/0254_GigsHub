package com.example.gigshub

import android.app.Application
import com.example.gigshub.di.AppContainer

/** Titik awal aplikasi; menyimpan AppContainer agar bisa diakses dari seluruh layar. */
class GigsHubApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
