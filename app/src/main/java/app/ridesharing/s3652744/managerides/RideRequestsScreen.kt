package app.ridesharing.s3652744.managerides

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.RideBackground
import app.ridesharing.s3652744.RideBlue
import app.ridesharing.s3652744.RideGray
import app.ridesharing.s3652744.RideText
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener

private data class PassengerRideRequest(
    val id: String,
    val passengerId: String,
    val passengerName: String,
    val seatsRequested: Int,
    val status: String,
    val requestedAt: Long
)

@Composable
fun RideRequestsScreen(
    rideId: String,
    userId: String,
    onBack: () -> Unit
) {
    val database = remember { FirebaseDatabase.getInstance().reference }

    var driverId by remember { mutableStateOf<String?>(null) }
    var rideSeats by remember { mutableIntStateOf(0) }
    var rideStatus by remember { mutableStateOf("available") }
    var requests by remember {
        mutableStateOf<List<PassengerRideRequest>>(emptyList())
    }
    var isLoadingRide by remember { mutableStateOf(true) }
    var isLoadingRequests by remember { mutableStateOf(true) }
    var processingRequestId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(rideId) {
        val rideRef = database.child("rides").child(rideId)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                driverId = snapshot.child("driverId")
                    .getValue(String::class.java)

                rideSeats = (snapshot.child("seats").value as? Number)
                    ?.toInt() ?: 0

                rideStatus = snapshot.child("status")
                    .getValue(String::class.java) ?: "available"

                isLoadingRide = false
            }

            override fun onCancelled(error: DatabaseError) {
                errorMessage = error.message
                isLoadingRide = false
            }
        }

        rideRef.addValueEventListener(listener)

        onDispose {
            rideRef.removeEventListener(listener)
        }
    }

    DisposableEffect(rideId) {
        val requestsRef = database
            .child("rideRequests")
            .child(rideId)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                requests = snapshot.children.mapNotNull { item ->
                    val requestId = item.key ?: return@mapNotNull null

                    PassengerRideRequest(
                        id = requestId,
                        passengerId = item.child("passengerId")
                            .getValue(String::class.java).orEmpty(),
                        passengerName = item.child("passengerName")
                            .getValue(String::class.java) ?: "Student",
                        seatsRequested = (item.child("seatsRequested").value as? Number)
                            ?.toInt() ?: 1,
                        status = item.child("status")
                            .getValue(String::class.java) ?: "pending",
                        requestedAt = (item.child("requestedAt").value as? Number)
                            ?.toLong() ?: 0L
                    )
                }.sortedWith(
                    compareBy<PassengerRideRequest> { it.status != "pending" }
                        .thenByDescending { it.requestedAt }
                )

                isLoadingRequests = false
            }

            override fun onCancelled(error: DatabaseError) {
                errorMessage = error.message
                isLoadingRequests = false
            }
        }

        requestsRef.addValueEventListener(listener)

        onDispose {
            requestsRef.removeEventListener(listener)
        }
    }

    val isDriver = userId.isNotBlank() && userId == driverId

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
                    text = "Passenger Requests",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = RideText
                )
                Text(
                    text = "$rideSeats seat(s) currently available",
                    fontSize = 13.sp,
                    color = RideGray
                )
            }
        }

        when {
            isLoadingRide || isLoadingRequests -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = RideBlue)
                }
            }

            !isDriver -> {
                Text(
                    text = "Only the driver who posted this ride can manage its requests.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            errorMessage != null -> {
                Text(
                    text = errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
            }

            requests.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.People,
                        contentDescription = null,
                        tint = RideBlue,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "No passenger requests yet",
                        fontWeight = FontWeight.Bold,
                        color = RideText
                    )
                    Text(
                        text = "New requests for this ride will appear here.",
                        color = RideGray,
                        fontSize = 13.sp
                    )
                }
            }

            else -> {
                actionMessage?.let { message ->
                    Text(
                        text = message,
                        color = RideBlue,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(requests, key = { it.id }) { request ->
                        PassengerRequestCard(
                            request = request,
                            enabled = processingRequestId == null &&
                                    request.status == "pending" &&
                                    rideStatus == "available",
                            isProcessing = processingRequestId == request.id,
                            onAccept = {
                                processingRequestId = request.id
                                actionMessage = null

                                acceptPassengerRequest(
                                    rideId = rideId,
                                    request = request
                                ) { message ->
                                    processingRequestId = null
                                    actionMessage = message
                                }
                            },
                            onReject = {
                                processingRequestId = request.id
                                actionMessage = null

                                database
                                    .child("rideRequests")
                                    .child(rideId)
                                    .child(request.id)
                                    .updateChildren(
                                        mapOf(
                                            "status" to "rejected",
                                            "respondedAt" to System.currentTimeMillis()
                                        )
                                    )
                                    .addOnSuccessListener {
                                        processingRequestId = null
                                        actionMessage =
                                            "Request from ${request.passengerName} rejected."
                                    }
                                    .addOnFailureListener { error ->
                                        processingRequestId = null
                                        actionMessage = error.localizedMessage
                                            ?: "Could not reject the request."
                                    }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassengerRequestCard(
    request: PassengerRideRequest,
    enabled: Boolean,
    isProcessing: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = request.passengerName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = RideText
                    )
                    Text(
                        text = request.passengerId,
                        fontSize = 12.sp,
                        color = RideGray
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = RideBackground
                ) {
                    Text(
                        text = request.status.replaceFirstChar { it.uppercase() },
                        color = RideBlue,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = "Seats requested: ${request.seatsRequested}",
                color = RideText,
                fontWeight = FontWeight.SemiBold
            )

            if (request.status == "pending") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reject")
                    }

                    Button(
                        onClick = onAccept,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RideBlue
                        )
                    ) {
                        Text(if (isProcessing) "Working…" else "Accept")
                    }
                }
            }
        }
    }
}

private fun acceptPassengerRequest(
    rideId: String,
    request: PassengerRideRequest,
    onComplete: (String) -> Unit
) {
    val database = FirebaseDatabase.getInstance().reference
    val rideRef = database.child("rides").child(rideId)
    val requestRef = database
        .child("rideRequests")
        .child(rideId)
        .child(request.id)

    rideRef.runTransaction(object : Transaction.Handler {
        override fun doTransaction(currentData: MutableData): Transaction.Result {
            val status = currentData.child("status")
                .getValue(String::class.java) ?: "available"

            if (status != "available") {
                return Transaction.abort()
            }

            val alreadyCounted = currentData
                .child("acceptedRequestIds")
                .child(request.id)
                .getValue(Boolean::class.java) == true

            if (alreadyCounted) {
                return Transaction.success(currentData)
            }

            val seats = (currentData.child("seats").value as? Number)
                ?.toInt() ?: return Transaction.abort()

            if (seats < request.seatsRequested) {
                return Transaction.abort()
            }

            currentData.child("seats").value =
                seats - request.seatsRequested

            currentData
                .child("acceptedRequestIds")
                .child(request.id)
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
                val status = currentData?.child("status")
                    ?.getValue(String::class.java)
                val remainingSeats = (currentData?.child("seats")?.value as? Number)
                    ?.toInt() ?: 0

                onComplete(
                    when {
                        status != "available" ->
                            "This ride is no longer available."
                        remainingSeats < request.seatsRequested ->
                            "There are not enough seats remaining."
                        else ->
                            "Could not accept this request."
                    }
                )
                return
            }

            requestRef.updateChildren(
                mapOf(
                    "status" to "accepted",
                    "respondedAt" to System.currentTimeMillis()
                )
            )
                .addOnSuccessListener {
                    onComplete(
                        "Accepted ${request.passengerName}'s request. " +
                                "${request.seatsRequested} seat(s) reserved."
                    )
                }
                .addOnFailureListener { updateError ->
                    onComplete(
                        updateError.localizedMessage
                            ?: "Seats were updated, but the request status could not be saved. Try accepting again."
                    )
                }
        }
    })
}