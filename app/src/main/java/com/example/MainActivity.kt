package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CustomChart
import com.example.ui.components.LogoMark
import com.example.ui.dashboard.IeltsState
import com.example.data.SupabaseClient
import com.example.ui.glass.BlurBlobsBackground
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassTheme
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.Path
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*

// Structured Application Screens
sealed class Screen {
    object Landing : Screen()
    object Login : Screen()
    object Dashboard : Screen()
}

// Inner tab selectors inside Dashboard Screen
enum class DashboardTab {
    CHART_SCORES,
    PATHWAY_MAP,
    PRACTICE_TIMER,
    VOCAB_LAB,
    AI_INSIGHTS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                // Initialize IELTS global interactive client state
                val ieltsState = remember { IeltsState() }
                var currentScreen by remember { mutableStateOf<Screen>(Screen.Landing) }
                val context = LocalContext.current

                // Check Supabase session on app startup
                LaunchedEffect(Unit) {
                    ieltsState.checkSupabaseSession(context)
                    if (ieltsState.isLoggedIn.value) {
                        currentScreen = Screen.Dashboard
                        ieltsState.syncScoresFromSupabase()
                    }
                }
                
                BlurBlobsBackground {
                    Crossfade(
                        targetState = currentScreen,
                        animationSpec = tween(durationMillis = 600, easing = EaseInOutCubic),
                        label = "MainScreenCrossfade"
                    ) { screen ->
                        when (screen) {
                            is Screen.Landing -> LandingScreen(
                                state = ieltsState,
                                onGetStarted = { currentScreen = Screen.Dashboard },
                                onLoginClick = { currentScreen = Screen.Login }
                            )
                            is Screen.Login -> LoginScreen(
                                state = ieltsState,
                                onLoginSuccess = { currentScreen = Screen.Dashboard },
                                onBack = { currentScreen = Screen.Landing }
                            )
                            is Screen.Dashboard -> DashboardScreen(
                                state = ieltsState,
                                onSignOut = { currentScreen = Screen.Landing }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// LANDING / HERO SCREEN
// ==========================================
@Composable
fun LandingScreen(
    state: IeltsState,
    onGetStarted: () -> Unit,
    onLoginClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Header Brand Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoMark(size = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "IELTS Journey",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassTheme.TextPrimary,
                        letterSpacing = 0.5.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                )
            }
            
            // Minimalist Outline Login Trigger
            Button(
                onClick = onLoginClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, GlassTheme.CardBorder),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text("Login", color = GlassTheme.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Center visual rotating branding logo
        val infiniteTransition = rememberInfiniteTransition(label = "LogoPulse")
        val animatedPulseScale by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "Pulse"
        )
        
        LogoMark(
            size = 130.dp,
            modifier = Modifier
                .drawBehind {
                    // Draw soft lilac radial glow ring behind logo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(GlassTheme.SoftLavender.copy(alpha = 0.25f), Color.Transparent),
                            radius = size.width * 0.7f
                        ),
                        radius = size.width * 0.7f
                    )
                }
                .graphicsLayer(scaleX = animatedPulseScale, scaleY = animatedPulseScale)
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Large Hero Title
        Text(
            text = "Track your IELTS\nJourney Beautifully",
            style = TextStyle(
                fontSize = 32.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                color = GlassTheme.TextPrimary,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.5).sp,
                fontFamily = FontFamily.SansSerif
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Subtitle
        Text(
            text = "Visualize progress, balance sections, and improve strategically.",
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                color = GlassTheme.TextSecondary,
                textAlign = TextAlign.Center,
                fontFamily = FontFamily.SansSerif
            ),
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(44.dp))

        // Floating Band Cards around Hero
        Text(
            text = "INTERACTIVE MOCK DESIGN PROFILE",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = GlassTheme.TextSecondary.copy(alpha = 0.8f),
                letterSpacing = 1.5.sp
            )
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Grid-like Asymmetrical configuration of requested floating band scores
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Reading 7.0 (Image 3 cyan-highlight inspired)
                FloatingCard(
                    title = "Reading",
                    band = "7.0",
                    accentColor = GlassTheme.MintAccent,
                    isCompleted = true,
                    delay = 0
                )
                // Speaking 7.5 (Lilac highlight)
                FloatingCard(
                    title = "Speaking",
                    band = "7.5",
                    accentColor = GlassTheme.SoftLavender,
                    isCompleted = true,
                    delay = 500
                )
                // Task 2 6.5 (Peach/Coral highlight)
                FloatingCard(
                    title = "Writing: Task 2",
                    band = "6.5",
                    accentColor = GlassTheme.CoralAccent,
                    isCompleted = false,
                    delay = 1000
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Listening 6.5 (Periwinkle highlight)
                FloatingCard(
                    title = "Listening",
                    band = "6.5",
                    accentColor = GlassTheme.AccentPurple,
                    isCompleted = true,
                    delay = 250
                )
                // Task 1 6.0 (Slate highlight)
                FloatingCard(
                    title = "Writing: Task 1",
                    band = "6.0",
                    accentColor = GlassTheme.TextSecondary.copy(alpha = 0.2f),
                    isCompleted = false,
                    delay = 750
                )
                
                // Cumulative Overall Badge
                GlassCard(
                    cornerRadius = 24.dp,
                    isFloating = true,
                    backgroundColor = GlassTheme.AccentPurple.copy(alpha = 0.15f),
                    floatDelayMillis = 1200,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Overall Band", fontSize = 10.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.SemiBold)
                        Text("7.0", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary)
                        Text("Visual Goal: 7.5", fontSize = 9.sp, color = GlassTheme.AccentPurple, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        // Get Started Action Button (Image 3 gradient / bright periwinkle inspired)
        Button(
            onClick = onGetStarted,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp), clip = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                GlassTheme.AccentPurple,
                                GlassTheme.SoftLavender
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Get Started Now",
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Instant visual sandboxing. No sign-up required.",
            style = TextStyle(
                fontSize = 11.sp,
                color = GlassTheme.TextSecondary,
                fontWeight = FontWeight.Normal
            )
        )
    }
}

@Composable
fun FloatingCard(
    title: String,
    band: String,
    accentColor: Color,
    isCompleted: Boolean,
    delay: Int
) {
    GlassCard(
        cornerRadius = 24.dp,
        isFloating = true,
        floatDelayMillis = delay,
        floatDistance = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GlassTheme.TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(accentColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCompleted) "Target Achieved" else "Focus Area",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = GlassTheme.TextSecondary
                    )
                }
            }
            Text(
                text = band,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = GlassTheme.TextPrimary
            )
        }
    }
}


// ==========================================
// LOGIN SCREEN (Frosted Glass Profile)
// ==========================================
@Composable
fun LoginScreen(
    state: IeltsState,
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Simple elegant back trigger
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.2f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = GlassTheme.TextPrimary)
            }
        }
        
        Spacer(modifier = Modifier.height(30.dp))

        LogoMark(size = 80.dp)
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = if (isRegisterMode) "Create Account" else "Welcome Back",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = GlassTheme.TextPrimary,
            fontFamily = FontFamily.SansSerif
        )
        Text(
            text = if (isRegisterMode) "Register your unique Username to sync progress." else "Access your IELTS dashboard profiles securely.",
            fontSize = 13.sp,
            color = GlassTheme.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )

        // Frosted Glass Form Container
        GlassCard(
            cornerRadius = 32.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "USERNAME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { 
                        username = it.take(20).replace(" ", "") 
                        state.apiErrorMessage.value = ""
                    },
                    placeholder = { Text("e.g. alexmercer", color = GlassTheme.TextSecondary.copy(alpha = 0.6f)) },
                    maxLines = 1,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GlassTheme.AccentPurple,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                )

                Text(
                    text = "PASSWORD",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { 
                        password = it
                        state.apiErrorMessage.value = ""
                    },
                    placeholder = { Text("••••••••", color = GlassTheme.TextSecondary.copy(alpha = 0.6f)) },
                    maxLines = 1,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GlassTheme.AccentPurple,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                // Render Connection Status Helper
                if (!SupabaseClient.isConfigured()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .background(Color.Yellow.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .border(1.dp, Color.Yellow.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "⚠ Supabase credentials are placeholder values. Click Skip to enter Sandbox mode, or tap the gear in dashboard to set credentials dynamically.",
                            fontSize = 11.sp,
                            color = GlassTheme.TextPrimary,
                            lineHeight = 14.sp
                        )
                    }
                }

                if (state.apiErrorMessage.value.isNotEmpty()) {
                    Text(
                        text = state.apiErrorMessage.value,
                        color = Color(0xFFE57373),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Sign In / Register Action
                Button(
                    onClick = {
                        if (username.isEmpty() || password.isEmpty()) {
                            state.apiErrorMessage.value = "Username and password cannot be empty"
                        } else if (password.length < 6) {
                            state.apiErrorMessage.value = "Password must be at least 6 characters"
                        } else {
                            scope.launch {
                                val success = if (isRegisterMode) {
                                    state.handleSignUp(username, password)
                                } else {
                                    state.handleLogin(username, password)
                                }
                                if (success) {
                                    onLoginSuccess()
                                }
                            }
                        }
                    },
                    enabled = !state.isSyncing.value,
                    colors = ButtonDefaults.buttonColors(containerColor = GlassTheme.AccentPurple),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (state.isSyncing.value) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (isRegisterMode) "Register Username" else "Sign In with GlassID",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Toggle register mode
                Text(
                    text = if (isRegisterMode) "Already have an account? Sign In" else "Don't have an account? Sign Up",
                    color = GlassTheme.SoftLavender,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isRegisterMode = !isRegisterMode }
                        .padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Guest fast-track fallback
                Button(
                    onClick = onLoginSuccess,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Skip & Enter Sandbox", color = GlassTheme.TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


// ==========================================
// MASTER DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(
    state: IeltsState,
    onSignOut: () -> Unit
) {
    var activeTab by remember { mutableStateOf(DashboardTab.CHART_SCORES) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            // High fidelity floating glass bottom navigation (respecting navigationBars safe padding)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = Color(0x33FFFFFF) // slightly richer back backdrop
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomNavItem(
                            icon = Icons.Default.Star,
                            label = "Scores",
                            isActive = activeTab == DashboardTab.CHART_SCORES,
                            onClick = { activeTab = DashboardTab.CHART_SCORES }
                        )

                        BottomNavItem(
                            icon = Icons.Default.LocationOn,
                            label = "Milestones",
                            isActive = activeTab == DashboardTab.PATHWAY_MAP,
                            onClick = { activeTab = DashboardTab.PATHWAY_MAP }
                        )

                        BottomNavItem(
                            icon = Icons.Default.PlayArrow,
                            label = "Prep Hub",
                            isActive = activeTab == DashboardTab.PRACTICE_TIMER,
                            onClick = { activeTab = DashboardTab.PRACTICE_TIMER }
                        )

                        BottomNavItem(
                            icon = Icons.Default.Edit,
                            label = "Vocab",
                            isActive = activeTab == DashboardTab.VOCAB_LAB,
                            onClick = { activeTab = DashboardTab.VOCAB_LAB }
                        )

                        BottomNavItem(
                            icon = Icons.Default.Info,
                            label = "Coach AI",
                            isActive = activeTab == DashboardTab.AI_INSIGHTS,
                            onClick = { activeTab = DashboardTab.AI_INSIGHTS }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            var showSettingsDialog by remember { mutableStateOf(false) }

            // Connect Hub Dialog
            if (showSettingsDialog) {
                Dialog(onDismissRequest = { showSettingsDialog = false }) {
                    var urlField by remember { mutableStateOf(com.example.data.RailwayClient.activeUrl) }
                    var selectedProvider by remember { mutableStateOf(state.backendProvider.value) }
                    var checkStatus by remember { mutableStateOf("Idle") } // "Idle", "Checking", "Online", "Offline"
                    var latencyText by remember { mutableStateOf("") }
                    val context = LocalContext.current

                    GlassCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        backgroundColor = Color(0xEC161224) // high contrast dark backdrop
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Cloud Connect Hub",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassTheme.TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Configure your secure IELTS tracking database",
                                fontSize = 11.sp,
                                color = GlassTheme.TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Provider Selector Row
                            Text(
                                text = "ACTIVE DATABASE SYNCHRONIZER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassTheme.AccentPurple,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            
                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { selectedProvider = "railway" },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedProvider == "railway") GlassTheme.AccentPurple else Color.Transparent,
                                        contentColor = GlassTheme.TextPrimary
                                    ),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Railway Server", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { selectedProvider = "supabase" },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedProvider == "supabase") GlassTheme.AccentPurple else Color.Transparent,
                                        contentColor = GlassTheme.TextPrimary
                                    ),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Supabase Cloud", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (selectedProvider == "railway") {
                                // Railway Configurations
                                Text(
                                    text = "RAILWAY HOST IP OR DOMAIN URL",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GlassTheme.AccentPurple,
                                    modifier = Modifier.align(Alignment.Start)
                                )
                                
                                Spacer(modifier = Modifier.height(4.dp))

                                OutlinedTextField(
                                    value = urlField,
                                    onValueChange = { urlField = it },
                                    placeholder = { Text("e.g. https://your-app.railway.app", fontSize = 12.sp, color = Color.White.copy(0.3f)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GlassTheme.AccentPurple,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                        focusedTextColor = GlassTheme.TextPrimary,
                                        unfocusedTextColor = GlassTheme.TextPrimary
                                    ),
                                    textStyle = TextStyle(fontSize = 13.sp),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Connectivity Checking Console Info
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                checkStatus = "Checking"
                                                val start = System.currentTimeMillis()
                                                try {
                                                    val testBaseUrl = if (urlField.endsWith("/")) urlField else "$urlField/"
                                                    val okHttpClient = okhttp3.OkHttpClient.Builder()
                                                        .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                                                        .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                                                        .build()
                                                    val moshi = com.squareup.moshi.Moshi.Builder()
                                                        .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
                                                        .build()
                                                    val testRetrofit = retrofit2.Retrofit.Builder()
                                                        .baseUrl(testBaseUrl)
                                                        .client(okHttpClient)
                                                        .addConverterFactory(retrofit2.converter.moshi.MoshiConverterFactory.create(moshi))
                                                        .build()
                                                    val testApi = testRetrofit.create(com.example.data.RailwayApi::class.java)
                                                    
                                                    val res = testApi.checkHealth()
                                                    if (res.isSuccessful) {
                                                        latencyText = "${System.currentTimeMillis() - start} ms"
                                                        checkStatus = "Online"
                                                    } else {
                                                        checkStatus = "Offline"
                                                    }
                                                } catch (e: Exception) {
                                                    checkStatus = "Offline"
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White.copy(alpha = 0.1f),
                                            contentColor = GlassTheme.TextPrimary
                                        ),
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Test Ping Link", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val indicatorColor = when (checkStatus) {
                                            "Checking" -> Color(0xFFFFB300)
                                            "Online" -> Color(0xFF00E676)
                                            "Offline" -> Color(0xFFFF1744)
                                            else -> Color.White.copy(alpha = 0.3f)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(indicatorColor, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = when (checkStatus) {
                                                "Checking" -> "Testing..."
                                                "Online" -> "Online ($latencyText)"
                                                "Offline" -> "Ping Failed"
                                                else -> "Not tested"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = indicatorColor
                                        )
                                    }
                                }
                            } else {
                                // Supabase informational metrics
                                Text(
                                    text = "Authenticates directly via Supabase endpoints securely using your compiled .env details.",
                                    fontSize = 11.sp,
                                    color = GlassTheme.TextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Dialog Option Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showSettingsDialog = false },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                                ) {
                                    Text("Cancel", fontSize = 13.sp, color = GlassTheme.TextPrimary)
                                }

                                Button(
                                    onClick = {
                                        if (selectedProvider == "railway") {
                                            com.example.data.RailwayClient.updateCredentials(context, urlField)
                                        }
                                        state.setBackendProvider(selectedProvider)
                                        showSettingsDialog = false
                                        scope.launch {
                                            state.syncScoresFromSupabase()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GlassTheme.AccentPurple)
                                ) {
                                    Text("Apply & Save", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Dashboard Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Hello, ${state.currentUsername.value}!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassTheme.TextPrimary
                    )
                    Text(
                        text = "IELTS Tracker Studio • 2026",
                        fontSize = 11.sp,
                        color = GlassTheme.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color.White.copy(alpha = 0.25f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = GlassTheme.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Profile Ring Button with LogOut option
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color.White.copy(alpha = 0.25f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Logout",
                            tint = GlassTheme.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Crossfade transitions of active dashboard tabs
            Crossfade(
                targetState = activeTab,
                animationSpec = tween(durationMillis = 400),
                label = "DashboardTabCrossfade"
            ) { tab ->
                when (tab) {
                    DashboardTab.CHART_SCORES -> AnalyticsAndScoreView(state = state)
                    DashboardTab.PATHWAY_MAP -> MilestonePathwayView(state = state)
                    DashboardTab.PRACTICE_TIMER -> PracticeHubTimerView(state = state)
                    DashboardTab.VOCAB_LAB -> com.example.ui.dashboard.IeltsVocabularyLabScreen(state = state)
                    DashboardTab.AI_INSIGHTS -> com.example.ui.dashboard.AiScoresInsightsView(state = state)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// Nav items styled purely in glass style
@Composable
fun RowScope.BottomNavItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val duration = 250
    val activeColor = GlassTheme.AccentPurple
    val inactiveColor = GlassTheme.TextSecondary

    val animatedIconColor by animateColorAsState(
        targetValue = if (isActive) activeColor else inactiveColor,
        animationSpec = tween(duration),
        label = "IconColor"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp, bottom = 2.dp)
                .background(
                    color = if (isActive) activeColor.copy(alpha = 0.12f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = animatedIconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = animatedIconColor,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}


// ==========================================
// 1. ANALYTICS & SCORE ADJUSTER VIEW
// ==========================================
@Composable
fun AnalyticsAndScoreView(state: IeltsState) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        
        // Circular Large Score Gauge Chart Module
        GlassCard(
            cornerRadius = 36.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Circular arc canvas drawing
                Box(
                    modifier = Modifier.size(105.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val overall = state.computedOverallBand
                    val fraction = overall / 9.0f
                    
                    Canvas(modifier = Modifier.size(100.dp)) {
                        val strokeWidth = 10.dp.toPx()
                        // Draw empty background track
                        drawArc(
                            color = Color.White.copy(alpha = 0.15f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        // Draw illuminated band progress arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    GlassTheme.AccentPurple,
                                    GlassTheme.SoftLavender,
                                    GlassTheme.CoralAccent,
                                    GlassTheme.AccentPurple
                                )
                            ),
                            startAngle = 135f,
                            sweepAngle = 270f * fraction,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "%.1f", overall),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GlassTheme.TextPrimary
                        )
                        Text(
                            text = "OVERALL BAND",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassTheme.TextSecondary,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Diagnostic Stats summary
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IELTS Core Metrics",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = GlassTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "IELTS uses specific nearest 0.5 arithmetic calculations.",
                        fontSize = 10.sp,
                        color = GlassTheme.TextSecondary,
                        lineHeight = 14.sp
                    )
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Target", fontSize = 9.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.SemiBold)
                            Text(String.format(Locale.US, "%.1f", state.targetScore.value), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlassTheme.AccentPurple)
                        }
                        Column {
                            Text("Status", fontSize = 9.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.SemiBold)
                            val difference = state.computedOverallBand - state.targetScore.value
                            val label = when {
                                difference >= 0f -> "Achieved!"
                                else -> String.format(Locale.US, "-%.1f left", -difference)
                            }
                            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (difference >= 0) Color(0xFF66BB6A) else GlassTheme.CoralAccent)
                        }
                    }
                }
            }
        }

        // Section adjusters Header
        Text(
            text = "SECTION SCORE SIMULATOR",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = GlassTheme.TextSecondary,
                letterSpacing = 1.2.sp
            ),
            modifier = Modifier.padding(top = 4.dp)
        )

        // Reading Score Adjuster Bar
        InteractiveScoreAdjuster(
            title = "Reading Module",
            scoreState = state.readingBand.value,
            accentColor = GlassTheme.MintAccent,
            onDecrement = { state.adjustScore("Reading", -0.5f) },
            onIncrement = { state.adjustScore("Reading", 0.5f) }
        )

        // Listening Score Adjuster Bar
        InteractiveScoreAdjuster(
            title = "Listening Module",
            scoreState = state.listeningBand.value,
            accentColor = GlassTheme.AccentPurple,
            onDecrement = { state.adjustScore("Listening", -0.5f) },
            onIncrement = { state.adjustScore("Listening", 0.5f) }
        )

        // Speaking Score Adjuster Bar
        InteractiveScoreAdjuster(
            title = "Speaking Module",
            scoreState = state.speakingBand.value,
            accentColor = GlassTheme.SoftLavender,
            onDecrement = { state.adjustScore("Speaking", -0.5f) },
            onIncrement = { state.adjustScore("Speaking", 0.5f) }
        )

        // Writing Score Adjuster Block combining Task 1 and Task 2 (Image 3 peach style)
        GlassCard(cornerRadius = 28.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Writing Module Overall", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary)
                        Text("Task 1 is weighted 33%, Task 2 is weighted 67%", fontSize = 9.sp, color = GlassTheme.TextSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .background(GlassTheme.CoralAccent.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "🔥 %.1f", state.computedWritingBand),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GlassTheme.TextPrimary
                        )
                    }
                }

                // Divider line
                Box(
                    modifier = Modifier.fillMaxWidth().height(1.dp)
                        .background(Color.White.copy(alpha = 0.15f))
                        .padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Task 1 Sub-Slider Adjuster
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Task 1 (Academic Reports)", fontSize = 11.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { state.adjustScore("Task1", -0.5f) },
                            modifier = Modifier.size(24.dp).background(Color.White.copy(alpha = 0.2f), CircleShape)
                        ) { Text("-", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary) }
                        Text(
                            String.format(Locale.US, "%.1f", state.task1Band.value),
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassTheme.TextPrimary
                        )
                        IconButton(
                            onClick = { state.adjustScore("Task1", 0.5f) },
                            modifier = Modifier.size(24.dp).background(Color.White.copy(alpha = 0.2f), CircleShape)
                        ) { Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary) }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Task 2 Sub-Slider Adjuster
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Task 2 (Opinion Essays)", fontSize = 11.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { state.adjustScore("Task2", -0.5f) },
                            modifier = Modifier.size(24.dp).background(Color.White.copy(alpha = 0.2f), CircleShape)
                        ) { Text("-", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary) }
                        Text(
                            String.format(Locale.US, "%.1f", state.task2Band.value),
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassTheme.TextPrimary
                        )
                        IconButton(
                            onClick = { state.adjustScore("Task2", 0.5f) },
                            modifier = Modifier.size(24.dp).background(Color.White.copy(alpha = 0.2f), CircleShape)
                        ) { Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary) }
                    }
                }
            }
        }

        // Linear Progress trajectory Line Chart Graph
        GlassCard(cornerRadius = 32.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                CustomChart(records = state.historyLog.toList())
                
                Spacer(modifier = Modifier.height(14.dp))
                
                // Add test Record action
                Button(
                    onClick = {
                        val calendar = Calendar.getInstance()
                        val month = calendar.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.US) ?: "May"
                        val day = String.format(Locale.US, "%02d", calendar.get(Calendar.DAY_OF_MONTH))
                        state.recordNewMockExam("$month $day")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, "Add Exam", modifier = Modifier.size(16.dp), tint = GlassTheme.TextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Current Simulated Trial", color = GlassTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Score Bar Line Adjustment subcomponent
@Composable
fun InteractiveScoreAdjuster(
    title: String,
    scoreState: Float,
    accentColor: Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    GlassCard(cornerRadius = 28.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(accentColor, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Text("-", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary)
                }

                Text(
                    text = String.format(Locale.US, "%.1f", scoreState),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GlassTheme.TextPrimary,
                    modifier = Modifier.width(42.dp),
                    textAlign = TextAlign.Center
                )

                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlassTheme.TextPrimary)
                }
            }
        }
    }
}


// ==========================================
// 2. MILESTONES PATHWAY VIEW (Image 4 style)
// ==========================================
@Composable
fun MilestonePathwayView(state: IeltsState) {
    Column {
        Text(
            text = "GUIDED MILESTONE PATHS",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = GlassTheme.TextSecondary,
                letterSpacing = 1.2.sp
            ),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Vertical timeline connector draw behind
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Draw a subtle vertical pathway dotted connection track (Image 4 pathway style)
                    val startX = 42.dp.toPx()
                    drawLine(
                        color = GlassTheme.SoftLavender.copy(alpha = 0.3f),
                        start = Offset(startX, 100f),
                        end = Offset(startX, size.height - 100f),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                    )
                }
        ) {
            state.roadmaps.forEachIndexed { index, node ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Timeline node bubble index identifier (e.g. 01, 02)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = if (node.isCompleted) GlassTheme.AccentPurple else Color.White.copy(alpha = 0.2f),
                                shape = CircleShape
                            )
                            .border(
                                width = 1.dp,
                                color = if (node.isCompleted) GlassTheme.SoftLavender else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (node.isCompleted) {
                            Icon(Icons.Default.Check, "Complete", modifier = Modifier.size(16.dp), tint = Color.White)
                        } else {
                            Text(
                                text = "0${index + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassTheme.TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Milestone card containing expand lists
                    var isExpanded by remember { mutableStateOf(index == 2) } // pre-expand step 3 as default working demo
                    
                    GlassCard(
                        cornerRadius = 28.dp,
                        modifier = Modifier.weight(1f),
                        onClick = { isExpanded = !isExpanded }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = node.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GlassTheme.TextPrimary
                                    )
                                    Text(
                                        text = node.subtitle,
                                        fontSize = 10.sp,
                                        color = GlassTheme.TextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expand",
                                    tint = GlassTheme.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Dynamic expand checklists
                            AnimatedVisibility(
                                visible = isExpanded,
                                modifier = Modifier.padding(top = 10.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                        .padding(12.dp)
                                ) {
                                    val checkedStates = remember { mutableStateListOf(*node.tasks.toTypedArray()) }
                                    
                                    checkedStates.forEachIndexed { taskIdx, (taskLabel, done) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val nextState = !done
                                                    checkedStates[taskIdx] = taskLabel to nextState
                                                    
                                                    // Auto trigger milestone completion if all checked
                                                    node.isCompleted = checkedStates.all { it.second }
                                                },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .background(
                                                        color = if (done) GlassTheme.SoftLavender else Color.Transparent,
                                                        shape = CircleShape
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (done) GlassTheme.SoftLavender else GlassTheme.TextSecondary.copy(alpha = 0.5f),
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (done) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Done",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = taskLabel,
                                                fontSize = 11.sp,
                                                color = if (done) GlassTheme.TextSecondary else GlassTheme.TextPrimary,
                                                fontWeight = FontWeight.Medium,
                                                lineHeight = 14.sp
                                            )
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
}


// ==========================================
// 3. INTERACTIVE PRACTICE TIMER HUB
// ==========================================
@Composable
fun PracticeHubTimerView(state: IeltsState) {
    val coroutineScope = rememberCoroutineScope()
    
    // Timer state configurations
    var durationSeconds by remember { mutableStateOf(120) } // Default Speaking 2 Min Cue Trial
    var secondsLeft by remember { mutableStateOf(120) }
    var isTimerRunning by remember { mutableStateOf(false) }

    // Sample question database mock triggers
    var selectedModuleType by remember { mutableStateOf("Speaking") }
    var mockPromptCard by remember { mutableStateOf(SpeakingPrompts.first()) }
    
    // Coroutine counter timer loop
    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning) {
            while (secondsLeft > 0 && isTimerRunning) {
                delay(1000)
                secondsLeft -= 1
            }
            if (secondsLeft == 0) {
                isTimerRunning = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        
        // Active Countdown glass panel
        GlassCard(cornerRadius = 32.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PRACTICE DRILLS STOPWATCH",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextSecondary,
                    letterSpacing = 1.sp
                )
                
                Spacer(modifier = Modifier.height(14.dp))

                // Beautiful glowing visual clock dial canvas
                Box(
                    modifier = Modifier.size(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val progressFraction = if (durationSeconds > 0) secondsLeft.toFloat() / durationSeconds else 0f
                    
                    Canvas(modifier = Modifier.size(120.dp)) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            style = Stroke(width = 8.dp.toPx())
                        )
                        drawArc(
                            color = GlassTheme.SoftLavender,
                            startAngle = -90f,
                            sweepAngle = 360f * progressFraction,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Format timing outputs digital readout MM:SS
                    val minutes = secondsLeft / 60
                    val seconds = secondsLeft % 60
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", minutes, seconds),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassTheme.TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stopwatch controllers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Reset Button
                    Button(
                        onClick = {
                            isTimerRunning = false
                            secondsLeft = durationSeconds
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset", color = GlassTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Play / Pause Toggle Button
                    Button(
                        onClick = { isTimerRunning = !isTimerRunning },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTimerRunning) GlassTheme.CoralAccent else GlassTheme.AccentPurple
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(100.dp)
                    ) {
                        Text(
                            text = if (isTimerRunning) "Pause" else "Start",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Quick stopwatch shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickTimeShortcut(label = "Speaking cue Part 2 (2m)", currentSelected = durationSeconds == 120) {
                        durationSeconds = 120
                        secondsLeft = 120
                        isTimerRunning = false
                    }
                    QuickTimeShortcut(label = "Reading section limit (15m)", currentSelected = durationSeconds == 900) {
                        durationSeconds = 900
                        secondsLeft = 900
                        isTimerRunning = false
                    }
                    QuickTimeShortcut(label = "Writing exam limit (40m)", currentSelected = durationSeconds == 2400) {
                        durationSeconds = 2400
                        secondsLeft = 2400
                        isTimerRunning = false
                    }
                }
            }
        }

        // Section header for generating Mock Exam content cards
        Text(
            text = "MOCK DRILL GENERATOR",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = GlassTheme.TextSecondary,
                letterSpacing = 1.2.sp
            ),
            modifier = Modifier.padding(top = 4.dp)
        )

        // Tab selection representing module card generator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Speaking", "Reading", "Writing").forEach { tabUnit ->
                val isSelectedUnit = selectedModuleType == tabUnit
                Button(
                    onClick = {
                        selectedModuleType = tabUnit
                        mockPromptCard = when (tabUnit) {
                            "Speaking" -> SpeakingPrompts.random()
                            "Reading" -> ReadingPrompts.random()
                            else -> WritingPrompts.random()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelectedUnit) GlassTheme.AccentPurple else Color.White.copy(alpha = 0.15f)
                    ),
                    border = BorderStroke(1.dp, if (isSelectedUnit) GlassTheme.SoftLavender else Color.White.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Text(
                        text = tabUnit,
                        color = if (isSelectedUnit) Color.White else GlassTheme.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Animated Glass Prompt Card item generated
        GlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(GlassTheme.SoftLavender.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "OFFICIAL PART 2 TOPIC",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassTheme.TextPrimary
                        )
                    }

                    // Regenerate trigger
                    IconButton(
                        onClick = {
                            mockPromptCard = when (selectedModuleType) {
                                "Speaking" -> SpeakingPrompts.random()
                                "Reading" -> ReadingPrompts.random()
                                else -> WritingPrompts.random()
                            }
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "New Sample",
                            tint = GlassTheme.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Actual prompted cards text
                Text(
                    text = mockPromptCard.question,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextPrimary,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Suggested Focus Strategy",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassTheme.AccentPurple
                    )
                    Text(
                        text = mockPromptCard.strategy,
                        fontSize = 11.sp,
                        color = GlassTheme.TextSecondary,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun QuickTimeShortcut(
    label: String,
    currentSelected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = label,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = if (currentSelected) GlassTheme.SoftLavender else GlassTheme.TextSecondary,
        modifier = Modifier
            .background(
                color = if (currentSelected) GlassTheme.SoftLavender.copy(alpha = 0.15f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

// ==========================================
// MOCK HIGH QUALITY IELTS PROMPTS DATABASE
// ==========================================
data class promptSample(val question: String, val strategy: String)

val SpeakingPrompts = listOf(
    promptSample(
        question = "Describe a beautiful city you have visited. You should say: where it is, when you went there, what you did there, and explain why you think it is beautiful.",
        strategy = "Spend 1 min planning keywords. Use descriptive idioms like 'breathtaking scenery' and keep speaking with a steady pace for full 2 mins."
    ),
    promptSample(
        question = "Describe an interesting conversation you had with a family member. You should say who it was with, what topic was discussed, and explain why it was interesting.",
        strategy = "Express emotive ranges using conditional clauses (e.g. 'If we hadn't talked about that during dinner, I probably would have missed...')."
    ),
    promptSample(
        question = "Describe an electronic device that has been extremely useful in your studies. You should say what it is, how often you use it, and explain why it has helped you.",
        strategy = "Connect your ideas with sophisticated transitions: 'With respect to academic performance', 'Furthermore', 'Arguably the primary reason'."
    )
)

val ReadingPrompts = listOf(
    promptSample(
        question = "Trial Section: Isolating 'YES / NO / NOT GIVEN'. Analyze the paragraph: 'Recent innovations in bio-plastics suggest that starch-based composites break down 4x faster.' Question: Starch-based polymers are standard alternatives because of speed.",
        strategy = "Answer: NOT GIVEN. Watch for false comparisons! 'Recent innovations suggest speed' does not make them the industrial 'standard alternatives'."
    ),
    promptSample(
        question = "Trial Section: Matching Headings to paragraphs. A paragraph covering historical climate shifts in ancient volcanic zones.",
        strategy = "Read first/last sentences to grasp global topic flow first, scanning text for technical synonyms like 'seismic event' to 'earthquake'."
    )
)

val WritingPrompts = listOf(
    promptSample(
        question = "Task 2 Essay: Some people argue that digital devices should be banned in public schools, while others call for active integration. Discuss both views and give your opinion.",
        strategy = "Aim for 4 concise paragraphs. Paragraph 2: Ban advantages (avoiding attention traps). Paragraph 3: Active integrations merits. Conclusion: Balanced stance."
    ),
    promptSample(
        question = "Task 1 Report: A dual line graph demonstrating manufacturing metrics and energy outputs between Germany and France from 2020 to 2025.",
        strategy = "Begin with a concise introduction paraphrasing graph labels. Provide a clear 'Overview paragraph' citing major peaks and valleys."
    )
)
