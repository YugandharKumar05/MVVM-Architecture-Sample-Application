package com.example.murphiai

import CharacterDetailScreen
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.murphiai.data.network.ApiService
import com.example.murphiai.data.repository.CharacterRepository
import com.example.murphiai.ui.theme.screen.CharacterListScreen
import com.example.murphiai.ui.theme.viewmodel.CharacterViewModel
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }

        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://rickandmortyapi.com/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()

        val apiService = retrofit.create(ApiService::class.java)
        val repository = CharacterRepository(apiService)
        val viewModel = CharacterViewModel(repository)

        setContent {
            AppNav(viewModel)
        }
    }
}

@Composable
fun AppNav(viewModel: CharacterViewModel) {
    val navController = rememberNavController()
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = "list") {
            composable(route = "list") {
                CharacterListScreen(viewModel = viewModel, onCharacterClick = { characterId ->
                    navController.navigate("detail/$characterId")
                })
            }
            composable(
                route = "detail/{characterId}",
                arguments = listOf(navArgument("characterId") { type = NavType.IntType })
            ) { backStackEntry ->
                val characterId = backStackEntry.arguments?.getInt("characterId") ?: return@composable
                CharacterDetailScreen(characterId = characterId)
            }
        }
    }
}
