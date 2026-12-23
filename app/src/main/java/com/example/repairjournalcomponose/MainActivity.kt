package com.example.repairjournalcomponose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.example.repairjournalcomponose.data.AppDatabase
import com.example.repairjournalcomponose.data.AuthRepository
import com.example.repairjournalcomponose.data.AuthSessionStore
import com.example.repairjournalcomponose.data.BoopFaceSettingsStore
import com.example.repairjournalcomponose.data.TicketRepository
import com.example.repairjournalcomponose.ui.navigation.AppNavigation
import com.example.repairjournalcomponose.ui.theme.RepairJournalComponoseTheme
import com.example.repairjournalcomponose.viewmodel.AuthViewModel
import com.example.repairjournalcomponose.viewmodel.TicketViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getDatabase(applicationContext)
        val ticketRepo = TicketRepository(db.ticketDao())
        val authRepo = AuthRepository(db.userDao())
        val sessionStore = AuthSessionStore(applicationContext)
        val boopFaceStore = BoopFaceSettingsStore(applicationContext)

        val ticketViewModel = ViewModelProvider(
            this,
            TicketViewModel.provideFactory(ticketRepo)
        )[TicketViewModel::class.java]

        val authViewModel = ViewModelProvider(
            this,
            AuthViewModel.provideFactory(authRepo, sessionStore)
        )[AuthViewModel::class.java]

        setContent {
            RepairJournalComponoseTheme {
                AppNavigation(
                    ticketViewModel = ticketViewModel,
                    authViewModel = authViewModel,
                    boopFaceStore = boopFaceStore
                )
            }
        }
    }
}
