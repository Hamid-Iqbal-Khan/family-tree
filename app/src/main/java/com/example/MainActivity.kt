package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.db.FamilyTreeDatabase
import com.example.data.repository.FamilyTreeRepository
import com.example.ui.FamilyTreeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.FamilyTreeViewModel
import com.example.ui.viewmodel.FamilyTreeViewModelFactory

class MainActivity : ComponentActivity() {

  private val viewModel: FamilyTreeViewModel by viewModels {
    val database = FamilyTreeDatabase.getInstance(applicationContext)
    val repository = FamilyTreeRepository(database.familyMemberDao())
    FamilyTreeViewModelFactory(repository)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          FamilyTreeScreen(viewModel = viewModel)
        }
      }
    }
  }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Android") }
}

