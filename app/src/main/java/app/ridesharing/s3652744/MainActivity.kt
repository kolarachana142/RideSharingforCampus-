package app.ridesharing.s3652744

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.ridesharing.s3652744.managerides.AvailableRidesScreen
import app.ridesharing.s3652744.managerides.MyBookingsScreen
import app.ridesharing.s3652744.managerides.MyRidesScreen
import app.ridesharing.s3652744.managerides.OfferRideScreen
import app.ridesharing.s3652744.managerides.ProfileScreen
import app.ridesharing.s3652744.managerides.RideDetailsScreen
import app.ridesharing.s3652744.managerides.RideRequestsScreen
import app.ridesharing.s3652744.managerides.SavedRoutesScreen
import app.ridesharing.s3652744.ui.theme.BackgroundColor
import app.ridesharing.s3652744.ui.theme.RideSharingTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RideSharingTheme {
                AppNavGraph()
            }
        }
    }
}


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    val context=LocalContext.current
    val userId= SPData.getUserEmail(context)

    NavHost(
        navController = navController,
        startDestination = AppRoutes.Splash.route
    ) {
        composable(AppRoutes.Splash.route) {
            RideSharingStartScreen(navController = navController)
        }

        composable(AppRoutes.Login.route) {
            LoginScreen(navController = navController)
        }

        composable(AppRoutes.Register.route) {
            RegisterScreen(navController = navController)
        }

        composable(AppRoutes.Home.route) {
//            CampusRideHomeScreen()

            CampusRideHomeScreen(
                onFindRide = { pickup, destination, date->
                    navController.currentBackStackEntry?.savedStateHandle?.apply {
                        set("searchPickup", pickup)
                        set("searchDestination", destination)
                        set("searchDate", date)
                    }
                    navController.navigate("availableRides")
                },
                onOfferRide = {
                    // Connect to offer ride when its destination is added.
//                    navController.navigate(AppRoutes.OfferRide.route)
                    navController.navigate(AppRoutes.OfferRide.route)

                },
                onMyRides = {
                    // Connect to My Rides when its destination is added.
                    navController.navigate(AppRoutes.MyRides.route)
                },
                onMyBookings = {
                    navController.navigate(AppRoutes.MyBookings.route)
                },
                onSavedRoutes = {
                    // Connect to saved routes when its destination is added.
                    navController.navigate(AppRoutes.SavedRoute.route)

                },
                onRideClick = { ride ->
                    // Connect to ride details when its destination is added.
                },
                onProfileClick = {
                    navController.navigate(AppRoutes.Profile.route)
                }
            )
        }


        composable(AppRoutes.SavedRoute.route) {
            SavedRoutesScreen(
                userId = userId,
                onBack = { navController.popBackStack() },
                onFindRides = { pickup, destination, date ->
                    navController.currentBackStackEntry?.savedStateHandle?.apply {
                        set("searchPickup", pickup)
                        set("searchDestination", destination)
                        set("searchDate", date)
                    }
                    navController.navigate("availableRides")
                }
            )
        }

        composable(AppRoutes.MyBookings.route) {
            MyBookingsScreen(
                userId = userId,
                onBack = { navController.popBackStack() },
                onRideClick = { rideId ->
                    navController.navigate("rideDetails/$rideId")
                }
            )
        }

        composable("availableRides") {
            val search = navController.previousBackStackEntry?.savedStateHandle

            AvailableRidesScreen(
                pickup = search?.get<String>("searchPickup").orEmpty(),
                destination = search?.get<String>("searchDestination").orEmpty(),
                travelDate = search?.get<String>("searchDate").orEmpty(),
                onBack = { navController.popBackStack() },
                onRideClick = { rideId ->
                    navController.navigate("rideDetails/$rideId")
                }
            )
        }

        composable("rideRequests/{rideId}") { entry ->
            RideRequestsScreen(
                rideId = entry.arguments?.getString("rideId").orEmpty(),
                userId = userId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.OfferRide.route) {
            OfferRideScreen(
                onBack = {
                    navController.popBackStack()
                },
                onRidePublished = {
                    navController.popBackStack()
                }
            )
        }

        composable(AppRoutes.MyRides.route) {
            MyRidesScreen(
                onBack = {
                    navController.popBackStack()
                },
                onRideClick={rideId->
                    navController.navigate("rideDetails/$rideId")

                }
            )
        }

        composable("rideDetails/{rideId}") { entry ->
            val rideId = entry.arguments?.getString("rideId").orEmpty()

            RideDetailsScreen(
                rideId = rideId,
                onBack = { navController.popBackStack() },
                onManageRequests = { rideId ->
                    navController.navigate("rideRequests/$rideId")
                }
            )
        }

        composable(AppRoutes.Profile.route) {
            ProfileScreen(
                onBack = {
                    navController.popBackStack()
                },
                onLogout = {
                    // Clear the stored email using your AppUserData logout/clear method.
                    navController.navigate(AppRoutes.Login.route) {
                        popUpTo(AppRoutes.Home.route) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }


    }

}


@Composable
fun RideSharingStartScreen(navController: NavController) {

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        delay(3000)

        if(SPData.getLoginStatus(context))
        {
            navController.navigate(AppRoutes.Home.route) {
                popUpTo(AppRoutes.Splash.route) {
                    inclusive = true
                }
            }
        }else{
            navController.navigate(AppRoutes.Login.route) {
                popUpTo(AppRoutes.Splash.route) {
                    inclusive = true
                }
            }
        }



    }

    WelComeScreenDesign()
}


@Composable
fun WelComeScreenDesign() {
    val context = LocalContext.current

    val logoScale = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(50f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
        textAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
        textOffsetY.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 800, delayMillis = 300)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color = BackgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = "App Logo",
                modifier = Modifier
                    .size(200.dp)
                    .graphicsLayer(
                        scaleX = logoScale.value,
                        scaleY = logoScale.value
                    )
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "By",
                color = Color.LightGray,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset(y = textOffsetY.value.dp)
                    .alpha(textAlpha.value)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Kola Rachana",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset(y = textOffsetY.value.dp)
                    .alpha(textAlpha.value)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WelComeScreenDesignPreview() {
    WelComeScreenDesign()
}