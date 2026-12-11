package com.crossthreads.bible

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.ui.navigation.MainScreen
import com.crossthreads.bible.ui.reader.BibleAudioController

class MainActivity : ComponentActivity() {

    private lateinit var audioController: BibleAudioController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BibleRepository.init(applicationContext)
        enableEdgeToEdge()

        @Suppress("DEPRECATION")
        audioController = (lastCustomNonConfigurationInstance as? BibleAudioController)
            ?: BibleAudioController(applicationContext)

        val extraBookId = intent?.getStringExtra("extra_book_id")
        val extraChapter = intent?.getIntExtra("extra_chapter", -1)?.takeIf { it > 0 }
        val extraVerse = intent?.getIntExtra("extra_verse", -1)?.takeIf { it > 0 }

        setContent {
            MainScreen(
                audioController = audioController,
                initialBookId = extraBookId,
                initialChapter = extraChapter,
                initialVerse = extraVerse
            )
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onRetainCustomNonConfigurationInstance(): Any {
        return audioController
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && !isChangingConfigurations) {
            audioController.shutdown()
        }
    }
}
