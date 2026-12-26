package app.ridesharing.s3652744.managerides

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.LocationDropdownField
import app.ridesharing.s3652744.Ride
import app.ridesharing.s3652744.RideBackground
import app.ridesharing.s3652744.RideBlue
import app.ridesharing.s3652744.RideGray
import app.ridesharing.s3652744.RideItem
import app.ridesharing.s3652744.RideText
import app.ridesharing.s3652744.SPData
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class PostedRide(
    val id: String,
    val ride: Ride,
    val status: String,
    val createdAt: Long
)

@Composable
fun MyRidesScreen(
    onBack: () -> Unit,
    onRideClick: (String) -> Unit
) {

    val context=LocalContext.current
    val userId= SPData.getUserEmail(context)

    var postedRides by remember { mutableStateOf<List<PostedRide>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var editingRide by remember { mutableStateOf<PostedRide?>(null) }
    var rideToCancel by remember { mutableStateOf<PostedRide?>(null) }
    var isSavingAction by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(userId) {
        if (userId.isEmpty()) {
            isLoading = false
            errorMessage = "Sign in to view the rides you have offered."
            onDispose { }
        } else {
            isLoading = true
            errorMessage = null

            val query: Query = FirebaseDatabase.getInstance()
                .reference
                .child("rides")
                .orderByChild("driverId")
                .equalTo(userId)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    postedRides = snapshot.children.mapNotNull { rideSnapshot ->
                        val rideId = rideSnapshot.key ?: return@mapNotNull null

                        val pickup = rideSnapshot.child("pickup")
                            .getValue(String::class.java) ?: return@mapNotNull null

                        val destination = rideSnapshot.child("destination")
                            .getValue(String::class.java) ?: return@mapNotNull null

                        val costValue = (
                                rideSnapshot.child("costPerPassenger").value
                                    ?: rideSnapshot.child("cost").value
                                ) as? Number

                        val ride = Ride(
                            pickup = pickup,
                            destination = destination,
                            date = rideSnapshot.child("date")
                                .getValue(String::class.java).orEmpty(),
                            time = rideSnapshot.child("time")
                                .getValue(String::class.java).orEmpty(),
                            seats = (rideSnapshot.child("seats").value as? Number)
                                ?.toInt() ?: 0,
                            cost = BigDecimal.valueOf(costValue?.toDouble() ?: 0.0)
                                .setScale(2, RoundingMode.DOWN)
                                .toDouble(),
                            driverName = rideSnapshot.child("driverName")
                                .getValue(String::class.java).orEmpty()
                        )

                        PostedRide(
                            id = rideId,
                            ride = ride,
                            status = rideSnapshot.child("status")
                                .getValue(String::class.java) ?: "available",
                            createdAt = (rideSnapshot.child("createdAt").value as? Number)
                                ?.toLong() ?: 0L
                        )
                    }.sortedByDescending { it.createdAt }

                    isLoading = false
                    errorMessage = null
                }

                override fun onCancelled(error: DatabaseError) {
                    isLoading = false
                    errorMessage = error.message
                }
            }

            query.addValueEventListener(listener)

            onDispose {
                query.removeEventListener(listener)
            }
        }
    }

    Scaffold(containerColor = RideBackground) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }

                Column {
                    Text(
                        text = "My Rides",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = RideText
                    )
                    Text(
                        text = "Rides you have offered",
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
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }

                postedRides.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 60.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = RideBlue,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "You haven’t offered any rides yet",
                            fontWeight = FontWeight.Bold,
                            color = RideText
                        )
                        Text(
                            text = "Your posted rides will appear here.",
                            color = RideGray,
                            fontSize = 13.sp
                        )
                    }
                }

                else -> {
                    Text(
                        text = "${postedRides.size} ride${if (postedRides.size == 1) "" else "s"}",
                        color = RideGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    actionError?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(postedRides, key = { it.id }) { postedRide ->
                            val canManage = postedRide.status != "cancelled"

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Status: ${postedRide.status.replaceFirstChar { it.uppercase() }}",
                                    color = RideBlue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                RideItem(
                                    ride = postedRide.ride,
                                    onClick = { onRideClick(postedRide.id) }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            actionError = null
                                            editingRide = postedRide
                                        },
                                        enabled = canManage,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Edit")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            actionError = null
                                            rideToCancel = postedRide
                                        },
                                        enabled = canManage,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        )
                                    ) {
                                        Text("Cancel Ride")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingRide?.let { postedRide ->
        EditRideDialog(
            postedRide = postedRide,
            isSaving = isSavingAction,
            onDismiss = {
                if (!isSavingAction) editingRide = null
            },
            onSave = { updates ->
                isSavingAction = true
                actionError = null

                FirebaseDatabase.getInstance()
                    .reference
                    .child("rides")
                    .child(postedRide.id)
                    .updateChildren(updates)
                    .addOnSuccessListener {
                        isSavingAction = false
                        editingRide = null
                    }
                    .addOnFailureListener { error ->
                        isSavingAction = false
                        actionError = error.localizedMessage
                            ?: "Could not update this ride."
                    }
            }
        )
    }

    rideToCancel?.let { postedRide ->
        AlertDialog(
            onDismissRequest = {
                if (!isSavingAction) rideToCancel = null
            },
            title = { Text("Cancel this ride?") },
            text = {
                Text("It will no longer be available to other students.")
            },
            confirmButton = {
                TextButton(
                    enabled = !isSavingAction,
                    onClick = {
                        isSavingAction = true
                        actionError = null

                        FirebaseDatabase.getInstance()
                            .reference
                            .child("rides")
                            .child(postedRide.id)
                            .updateChildren(
                                mapOf(
                                    "status" to "cancelled",
                                    "cancelledAt" to System.currentTimeMillis()
                                )
                            )
                            .addOnSuccessListener {
                                isSavingAction = false
                                rideToCancel = null
                            }
                            .addOnFailureListener { error ->
                                isSavingAction = false
                                actionError = error.localizedMessage
                                    ?: "Could not cancel this ride."
                            }
                    }
                ) {
                    Text(if (isSavingAction) "Cancelling…" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingAction,
                    onClick = { rideToCancel = null }
                ) {
                    Text("Keep Ride")
                }
            }
        )
    }
}

@Composable
private fun EditRideDialog(
    postedRide: PostedRide,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any>) -> Unit
) {
    var pickup by remember(postedRide.id) {
        mutableStateOf(postedRide.ride.pickup)
    }
    var destination by remember(postedRide.id) {
        mutableStateOf(postedRide.ride.destination)
    }
    var date by remember(postedRide.id) {
        mutableStateOf(postedRide.ride.date)
    }
    var time by remember(postedRide.id) {
        mutableStateOf(postedRide.ride.time)
    }
    var seats by remember(postedRide.id) {
        mutableStateOf(postedRide.ride.seats.toString())
    }
    var cost by remember(postedRide.id) {
        mutableStateOf(postedRide.ride.cost.toString())
    }
    var validationError by remember(postedRide.id) {
        mutableStateOf<String?>(null)
    }

    val context = LocalContext.current

    val calendar = remember { Calendar.getInstance() }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.UK)
    }

    AlertDialog(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        },
        title = { Text("Edit offered ride") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
//                OutlinedTextField(
//                    value = pickup,
//                    onValueChange = { pickup = it },
//                    label = { Text("Starting location") },
//                    singleLine = true
//                )

                LocationDropdownField(
                    label = "Starting Location",
                    value = pickup,
                    onValueChange = { pickup = it },
                    leadingIcon = {
                        Icon(Icons.Default.MyLocation, contentDescription = null)
                    }
                )
//                OutlinedTextField(
//                    value = destination,
//                    onValueChange = { destination = it },
//                    label = { Text("Destination") },
//                    singleLine = true
//                )
                LocationDropdownField(
                    label = "Destination",
                    value = destination,
                    onValueChange = { destination = it },
                    leadingIcon = {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                    }
                )
                PickerField(
                    label = "Travel date",
                    value = date,
                    placeholder = "Choose date",
                    icon = {
                        Icon(Icons.Default.CalendarToday, contentDescription = null)
                    },
                    onClick = {
                        val picker = DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                val selectedDate = Calendar.getInstance().apply {
                                    set(year, month, day)
                                }
                                date = dateFormat.format(selectedDate.time)
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        )
                        picker.datePicker.minDate = System.currentTimeMillis()
                        picker.show()
                    }
                )
                PickerField(
                    label = "Departure time",
                    value = time,
                    placeholder = "Choose time",
                    icon = {
                        Icon(Icons.Default.Schedule, contentDescription = null)
                    },
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                time = String.format(
                                    Locale.UK,
                                    "%02d:%02d",
                                    hour,
                                    minute
                                )
                            },
                            calendar.get(Calendar.HOUR_OF_DAY),
                            calendar.get(Calendar.MINUTE),
                            true
                        ).show()
                    }
                )
                OutlinedTextField(
                    value = seats,
                    onValueChange = { seats = it.filter(Char::isDigit) },
                    label = { Text("Available seats") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter(Char::isDigit) },
                    label = { Text("Cost per passenger (£)") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )

                validationError?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val seatCount = seats.toIntOrNull()
                    val rideCost = cost.toIntOrNull()

                    validationError = when {
                        pickup.isBlank() || destination.isBlank() ->
                            "Enter both locations."
                        pickup.equals(destination, ignoreCase = true) ->
                            "Locations must be different."
                        date.isBlank() || time.isBlank() ->
                            "Enter the date and departure time."
                        seatCount == null || seatCount < 1 ->
                            "Enter at least one available seat."
                        rideCost == null || rideCost < 0 ->
                            "Enter a valid cost."
                        else -> null
                    }

                    if (validationError == null && seatCount != null && rideCost != null) {
                        onSave(
                            mapOf(
                                "pickup" to pickup.trim(),
                                "destination" to destination.trim(),
                                "date" to date.trim(),
                                "time" to time.trim(),
                                "seats" to seatCount,
                                "cost" to rideCost
                            )
                        )
                    }
                }
            ) {
                Text(if (isSaving) "Saving…" else "Save changes")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text("Close")
            }
        }
    )
}