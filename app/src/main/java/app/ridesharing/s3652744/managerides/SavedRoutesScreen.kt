package app.ridesharing.s3652744.managerides

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.RideBlue
import app.ridesharing.s3652744.RideGray
import app.ridesharing.s3652744.RideText
import com.google.android.material.datepicker.MaterialDatePicker.Builder.datePicker
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class SavedRouteSelection(
    val id: String,
    val pickup: String,
    val destination: String
)

@Composable
fun SavedRoutesScreen(
    userId: String,
    onBack: () -> Unit,
    onFindRides: (
        pickup: String,
        destination: String,
        date: String
    ) -> Unit
) {
    val context = LocalContext.current
    val userKey = remember(userId) { savedRouteUserKey(userId) }
    val calendar = remember { Calendar.getInstance() }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.UK)
    }

    var routes by remember { mutableStateOf<List<SavedRouteSelection>>(emptyList()) }
    var selectedRouteId by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(userId) {
        if (userId.isBlank()) {
            isLoading = false
            errorMessage = "Sign in to view saved routes."
            onDispose { }
        } else {
            val routesRef = FirebaseDatabase.getInstance()
                .reference
                .child("savedRoutes")
                .child(userKey)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    routes = snapshot.children.mapNotNull { item ->
                        val id = item.key ?: return@mapNotNull null
                        val pickup = item.child("pickup")
                            .getValue(String::class.java)
                            ?: return@mapNotNull null
                        val destination = item.child("destination")
                            .getValue(String::class.java)
                            ?: return@mapNotNull null

                        SavedRouteSelection(id, pickup, destination)
                    }

                    isLoading = false
                    errorMessage = null
                }

                override fun onCancelled(error: DatabaseError) {
                    isLoading = false
                    errorMessage = error.message
                }
            }

            routesRef.addValueEventListener(listener)

            onDispose {
                routesRef.removeEventListener(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }

            Column {
                Text(
                    text = "Saved Routes",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = RideText
                )
                Text(
                    text = "Select a route and choose your travel date",
                    fontSize = 13.sp,
                    color = RideGray
                )
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = RideBlue)
                }
            }

            errorMessage != null -> {
                Text(
                    text = errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
            }

            routes.isEmpty() -> {
                Text(
                    text = "No saved routes yet. Save a route from Available Rides.",
                    color = RideGray,
                    modifier = Modifier.padding(top = 20.dp)
                )
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(routes, key = { it.id }) { route ->
                        val isSelected = selectedRouteId == route.id

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${route.pickup} → ${route.destination}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = RideText
                                )

                                OutlinedButton(
                                    onClick = {
                                        selectedRouteId =
                                            if (isSelected) null else route.id
                                        selectedDate = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isSelected) "Close" else "Select route")
                                }

                                if (isSelected) {
                                    OutlinedButton(
                                        onClick = {
                                            DatePickerDialog(
                                                context,
                                                { _, year, month, day ->
                                                    val date = Calendar.getInstance().apply {
                                                        set(year, month, day)
                                                    }
                                                    selectedDate =
                                                        dateFormat.format(date.time)
                                                },
                                                calendar.get(Calendar.YEAR),
                                                calendar.get(Calendar.MONTH),
                                                calendar.get(Calendar.DAY_OF_MONTH)
                                            ).apply {
                                                datePicker.minDate =
                                                    System.currentTimeMillis()
                                            }.show()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            Icons.Default.CalendarToday,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            selectedDate.ifBlank {
                                                "Choose travel date"
                                            }
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            onFindRides(
                                                route.pickup,
                                                route.destination,
                                                selectedDate
                                            )
                                        },
                                        enabled = selectedDate.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RideBlue
                                        )
                                    ) {
                                        Text("Find rides")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}



private fun savedRouteUserKey(userId: String): String =
    android.util.Base64.encodeToString(
        userId.trim().lowercase().toByteArray(Charsets.UTF_8),
        android.util.Base64.URL_SAFE or
                android.util.Base64.NO_WRAP or
                android.util.Base64.NO_PADDING
    )