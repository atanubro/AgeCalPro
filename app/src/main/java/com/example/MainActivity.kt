package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.notifications.BirthdayReminderScheduler
import com.example.ui.AgeCalcProApp
import com.example.ui.AgeCalcViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AgeCalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BirthdayReminderScheduler.ensureNotificationChannel(this)
        setContent {
            AgeCalcProApp(viewModel = viewModel)
        }
    }
}
