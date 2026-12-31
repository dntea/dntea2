package com.focuslock.app

import android.app.Application
import com.focuslock.app.core.LockRepository

class FocusLockApp : Application() {

    lateinit var repository: LockRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LockRepository.getInstance(this)
    }
}
