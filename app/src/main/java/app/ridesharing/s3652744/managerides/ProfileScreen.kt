package app.ridesharing.s3652744.managerides


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ridesharing.s3652744.SPData
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

private data class ProfileDetails(
    val name: String,
    val email: String,
    val dob: String
)

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val email = SPData.getUserEmail(context).orEmpty()
    val userKey = remember(email) {
        email.replace(".", ",")
    }

    var profile by remember(userKey) {
        mutableStateOf<ProfileDetails?>(null)
    }
    var isLoading by remember(userKey) {
        mutableStateOf(true)
    }
    var errorMessage by remember(userKey) {
        mutableStateOf<String?>(null)
    }

    DisposableEffect(userKey) {
        if (userKey.isBlank()) {
            isLoading = false
            errorMessage = "No signed-in user email was found."
            onDispose { }
        } else {
            val userRef = FirebaseDatabase.getInstance()
                .getReference("SignedUpUsers")
                .child(userKey)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        profile = null
                        errorMessage = "Profile details were not found."
                    } else {
                        profile = ProfileDetails(
                            name = snapshot.child("name")
                                .getValue(String::class.java).orEmpty(),
                            email = snapshot.child("email")
                                .getValue(String::class.java)
                                .orEmpty()
                                .ifBlank { email },
                            dob = snapshot.child("dob")
                                .getValue(String::class.java).orEmpty()
                        )
                        errorMessage = null
                    }

                    isLoading = false
                }

                override fun onCancelled(error: DatabaseError) {
                    errorMessage = error.message
                    isLoading = false
                }
            }

            userRef.addValueEventListener(listener)

            onDispose {
                userRef.removeEventListener(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FC))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFF252B3B)
                )
            }

            Column {
                Text(
                    text = "My Profile",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF252B3B)
                )
                Text(
                    text = "Your account information",
                    fontSize = 13.sp,
                    color = Color(0xFF858B99)
                )
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF3159C9)
                    )
                }
            }

            errorMessage != null -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            profile != null -> {
                val details = profile!!

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(86.dp),
                            shape = CircleShape,
                            color = Color(0xFFE8EDFF)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = details.name
                                        .trim()
                                        .firstOrNull()
                                        ?.uppercase()
                                        ?: "?",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF3159C9)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = details.name.ifBlank { "Student" },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF252B3B)
                        )

                        Text(
                            text = "Teesside University",
                            fontSize = 13.sp,
                            color = Color(0xFF858B99)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "Personal information",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF252B3B),
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ProfileInfoRow(
                            icon = Icons.Default.Person,
                            label = "Full name",
                            value = details.name.ifBlank { "Not provided" }
                        )

                        HorizontalDivider(color = Color(0xFFF0F2F7))

                        ProfileInfoRow(
                            icon = Icons.Default.Email,
                            label = "Email address",
                            value = details.email.ifBlank { "Not provided" }
                        )

                        HorizontalDivider(color = Color(0xFFF0F2F7))

                        ProfileInfoRow(
                            icon = Icons.Default.CalendarToday,
                            label = "Date of birth",
                            value = details.dob.ifBlank { "Not provided" }
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB3261E)
                    )
                ) {
                    Icon(
                        Icons.Default.Logout,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "Log out",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFE8EDFF)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF3159C9)
                )
            }
        }

        Column(Modifier.padding(start = 12.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color(0xFF858B99)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF252B3B)
            )
        }
    }
}