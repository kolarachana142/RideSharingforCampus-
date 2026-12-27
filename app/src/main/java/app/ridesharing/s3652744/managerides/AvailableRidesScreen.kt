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
import app.ridesharing.s3652744.RideItem
import app.ridesharing.s3652744.RideText
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.ridesharing.s3652744.RideBackground
import app.ridesharing.s3652744.SPData
import java.math.BigDecimal
import java.math.RoundingMode


private data class AvailableRide(
    val id: String,
    val ride: Ride
)

private enum class RideSortOption {
    EARLIEST_DEPARTURE,
    LATEST_DEPARTURE,
    LOWEST_PRICE,
    HIGHEST_PRICE
}

private fun savedRouteUserKey(userId: String): String =
    android.util.Base64.encodeToString(
        userId.trim().lowercase().toByteArray(Charsets.UTF_8),
        android.util.Base64.URL_SAFE or
                android.util.Base64.NO_WRAP or
                android.util.Base64.NO_PADDING
    )

private fun savedRouteId(pickup: String, destination: String): String =
    android.util.Base64.encodeToString(
        "${pickup.trim().lowercase()}|${destination.trim().lowercase()}"
            .toByteArray(Charsets.UTF_8),
        android.util.Base64.URL_SAFE or
                android.util.Base64.NO_WRAP or
                android.util.Base64.NO_PADDING
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvailableRidesScreen(
    pickup: String,
    destination: String,
    travelDate: String,
    onBack: () -> Unit,
    onRideClick: (String) -> Unit
) {
    var rides by remember { mutableStateOf<List<AvailableRide>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var latestFirst by remember { mutableStateOf(false) }
    var minimumSeats by remember { mutableIntStateOf(0) }
    var maximumPrice by remember(travelDate) { mutableStateOf<Float?>(null) }

    var context = LocalContext.current

    DisposableEffect(travelDate) {
        isLoading = true
        errorMessage = null

        val query: Query = FirebaseDatabase.getInstance()
            .reference
            .child("rides")
            .orderByChild("date")
            .equalTo(travelDate)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                rides = snapshot.children.mapNotNull { item ->
                    val rideId = item.key ?: return@mapNotNull null
                    val status = item.child("status")
                        .getValue(String::class.java) ?: "available"
                    val seats = (item.child("seats").value as? Number)?.toInt() ?: 0

                    if (status != "available" || seats < 1) {
                        return@mapNotNull null
                    }

                    val pickup = item.child("pickup")
                        .getValue(String::class.java) ?: return@mapNotNull null
                    val destination = item.child("destination")
                        .getValue(String::class.java) ?: return@mapNotNull null

                    val costValue = (
                            item.child("costPerPassenger").value
                                ?: item.child("cost").value
                            ) as? Number

                    AvailableRide(
                        id = rideId,
                        ride = Ride(
                            pickup = pickup,
                            destination = destination,
                            date = item.child("date")
                                .getValue(String::class.java).orEmpty(),
                            time = item.child("time")
                                .getValue(String::class.java).orEmpty(),
                            seats = seats,
                            cost = BigDecimal.valueOf(costValue?.toDouble() ?: 0.0)
                                .setScale(2, RoundingMode.DOWN)
                                .toDouble(),
                            driverName = item.child("driverName")
                                .getValue(String::class.java).orEmpty()
                        )
                    )
                }

                val highestPrice = rides.maxOfOrNull { it.ride.cost } ?: 100
                if (maximumPrice == null) {
                    maximumPrice = highestPrice.toFloat()
                }

                isLoading = false
            }

            override fun onCancelled(error: DatabaseError) {
                errorMessage = error.message
                isLoading = false
            }
        }

        query.addValueEventListener(listener)

        onDispose {
            query.removeEventListener(listener)
        }
    }

    val priceLimit = rides.maxOfOrNull { it.ride.cost }
        ?.toFloat()
        ?.coerceAtLeast(1f) ?: 100f

    val selectedMaximumPrice =
        (maximumPrice ?: priceLimit).coerceAtMost(priceLimit)


    var sortOption by remember(travelDate) {
        mutableStateOf(RideSortOption.EARLIEST_DEPARTURE)
    }


    val filteredRides = rides
        .filter { available ->
            val ride = available.ride

            val pickupMatches = pickup.isBlank() ||
                    ride.pickup.contains(pickup.trim(), ignoreCase = true)

            val destinationMatches = destination.isBlank() ||
                    ride.destination.contains(destination.trim(), ignoreCase = true)

            val seatsMatch = minimumSeats == 0 ||
                    ride.seats >= minimumSeats

            pickupMatches && destinationMatches && seatsMatch
        }
        .sortedWith(
            when (sortOption) {
                RideSortOption.EARLIEST_DEPARTURE ->
                    compareBy { departureTimeInMinutes(it.ride.time) }

                RideSortOption.LATEST_DEPARTURE ->
                    compareByDescending { departureTimeInMinutes(it.ride.time) }

                RideSortOption.LOWEST_PRICE ->
                    compareBy { it.ride.cost }

                RideSortOption.HIGHEST_PRICE ->
                    compareByDescending { it.ride.cost }
            }
        )

//    val filteredRides = rides
//        .filter { available ->
//            val ride = available.ride
//
//            val pickupMatches = pickup.isBlank() ||
//                    ride.pickup.contains(pickup.trim(), ignoreCase = true)
//
//            val destinationMatches = destination.isBlank() ||
//                    ride.destination.contains(destination.trim(), ignoreCase = true)
//
//            val seatsMatch = minimumSeats == 0 ||
//                    ride.seats >= minimumSeats
//
//            val priceMatches = ride.cost <= selectedMaximumPrice
//
//            pickupMatches && destinationMatches && seatsMatch && priceMatches
//        }
//        .sortedBy { departureTimeInMinutes(it.ride.time) }
//        .let { sorted ->
//            if (latestFirst) sorted.reversed() else sorted
//        }

    var showFilterSheet by remember { mutableStateOf(false) }

    var isSavingRoute by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }

//    val userId="user1@gmail.com"
    val userId= SPData.getUserEmail(context)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = Color.White,
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = RideText
                        )
                    }
                }

                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        text = "Available rides",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = RideText
                    )
                    Text(
                        text = "Choose the journey that suits you",
                        fontSize = 13.sp,
                        color = RideGray
                    )

                    saveMessage?.let { message ->
                        Text(
                            text = message,
                            color = RideBlue,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }
                }

                IconButton(
                    enabled = !isSavingRoute,
                    onClick = {
                        if (userId.isBlank()) {
                            saveMessage = "Sign in to save this route."
                        } else {
                            isSavingRoute = true
                            saveMessage = null

                            val routeId = savedRouteId(pickup, destination)
                            FirebaseDatabase.getInstance()
                                .reference
                                .child("savedRoutes")
                                .child(savedRouteUserKey(userId))
                                .child(routeId)
                                .setValue(
                                    mapOf(
                                        "pickup" to pickup,
                                        "destination" to destination,
                                        "createdAt" to System.currentTimeMillis()
                                    )
                                )
                                .addOnSuccessListener {
                                    isSavingRoute = false
                                    saveMessage = "Route saved."
                                }
                                .addOnFailureListener { error ->
                                    isSavingRoute = false
                                    saveMessage = error.localizedMessage
                                        ?: "Could not save this route."
                                }
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = "Save route",
                        tint = RideBlue
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = "YOUR SEARCH",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = RideBlue
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "$pickup  →  $destination",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RideText
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = travelDate,
                        fontSize = 13.sp,
                        color = RideGray
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = when (sortOption) {
                                RideSortOption.EARLIEST_DEPARTURE -> "Earliest departure"
                                RideSortOption.LATEST_DEPARTURE -> "Latest departure"
                                RideSortOption.LOWEST_PRICE -> "Lowest price"
                                RideSortOption.HIGHEST_PRICE -> "Highest price"
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = RideText
                        )

                        Text(
                            text = if (minimumSeats == 0) {
                                "Any number of seats"
                            } else {
                                "$minimumSeats+ seats"
                            },
                            fontSize = 12.sp,
                            color = RideGray
                        )
                    }

                    TextButton(onClick = { showFilterSheet = true }) {
                        Text("Filters")
                    }
                }
            }
        }


//
//        item {
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                Column(Modifier.weight(1f)) {
//                    Text(
//                        text = "Refine your search",
//                        fontSize = 18.sp,
//                        fontWeight = FontWeight.Bold,
//                        color = RideText
//                    )
//                    Text(
//                        text = "Sort and filter available rides",
//                        fontSize = 12.sp,
//                        color = RideGray
//                    )
//                }
//
//                TextButton(
//                    onClick = {
////                        latestFirst = false
////                        minimumSeats = 0
////                        maximumPrice = priceLimit
//
//                        sortOption = RideSortOption.EARLIEST_DEPARTURE
//                        minimumSeats = 0
//                    }
//                ) {
//                    Text("Reset")
//                }
//            }
//        }
//
//        item {
//            Card(
//                modifier = Modifier.fillMaxWidth(),
//                shape = RoundedCornerShape(18.dp),
//                colors = CardDefaults.cardColors(containerColor = Color.White)
//            ) {
//                Column(
//                    modifier = Modifier.padding(16.dp),
//                    verticalArrangement = Arrangement.spacedBy(12.dp)
//                ) {
//
//                    Text(
//                        text = "Sort by",
//                        fontWeight = FontWeight.SemiBold,
//                        color = RideText
//                    )
//
//                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
//                        FilterChip(
//                            selected = sortOption == RideSortOption.EARLIEST_DEPARTURE,
//                            onClick = { sortOption = RideSortOption.EARLIEST_DEPARTURE },
//                            label = { Text("Earliest") }
//                        )
//                        FilterChip(
//                            selected = sortOption == RideSortOption.LATEST_DEPARTURE,
//                            onClick = { sortOption = RideSortOption.LATEST_DEPARTURE },
//                            label = { Text("Latest") }
//                        )
//                    }
//
//                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
//                        FilterChip(
//                            selected = sortOption == RideSortOption.LOWEST_PRICE,
//                            onClick = { sortOption = RideSortOption.LOWEST_PRICE },
//                            label = { Text("Lowest price") }
//                        )
//                        FilterChip(
//                            selected = sortOption == RideSortOption.HIGHEST_PRICE,
//                            onClick = { sortOption = RideSortOption.HIGHEST_PRICE },
//                            label = { Text("Highest price") }
//                        )
//                    }
////                    Text(
////                        text = "Departure time",
////                        fontWeight = FontWeight.SemiBold,
////                        color = RideText
////                    )
////
////                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
////                        FilterChip(
////                            selected = !latestFirst,
////                            onClick = { latestFirst = false },
////                            label = { Text("Earliest first") }
////                        )
////                        FilterChip(
////                            selected = latestFirst,
////                            onClick = { latestFirst = true },
////                            label = { Text("Latest first") }
////                        )
////                    }
//
//                    HorizontalDivider(color = RideBackground)
//
//                    Text(
//                        text = "Minimum available seats",
//                        fontWeight = FontWeight.SemiBold,
//                        color = RideText
//                    )
//
//                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
//                        listOf(0, 1, 2, 3).forEach { seats ->
//                            FilterChip(
//                                selected = minimumSeats == seats,
//                                onClick = { minimumSeats = seats },
//                                label = {
//                                    Text(if (seats == 0) "Any" else "$seats+")
//                                }
//                            )
//                        }
//                    }
//
//                    HorizontalDivider(color = RideBackground)
//
////                    Row(
////                        modifier = Modifier.fillMaxWidth(),
////                        verticalAlignment = Alignment.CenterVertically
////                    ) {
////                        Text(
////                            text = "Maximum price",
////                            fontWeight = FontWeight.SemiBold,
////                            color = RideText,
////                            modifier = Modifier.weight(1f)
////                        )
////                        Text(
////                            text = "£${selectedMaximumPrice.roundToInt()}",
////                            fontWeight = FontWeight.Bold,
////                            color = RideBlue
////                        )
////                    }
////
////                    Slider(
////                        value = selectedMaximumPrice,
////                        onValueChange = {
////                            maximumPrice = it.roundToInt().toFloat()
////                        },
////                        valueRange = 0f..priceLimit
////                    )
////
////                    Text(
////                        text = "Per passenger",
////                        fontSize = 12.sp,
////                        color = RideGray
////                    )
//                }
//            }
//        }

        item {
            Text(
                text = "${filteredRides.size} rides found",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = RideText
            )
        }

        when {
            isLoading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = RideBlue)
                    }
                }
            }

            errorMessage != null -> {
                item {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            filteredRides.isEmpty() -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = RideBlue,
                                modifier = Modifier.size(40.dp)
                            )

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = "No rides found",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = RideText
                            )

                            Text(
                                text = "Try resetting the seat or price filters.",
                                fontSize = 13.sp,
                                color = RideGray
                            )
                        }
                    }
                }
            }

            else -> {
                items(filteredRides, key = { it.id }) { availableRide ->
                    RideItem(
                        ride = availableRide.ride,
                        onClick = { onRideClick(availableRide.id) }
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Sort and filter",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = RideText
                )

                Text(
                    text = "Sort by",
                    fontWeight = FontWeight.SemiBold,
                    color = RideText
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sortOption == RideSortOption.EARLIEST_DEPARTURE,
                        onClick = {
                            sortOption = RideSortOption.EARLIEST_DEPARTURE
                        },
                        label = { Text("Earliest") }
                    )

                    FilterChip(
                        selected = sortOption == RideSortOption.LATEST_DEPARTURE,
                        onClick = {
                            sortOption = RideSortOption.LATEST_DEPARTURE
                        },
                        label = { Text("Latest") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sortOption == RideSortOption.LOWEST_PRICE,
                        onClick = {
                            sortOption = RideSortOption.LOWEST_PRICE
                        },
                        label = { Text("Lowest price") }
                    )

                    FilterChip(
                        selected = sortOption == RideSortOption.HIGHEST_PRICE,
                        onClick = {
                            sortOption = RideSortOption.HIGHEST_PRICE
                        },
                        label = { Text("Highest price") }
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Minimum available seats",
                    fontWeight = FontWeight.SemiBold,
                    color = RideText
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 2, 3).forEach { seats ->
                        FilterChip(
                            selected = minimumSeats == seats,
                            onClick = { minimumSeats = seats },
                            label = {
                                Text(if (seats == 0) "Any" else "$seats+")
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            sortOption = RideSortOption.EARLIEST_DEPARTURE
                            minimumSeats = 0
                        }
                    ) {
                        Text("Reset")
                    }

                    Button(onClick = { showFilterSheet = false }) {
                        Text("Show rides")
                    }
                }
            }
        }
    }
}

private fun departureTimeInMinutes(time: String): Int {
    val formats = listOf("HH:mm", "hh:mm a")

    for (pattern in formats) {
        try {
            val formatter = SimpleDateFormat(pattern, Locale.UK).apply {
                isLenient = false
            }
            val parsed = formatter.parse(time) ?: continue
            val calendar = Calendar.getInstance().apply {
                this.time = parsed
            }
            return calendar.get(Calendar.HOUR_OF_DAY) * 60 +
                    calendar.get(Calendar.MINUTE)
        } catch (_: Exception) {
            // Try the next supported time format.
        }
    }

    return Int.MAX_VALUE
}