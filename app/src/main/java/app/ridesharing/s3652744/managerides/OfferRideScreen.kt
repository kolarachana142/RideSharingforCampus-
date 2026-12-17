package app.ridesharing.s3652744.managerides

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.LocationDropdownField
import app.ridesharing.s3652744.RideBlue
import app.ridesharing.s3652744.RideGray
import app.ridesharing.s3652744.RideText
//import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun OfferRideScreen(
    onBack: () -> Unit,
    onRidePublished: (String) -> Unit
) {
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.UK)
    }

//    var driverName by remember {
//        mutableStateOf(
//            FirebaseAuth.getInstance().currentUser?.displayName
//                ?: FirebaseAuth.getInstance().currentUser?.email?.substringBefore("@")
//                ?: ""
//        )
//    }

    var driverName = "User1"

    var pickup by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var travelDate by remember { mutableStateOf("") }
    var departureTime by remember { mutableStateOf("") }
    var availableSeats by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var totalTripCost by remember { mutableStateOf("") }

    val seatCount = availableSeats.toIntOrNull() ?: 0
    val totalCostValue = totalTripCost.toDoubleOrNull() ?: 0.0

// Split the cost between the driver and all available passenger seats.
    val estimatedCostPerPassenger =
        if (seatCount > 0) totalCostValue / (seatCount + 1) else 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }

            Column(Modifier.padding(start = 8.dp, top = 8.dp)) {
                Text(
                    text = "Offer a Ride",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = RideText
                )
                Text(
                    text = "Share your journey to or from Teesside.",
                    fontSize = 13.sp,
                    color = RideGray
                )
            }
        }

        OutlinedTextField(
            value = driverName,
            onValueChange = { driverName = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your name") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )


        LocationDropdownField(
            label = "Pickup Location",
            value = pickup,
            onValueChange = { pickup = it },
            leadingIcon = {
                Icon(Icons.Default.MyLocation, contentDescription = null)
            }
        )


        LocationDropdownField(
            label = "Drop Location",
            value = destination,
            onValueChange = { destination = it },
            leadingIcon = {
                Icon(Icons.Default.LocationOn, contentDescription = null)
            }
        )

        PickerField(
            label = "Travel date",
            value = travelDate,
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
                        travelDate = dateFormat.format(selectedDate.time)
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
            value = departureTime,
            placeholder = "Choose time",
            icon = {
                Icon(Icons.Default.Schedule, contentDescription = null)
            },
            onClick = {
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        departureTime = String.format(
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
            value = availableSeats,
            onValueChange = { availableSeats = it.filter(Char::isDigit) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Available seats") },
            leadingIcon = {
                Icon(Icons.Default.People, contentDescription = null)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

//        OutlinedTextField(
//            value = cost,
//            onValueChange = { cost = it.filter(Char::isDigit) },
//            modifier = Modifier.fillMaxWidth(),
//            label = { Text("Cost per passenger (£)") },
//            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
//            singleLine = true,
//            shape = RoundedCornerShape(10.dp)
//        )

        OutlinedTextField(
            value = totalTripCost,
            onValueChange = { totalTripCost = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Total estimated trip cost (£)") },
            placeholder = { Text("e.g. 18.00") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            ),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        if (seatCount > 0 && totalCostValue > 0.0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE8EDFF)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Estimated cost per person",
                        color = RideGray,
                        fontSize = 13.sp
                    )
                    Text(
                        text = formatGBP(estimatedCostPerPassenger),
                        color = RideBlue,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Split between you and $seatCount available seat(s)",
                        color = RideGray,
                        fontSize = 12.sp
                    )
                }
            }
        }

        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = {
//                val user = FirebaseAuth.getInstance().currentUser
                val user = "user1@gmail.com"

//                val seatsValue = availableSeats.toIntOrNull()
//                val costValue = cost.toIntOrNull()

//                seatsValue == null || seatsValue < 1 ->
//                "Enter at least one available seat."
//                costValue == null || costValue < 0 ->
//                "Enter a valid cost per passenger."

                val seatsValue = availableSeats.toIntOrNull()
                val totalCostValue = totalTripCost.toDoubleOrNull()

                errorMessage = when {
                    user == null ->
                        "Please sign in before offering a ride."
                    driverName.isBlank() ->
                        "Enter your name."
                    pickup.isBlank() || destination.isBlank() ->
                        "Enter both starting location and destination."
                    pickup.equals(destination, ignoreCase = true) ->
                        "Starting location and destination must be different."
                    travelDate.isBlank() || departureTime.isBlank() ->
                        "Choose the travel date and departure time."
                    seatsValue == null || seatsValue < 1 ->
                        "Enter at least one available seat."
                    totalCostValue == null || totalCostValue <= 0.0 ->
                        "Enter a valid total trip cost."
                    else -> null
                }

                if (errorMessage == null && user != null && seatsValue != null && totalCostValue != null) {
                    isSaving = true

                    val rideRef = FirebaseDatabase.getInstance()
                        .reference
                        .child("rides")
                        .push()

                    val rideId = rideRef.key

                    if (rideId == null) {
                        isSaving = false
                        errorMessage = "Could not create a ride ID. Please try again."
                    } else {

                        val costPerPassenger =
                            totalCostValue!! / (seatsValue!! + 1)

                        val rideData = mapOf(
                            "driverId" to user,
                            "driverName" to driverName.trim(),
                            "pickup" to pickup.trim(),
                            "destination" to destination.trim(),
                            "date" to travelDate,
                            "time" to departureTime,
                            "seats" to seatsValue,
                            "totalCost" to totalCostValue,
                            "costPerPassenger" to costPerPassenger,
                            "cost" to costPerPassenger,
                            "status" to "available",
                            "createdAt" to System.currentTimeMillis()
                        )

//                        val rideData = mapOf(
//                            "driverId" to user,
//                            "driverName" to driverName.trim(),
//                            "pickup" to pickup.trim(),
//                            "destination" to destination.trim(),
//                            "date" to travelDate,
//                            "time" to departureTime,
//                            "seats" to seatsValue,
//                            "cost" to costValue,
//                            "status" to "available",
//                            "createdAt" to System.currentTimeMillis()
//                        )

                        rideRef.setValue(rideData)
                            .addOnSuccessListener {
                                isSaving = false
                                onRidePublished(rideId)
                            }
                            .addOnFailureListener { error ->
                                isSaving = false
                                errorMessage = error.localizedMessage
                                    ?: "Could not save the ride. Please try again."
                            }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(
                containerColor = RideBlue
            ),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = if (isSaving) "Publishing…" else "Publish Ride",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatGBP(amount: Double): String =
    String.format(Locale.UK, "£%.2f", amount)

@Composable
fun PickerField(
    label: String,
    value: String,
    placeholder: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Box {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            leadingIcon = icon,
            readOnly = true,
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick)
        )
    }
}