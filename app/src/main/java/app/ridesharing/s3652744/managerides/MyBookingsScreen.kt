package app.ridesharing.s3652744.managerides

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.Ride
import app.ridesharing.s3652744.RideBlue
import app.ridesharing.s3652744.RideGray
import app.ridesharing.s3652744.RideText
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class MyBooking(
    val rideId: String,
    val requestKey: String,
    val ride: Ride,
    val seatsRequested: Int,
    val status: String,
    val isPast: Boolean,
    val rideTimestamp: Long
)

@Composable
fun MyBookingsScreen(
    userId: String,
    onBack: () -> Unit,
    onRideClick: (String) -> Unit
) {
    val database = remember { FirebaseDatabase.getInstance().reference }
    val userKey = remember(userId) { firebaseSafeKey(userId) }

    var ridesSnapshot by remember { mutableStateOf<DataSnapshot?>(null) }
    var requestsSnapshot by remember { mutableStateOf<DataSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedBooking by remember { mutableStateOf<MyBooking?>(null) }
    var isCancelling by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(userId) {
        if (userId.isBlank()) {
            isLoading = false
            errorMessage = "Sign in to view your bookings."
            onDispose { }
        } else {
            val ridesRef = database.child("rides")
            val requestsRef = database.child("rideRequests")

            val ridesListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    ridesSnapshot = snapshot
                    isLoading = false
                }

                override fun onCancelled(error: DatabaseError) {
                    errorMessage = error.message
                    isLoading = false
                }
            }

            val requestsListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    requestsSnapshot = snapshot
                    isLoading = false
                }

                override fun onCancelled(error: DatabaseError) {
                    errorMessage = error.message
                    isLoading = false
                }
            }

            ridesRef.addValueEventListener(ridesListener)
            requestsRef.addValueEventListener(requestsListener)

            onDispose {
                ridesRef.removeEventListener(ridesListener)
                requestsRef.removeEventListener(requestsListener)
            }
        }
    }

    val bookings = remember(ridesSnapshot, requestsSnapshot, userId, userKey) {
        buildMyBookings(
            ridesSnapshot = ridesSnapshot,
            requestsSnapshot = requestsSnapshot,
            userId = userId,
            userKey = userKey
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }

            Column {
                Text(
                    text = "My Bookings",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = RideText
                )
                Text(
                    text = "Your requested and confirmed rides",
                    fontSize = 13.sp,
                    color = RideGray
                )
            }
        }

        actionMessage?.let { message ->
            Text(
                text = message,
                color = RideBlue,
                modifier = Modifier.padding(bottom = 8.dp)
            )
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

            bookings.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No bookings yet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RideText
                    )
                    Text(
                        text = "Seat requests and confirmations will appear here.",
                        fontSize = 13.sp,
                        color = RideGray
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(bookings, key = { it.rideId }) { booking ->
                        MyBookingCard(
                            booking = booking,
                            onOpen = { onRideClick(booking.rideId) },
                            onCancel = { selectedBooking = booking }
                        )
                    }
                }
            }
        }
    }

    selectedBooking?.let { booking ->
        AlertDialog(
            onDismissRequest = {
                if (!isCancelling) selectedBooking = null
            },
            title = {
                Text(
                    if (booking.status == "accepted") {
                        "Cancel this booking?"
                    } else {
                        "Cancel this seat request?"
                    }
                )
            },
            text = {
                Text("This action will cancel your request for this ride.")
            },
            confirmButton = {
                TextButton(
                    enabled = !isCancelling,
                    onClick = {
                        isCancelling = true
                        actionMessage = null

                        cancelMyBooking(booking) { message ->
                            isCancelling = false
                            actionMessage = message
                            selectedBooking = null
                        }
                    }
                ) {
                    Text(if (isCancelling) "Cancelling…" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isCancelling,
                    onClick = { selectedBooking = null }
                ) {
                    Text("Keep booking")
                }
            }
        )
    }
}

@Composable
private fun MyBookingCard(
    booking: MyBooking,
    onOpen: () -> Unit,
    onCancel: () -> Unit
) {
    val statusLabel = when {
        booking.isPast && booking.status == "accepted" -> "Past · Confirmed"
        booking.isPast -> "Past · ${booking.status.replaceFirstChar { it.uppercase() }}"
        booking.status == "accepted" -> "Confirmed"
        else -> booking.status.replaceFirstChar { it.uppercase() }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    color = if (booking.isPast) RideGray else RideBlue
                )

                Text(
                    text = "£${booking.ride.cost} / person",
                    fontWeight = FontWeight.Bold,
                    color = RideBlue
                )
            }

            Text(
                text = "${booking.ride.pickup} → ${booking.ride.destination}",
                fontWeight = FontWeight.SemiBold,
                color = RideText
            )

            Text(
                text = "${booking.ride.date} · ${booking.ride.time}",
                fontSize = 13.sp,
                color = RideGray
            )

            Text(
                text = "${booking.seatsRequested} seat(s) · Driver ${booking.ride.driverName}",
                fontSize = 13.sp,
                color = RideGray
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ride details")
                }

                if (!booking.isPast &&
                    (booking.status == "pending" || booking.status == "accepted")
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

private fun buildMyBookings(
    ridesSnapshot: DataSnapshot?,
    requestsSnapshot: DataSnapshot?,
    userId: String,
    userKey: String
): List<MyBooking> {
    if (ridesSnapshot == null || requestsSnapshot == null) return emptyList()

    val now = System.currentTimeMillis()

    return ridesSnapshot.children.mapNotNull { rideSnapshot ->
        val rideId = rideSnapshot.key ?: return@mapNotNull null
        val requestSnapshot = requestsSnapshot
            .child(rideId)
            .child(userKey)

        if (!requestSnapshot.exists()) return@mapNotNull null

        val passengerId = requestSnapshot.child("passengerId")
            .getValue(String::class.java)

        if (passengerId != userId) return@mapNotNull null

        val pickup = rideSnapshot.child("pickup")
            .getValue(String::class.java) ?: return@mapNotNull null
        val destination = rideSnapshot.child("destination")
            .getValue(String::class.java) ?: return@mapNotNull null

        val date = rideSnapshot.child("date")
            .getValue(String::class.java).orEmpty()
        val time = rideSnapshot.child("time")
            .getValue(String::class.java).orEmpty()

        val rideTimestamp = parseRideDateTime(date, time)
            ?: Long.MAX_VALUE

        val costValue = (
                rideSnapshot.child("costPerPassenger").value
                    ?: rideSnapshot.child("cost").value
                ) as? Number

        MyBooking(
            rideId = rideId,
            requestKey = userKey,
            ride = Ride(
                pickup = pickup,
                destination = destination,
                date = date,
                time = time,
                seats = (rideSnapshot.child("seats").value as? Number)
                    ?.toInt() ?: 0,
                cost = BigDecimal.valueOf(costValue?.toDouble() ?: 0.0)
                    .setScale(2, RoundingMode.DOWN)
                    .toDouble(),

                driverName = rideSnapshot.child("driverName")
                    .getValue(String::class.java).orEmpty()
            ),
            seatsRequested = (requestSnapshot.child("seatsRequested").value as? Number)
                ?.toInt() ?: 1,
            status = requestSnapshot.child("status")
                .getValue(String::class.java) ?: "pending",
            isPast = rideTimestamp != Long.MAX_VALUE && rideTimestamp < now,
            rideTimestamp = rideTimestamp
        )
    }.sortedWith(
        compareBy<MyBooking> { it.isPast }
            .thenBy { it.rideTimestamp }
    )
}

private fun parseRideDateTime(date: String, time: String): Long? {
    val formats = listOf(
        "dd MMM yyyy HH:mm",
        "dd MMM yyyy hh:mm a"
    )

    for (pattern in formats) {
        try {
            val formatter = SimpleDateFormat(pattern, Locale.UK).apply {
                isLenient = false
            }
            return formatter.parse("$date $time")?.time
        } catch (_: Exception) {
            // Try the other supported time format.
        }
    }

    return null
}

private fun cancelMyBooking(
    booking: MyBooking,
    onComplete: (String) -> Unit
) {
    val database = FirebaseDatabase.getInstance().reference
    val requestRef = database
        .child("rideRequests")
        .child(booking.rideId)
        .child(booking.requestKey)

    if (booking.status == "pending") {
        requestRef.updateChildren(
            mapOf(
                "status" to "cancelled",
                "cancelledAt" to System.currentTimeMillis()
            )
        )
            .addOnSuccessListener {
                onComplete("Seat request cancelled.")
            }
            .addOnFailureListener { error ->
                onComplete(error.localizedMessage ?: "Could not cancel the request.")
            }
        return
    }

    val rideRef = database.child("rides").child(booking.rideId)

    rideRef.runTransaction(object : Transaction.Handler {
        override fun doTransaction(currentData: MutableData): Transaction.Result {
            val alreadyRestored = currentData
                .child("cancelledRequestIds")
                .child(booking.requestKey)
                .getValue(Boolean::class.java) == true

            if (alreadyRestored) {
                return Transaction.success(currentData)
            }

            val wasAccepted = currentData
                .child("acceptedRequestIds")
                .child(booking.requestKey)
                .getValue(Boolean::class.java) == true

            if (!wasAccepted) {
                return Transaction.abort()
            }

            val currentSeats = (currentData.child("seats").value as? Number)
                ?.toInt() ?: return Transaction.abort()

            currentData.child("seats").value =
                currentSeats + booking.seatsRequested

            currentData
                .child("cancelledRequestIds")
                .child(booking.requestKey)
                .value = true

            return Transaction.success(currentData)
        }

        override fun onComplete(
            error: DatabaseError?,
            committed: Boolean,
            currentData: DataSnapshot?
        ) {
            if (error != null) {
                onComplete(error.message)
                return
            }

            if (!committed) {
                onComplete("Could not restore the seats for this booking.")
                return
            }

            requestRef.updateChildren(
                mapOf(
                    "status" to "cancelled",
                    "cancelledAt" to System.currentTimeMillis()
                )
            )
                .addOnSuccessListener {
                    onComplete("Booking cancelled and seats returned.")
                }
                .addOnFailureListener { updateError ->
                    onComplete(
                        updateError.localizedMessage
                            ?: "Seats were returned, but the booking status could not be updated. Try again."
                    )
                }
        }
    })
}