package com.vipuljha.brim.testing

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.vipuljha.brim.data.database.BrimDatabase

fun inMemoryDatabase(): BrimDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BrimDatabase::class.java).build()
