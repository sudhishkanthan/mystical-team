package com.example

import android.app.Application
import com.example.data.database.AppDatabase
import com.example.data.firebase.FirestoreMysticalRepository
import com.example.data.repository.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class MysticalApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob())

    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val firestoreRepository by lazy { FirestoreMysticalRepository(this) }
    val repository by lazy { AppRepository(database.appDao(), firestoreRepository = firestoreRepository) }
}
