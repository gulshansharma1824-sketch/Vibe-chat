package com.example.di

import android.content.Context
import com.example.R
import com.example.ai.GeminiVibeService
import com.example.data.remote.FirestoreVibeSnapRepository
import com.example.data.repository.VibeSnapRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
  private val appContext: Context = context.applicationContext

  val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
    appContext.getString(R.string.firestore_database_id)
  )

  val geminiService: GeminiVibeService = GeminiVibeService()

  fun createRepository(user: FirebaseUser): VibeSnapRepository = FirestoreVibeSnapRepository(
    db = firestore,
    userId = user.uid,
    userDisplayName = user.displayName,
    userEmail = user.email,
  )
}
