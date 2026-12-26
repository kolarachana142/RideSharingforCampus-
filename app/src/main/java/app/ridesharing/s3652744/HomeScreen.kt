package app.ridesharing.s3652744

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardTravel
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

val RideBlue = Color(0xFF3159C9)
val RideBackground = Color(0xFFF5F7FC)
val RideText = Color(0xFF252B3B)
val RideGray = Color(0xFF858B99)

data class Ride(
    val pickup: String,
    val destination: String,
    val date: String,
    val time: String,
    val seats: Int,
    val cost: Double,
    val driverName: String
)

private val teessideLocations = listOf(
    "Teesside University, Campus Heart",
    "Middlesbrough Railway Station",
    "Middlesbrough Bus Station",
    "Middlesbrough College",
    "James Cook University Hospital",
    "Albert Park, Middlesbrough",
    "Linthorpe Road, Middlesbrough",
    "Cleveland Centre, Middlesbrough",
    "Thornaby Railway Station",
    "Stockton High Street"
)


@Composable
fun CampusRideHomeScreen(
    rides: List<Ride> = emptyList(),
    onFindRide: (String, String, String) -> Unit = { _, _, _ -> },
    onOfferRide: () -> Unit = {},
    onMyBookings: () -> Unit = {},
    onMyRides: () -> Unit = {},
    onSavedRoutes: () -> Unit = {},
    onRideClick: (Ride) -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    var pickup by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var travelDate by remember { mutableStateOf("") }
    var departureTime by remember { mutableStateOf("") }
    var requiredSeats by remember { mutableStateOf("") }

    val seatCount = requiredSeats.toIntOrNull() ?: 0

    val filteredRides = rides.filter { ride ->
        val matchesPickup =
            pickup.isBlank() || ride.pickup.contains(pickup, ignoreCase = true)

        val matchesDestination =
            destination.isBlank() ||
                    ride.destination.contains(destination, ignoreCase = true)

        val matchesDate =
            travelDate.isBlank() ||
                    ride.date.contains(travelDate, ignoreCase = true)

        val matchesTime =
            departureTime.isBlank() ||
                    ride.time.contains(departureTime, ignoreCase = true)

        val matchesSeats = ride.seats >= seatCount

        matchesPickup &&
                matchesDestination &&
                matchesDate &&
                matchesTime &&
                matchesSeats
    }

    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.UK)
    }

    Scaffold(
        containerColor = RideBackground,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Find Rides") }
                )

                NavigationBarItem(
                    selected = false,
                    onClick = onMyBookings,
                    icon = { Icon(Icons.Default.CardTravel, contentDescription = null) },
                    label = { Text("My Bookings") }
                )

                NavigationBarItem(
                    selected = false,
                    onClick = onMyRides,
                    icon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                    label = { Text("My Rides") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Campus Ride",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            color = RideBlue
                        )

                        Spacer(Modifier.height(5.dp))

                        Text(
                            text = "Hello, Student! 👋",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RideText
                        )

                        Text(
                            text = "Find a comfortable ride to Teesside University.",
                            fontSize = 12.sp,
                            color = RideGray
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDCE9DF))
                            .clickable(onClick = { onProfileClick.invoke()}),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👤", fontSize = 20.sp)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Find Your Ride",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = RideText
                        )

                        Spacer(Modifier.height(12.dp))

//                        OutlinedTextField(
//                            value = pickup,
//                            onValueChange = { pickup = it },
//                            modifier = Modifier.fillMaxWidth(),
//                            label = { Text("Pickup Location") },
//                            placeholder = { Text("e.g. Thornaby Railway Station") },
//                            leadingIcon = {
//                                Icon(Icons.Default.MyLocation, contentDescription = null)
//                            },
//                            singleLine = true,
//                            shape = RoundedCornerShape(10.dp)
//                        )
//
//                        Spacer(Modifier.height(10.dp))
//
//                        OutlinedTextField(
//                            value = destination,
//                            onValueChange = { destination = it },
//                            modifier = Modifier.fillMaxWidth(),
//                            label = { Text("Destination") },
//                            placeholder = { Text("e.g. Teesside University") },
//                            leadingIcon = {
//                                Icon(Icons.Default.LocationOn, contentDescription = null)
//                            },
//                            singleLine = true,
//                            shape = RoundedCornerShape(10.dp)
//                        )

                        LocationDropdownField(
                            label = "Pickup Location",
                            value = pickup,
                            onValueChange = { pickup = it },
                            leadingIcon = {
                                Icon(Icons.Default.MyLocation, contentDescription = null)
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        LocationDropdownField(
                            label = "Drop Location",
                            value = destination,
                            onValueChange = { destination = it },
                            leadingIcon = {
                                Icon(Icons.Default.LocationOn, contentDescription = null)
                            }
                        )

                        Spacer(Modifier.height(10.dp))



                        PickerTextField(
                            label = "Travel Date",
                            value = travelDate,
                            placeholder = "Choose date",
                            leadingIcon = {
                                Icon(Icons.Default.CalendarToday, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val datePicker = DatePickerDialog(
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

                                datePicker.datePicker.minDate = System.currentTimeMillis()
                                datePicker.show()
                            }
                        )


                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                onFindRide(
                                    pickup.trim(),
                                    destination.trim(),
                                    travelDate.trim()
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RideBlue
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Find a Ride", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFE8EDFF)
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Have an empty seat?",
                                fontWeight = FontWeight.Bold,
                                color = RideText
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = "Share your ride with students.",
                                fontSize = 12.sp,
                                color = RideGray
                            )
                        }

                        Button(
                            onClick = onOfferRide,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RideBlue
                            )
                        ) {
                            Text("Offer Ride")
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSavedRoutes),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = RideBlue
                        )

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved Routes",
                                fontWeight = FontWeight.Bold,
                                color = RideText
                            )
                            Text(
                                text = "Open your regular campus journeys",
                                fontSize = 12.sp,
                                color = RideGray
                            )
                        }

                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = RideGray
                        )
                    }
                }
            }

//            item {
//                Text(
//                    text = "Available Rides",
//                    fontSize = 18.sp,
//                    fontWeight = FontWeight.Bold,
//                    color = RideText
//                )
//            }
//
//            if (filteredRides.isEmpty()) {
//                item {
//                    EmptyRides()
//                }
//            } else {
//                items(filteredRides) { ride ->
//                    RideItem(
//                        ride = ride,
//                        onClick = { onRideClick(ride) }
//                    )
//                }
//            }
        }
    }
}

@Composable
fun LocationDropdownField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            leadingIcon = leadingIcon,
            trailingIcon = {
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = "Choose $label"
                )
            },
            readOnly = true,
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            teessideLocations.forEach { location ->
                DropdownMenuItem(
                    text = { Text(location) },
                    onClick = {
                        onValueChange(location)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PickerTextField(
    label: String,
    value: String,
    placeholder: String,
    leadingIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            leadingIcon = leadingIcon,
            trailingIcon = {
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = "Choose $label"
                )
            },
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

@Composable
fun RideItem(
    ride: Ride,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Text(
                text = "${ride.pickup} → ${ride.destination}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = RideText
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = "Driver: ${ride.driverName}",
                fontSize = 12.sp,
                color = RideGray
            )

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Date & Time", fontSize = 11.sp, color = RideGray)
                    Text(
                        "${ride.date}, ${ride.time}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Available Seats", fontSize = 11.sp, color = RideGray)
                    Text(
                        "${ride.seats} seats",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = RideBackground
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Estimated cost per passenger", fontSize = 12.sp, color = RideGray)
                Text(
                    String.format(Locale.UK, "£%.2f", ride.cost),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = RideBlue
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Tap to view ride details",
                fontSize = 11.sp,
                color = RideBlue
            )
        }
    }
}

@Composable
fun EmptyRides() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(25.dp),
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
                text = "No rides available",
                fontWeight = FontWeight.Bold,
                color = RideText
            )

            Text(
                text = "Try changing your search details.",
                color = RideGray,
                fontSize = 12.sp
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CampusRidePreview() {
    MaterialTheme {
        CampusRideHomeScreen(emptyList())
    }
}

@Preview(showBackground = true)
@Composable
fun CampusRideEmptyPreview() {
    MaterialTheme {
        CampusRideHomeScreen(rides = emptyList())
    }
}