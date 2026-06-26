package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.MillerDatabase
import com.example.data.repository.MillerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MillerApplication : Application() {

    lateinit var database: MillerDatabase
    lateinit var repository: MillerRepository

    override fun onCreate() {
        super.onCreate()

        // Initialize Room Database
        database = Room.databaseBuilder(
            applicationContext,
            MillerDatabase::class.java,
            "miller_db"
        )
        .fallbackToDestructiveMigration()
        .build()

        // Initialize Repository
        repository = MillerRepository(database.millerDao())

        // Seed Initial Data (e.g., Owner account, initial posts, messages, and high scores)
        CoroutineScope(Dispatchers.IO).launch {
            repository.seedInitialDataIfEmpty()
        }
    }
}
