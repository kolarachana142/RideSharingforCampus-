package app.ridesharing.s3652744.managerides

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.Ride
import app.ridesharing.s3652744.RideBackground
import app.ridesharing.s3652744.RideBlue
import app.ridesharing.s3652744.RideGray
import app.ridesharing.s3652744.RideText
import app.ridesharing.s3652744.SPData
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

fun firebaseSafeKey(value: String): String =
    android.util.Base64.encodeToString(
        value.trim().lowercase().toByteArray(Charsets.UTF_8),
        android.util.Base64.URL_SAFE or
                android.util.Base64.NO_WRAP or
                android.util.Base64.NO_PADDING
    )

@Composable
fun RideDetailsScreen(
    rideId: String,
    onBack: () -> Unit,
    onManageRequests: (String) -> Unit
) {
    val database = remember { FirebaseDatabase.getInstance().reference }
//    val userId = "user1@gmail.com"
    val context = LocalContext.current

    val userId= SPData.getUserEmail(context)
    val userName= SPData.getUserName(context)


//    val userName = "user1"


    var ride by remember { mutableStateOf<Ride?>(null) }
    var driverId by remember { mutableStateOf<String?>(null) }
    var rideStatus by remember { mutableStateOf("available") }
    var requestStatus by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRequesting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRequestConfirmation by remember { mutableStateOf(false) }

    var showRequestDialog by remember { mutableStateOf(false) }
    var passengerNameInput by remember(userId, userName) {
        mutableStateOf(userName)
    }
    var requestedSeats by remember { mutableStateOf("1") }

    DisposableEffect(rideId) {
        val rideRef = database.child("rides").child(rideId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    ride = null
                    errorMessage = "This ride is no longer available."
                    isLoading = false
                    return
                }

                val pickup = snapshot.child("pickup")
                    .getValue(String::class.java)
                val destination = snapshot.child("destination")
                    .getValue(String::class.java)

                val costValue = (
                        snapshot.child("costPerPassenger").value
                            ?: snapshot.child("cost").value
                        ) as? Number

                if (pickup == null || destination == null) {
                    errorMessage = "Ride details could not be loaded."
                    isLoading = false
                    return
                }

                ride = Ride(
                    pickup = pickup,
                    destination = destination,
                    date = snapshot.child("date")
                        .getValue(String::class.java).orEmpty(),
                    time = snapshot.child("time")
                        .getValue(String::class.java).orEmpty(),
                    seats = (snapshot.child("seats").value as? Number)
                        ?.toInt() ?: 0,
                    cost = BigDecimal.valueOf(costValue?.toDouble() ?: 0.0)
                        .setScale(2, RoundingMode.DOWN)
                        .toDouble(),
                    driverName = snapshot.child("driverName")
                        .getValue(String::class.java).orEmpty()
                )

                driverId = snapshot.child("driverId")
                    .getValue(String::class.java)
                rideStatus = snapshot.child("status")
                    .getValue(String::class.java) ?: "available"

                errorMessage = null
                isLoading = false
            }

            override fun onCancelled(error: DatabaseError) {
                errorMessage = error.message
                isLoading = false
            }
        }

        rideRef.addValueEventListener(listener)

        onDispose {
            rideRef.removeEventListener(listener)
        }
    }

    DisposableEffect(rideId, userId) {
        if (userId.isEmpty()) {
            requestStatus = null
            onDispose { }
        } else {
            val requestRef = database
                .child("rideRequests")
                .child(rideId)
                .child(firebaseSafeKey(userId))

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    requestStatus = snapshot.child("status")
                        .getValue(String::class.java)
                }

                override fun onCancelled(error: DatabaseError) {
                    errorMessage = error.message
                }
            }

            requestRef.addValueEventListener(listener)

            onDispose {
                requestRef.removeEventListener(listener)
            }
        }
    }

    val currentRide = ride
    val isOwnRide = userId != null && userId == driverId
    val canRequest = userId != null &&
            !isOwnRide &&
            rideStatus == "available" &&
            (currentRide?.seats ?: 0) > 0 &&
            requestStatus != "pending" &&
            requestStatus != "accepted"

    Scaffold(containerColor = RideBackground) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = RideBlue)
                }
            }

            currentRide == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = errorMessage ?: "Ride not found.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "Ride Details",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = RideText
                        )
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "${currentRide.pickup} → ${currentRide.destination}",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = RideText
                            )

                            HorizontalDivider(color = RideBackground)

                            RideDetailRow(
                                icon = { Icon(Icons.Default.Person, contentDescription = null) },
                                label = "Driver",
                                value = currentRide.driverName.ifBlank { "Student driver" }
                            )

                            RideDetailRow(
                                icon = { Icon(Icons.Default.Event, contentDescription = null) },
                                label = "Date",
                                value = currentRide.date
                            )

                            RideDetailRow(
                                icon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                                label = "Departure time",
                                value = currentRide.time
                            )

                            RideDetailRow(
                                icon = { Icon(Icons.Default.People, contentDescription = null) },
                                label = "Available seats",
                                value = currentRide.seats.toString()
                            )

                            RideDetailRow(
                                icon = {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null
                                    )
                                },
                                label = "Cost per passenger",
                                value = String.format(Locale.UK, "£%.2f", currentRide.cost)
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (userId == null) {
                        Text(
                            text = "Sign in to request a seat.",
                            color = RideGray,
                            fontSize = 13.sp
                        )
                    }

                    if (requestStatus == "pending") {
                        Text(
                            text = "Your seat request is waiting for the driver.",
                            color = RideBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (requestStatus == "accepted") {
                        Text(
                            text = "Your booking is confirmed.",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (requestStatus == "rejected") {
                        Text(
                            text = "Your previous request was declined. You can request again.",
                            color = RideGray,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = {

                            if (userId.isBlank()) {
                                errorMessage = "Sign in before requesting a seat."
                            } else {
                                errorMessage = null
                                passengerNameInput = userName
                                requestedSeats = "1"
                                showRequestDialog = true
                            }

                        },
                        enabled = canRequest && !isRequesting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RideBlue
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = when {
                                isRequesting -> "Sending request…"
                                isOwnRide -> "This is your ride"
                                rideStatus == "cancelled" -> "Ride cancelled"
                                currentRide.seats == 0 -> "No seats available"
                                requestStatus == "pending" -> "Request pending"
                                requestStatus == "accepted" -> "Booking confirmed"
                                else -> "Request a seat"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { onManageRequests(rideId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Passenger Requests")
                    }
                }
            }
        }
    }

    if (showRequestConfirmation) {
        AlertDialog(
            onDismissRequest = { showRequestConfirmation = false },
            title = { Text("Request sent") },
            text = {
                Text("The driver will need to accept your request before your seat is confirmed.")
            },
            confirmButton = {
                TextButton(onClick = { showRequestConfirmation = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showRequestDialog && currentRide != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isRequesting) showRequestDialog = false
            },
            title = { Text("Request a seat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "There are ${currentRide.seats} seat(s) available."
                    )

                    OutlinedTextField(
                        value = passengerNameInput,
                        onValueChange = { passengerNameInput = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = requestedSeats,
                        onValueChange = { input ->
                            val digits = input.filter(Char::isDigit)

                            requestedSeats = when {
                                digits.isEmpty() -> ""
                                digits.toIntOrNull() == null -> currentRide.seats.toString()
                                else -> digits
                                    .toInt()
                                    .coerceIn(1, currentRide.seats)
                                    .toString()
                            }
                        },
                        label = { Text("Number of seats") },
                        supportingText = {
                            Text("Maximum: ${currentRide.seats}")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMessage?.let { message ->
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
                    enabled = !isRequesting,
                    onClick = {
                        val seatCount = requestedSeats.toIntOrNull()

                        when {
                            passengerNameInput.isBlank() -> {
                                errorMessage = "Enter your name."
                            }

                            seatCount == null ||
                                    seatCount < 1 ||
                                    seatCount > currentRide.seats -> {
                                errorMessage =
                                    "Enter between 1 and ${currentRide.seats} seats."
                            }

                            else -> {
                                isRequesting = true
                                errorMessage = null

                                val requestData = mapOf(
                                    "rideId" to rideId,
                                    "passengerId" to userId,
                                    "passengerName" to passengerNameInput.trim(),
                                    "seatsRequested" to seatCount,
                                    "status" to "pending",
                                    "requestedAt" to System.currentTimeMillis()
                                )

                                database
                                    .child("rideRequests")
                                    .child(rideId)
                                    .child(firebaseSafeKey(userId))
                                    .setValue(requestData)
                                    .addOnSuccessListener {
                                        isRequesting = false
                                        showRequestDialog = false
                                        showRequestConfirmation = true
                                    }
                                    .addOnFailureListener { error ->
                                        isRequesting = false
                                        errorMessage = error.localizedMessage
                                            ?: "Could not send your request."
                                    }
                            }
                        }
                    }
                ) {
                    Text(if (isRequesting) "Submitting…" else "Submit request")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isRequesting,
                    onClick = { showRequestDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RideDetailRow(
    icon: @Composable () -> Unit,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides RideBlue
        ) {
            icon()
        }

        Column(Modifier.padding(start = 12.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = RideGray
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = RideText
            )
        }
    }
}