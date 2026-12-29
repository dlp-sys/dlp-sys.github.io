package com.movie.ticket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.movie.ticket.ui.navigation.AppRoot
import com.movie.ticket.ui.theme.MovieTicketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MovieTicketTheme {
                AppRoot()
            }
        }
    }
}
