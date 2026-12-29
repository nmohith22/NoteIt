package com.noteit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.noteit.app.data.NoteRepository
import com.noteit.app.ui.NoteItApp

class MainActivity : ComponentActivity() {
    private lateinit var repository: NoteRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        repository = NoteRepository(this)
        setContent {
            NoteItApp(repository = repository)
        }
    }

    override fun onDestroy() {
        repository.close()
        super.onDestroy()
    }
}
