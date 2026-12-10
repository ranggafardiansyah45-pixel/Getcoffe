package com.getcoffe.app

import android.os.Bundle
import com.getcoffe.app.data.notification.PushTokenRepository
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import com.getcoffe.app.data.auth.AuthRepository
import com.getcoffe.app.ui.cashier.CashierCatalogScreen
import com.getcoffe.app.ui.cashier.CashierOrdersScreen
import com.getcoffe.app.ui.dashboard.OwnerDashboardScreen
import com.getcoffe.app.ui.settings.CustomerWebSettingsScreen
import com.getcoffe.app.ui.barista.BaristaProductionScreen
import com.getcoffe.app.data.profile.StaffContext
import com.getcoffe.app.data.profile.StaffProfileRepository
import com.getcoffe.app.ui.theme.Cream
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.GetcoffeTheme
import com.getcoffe.app.ui.theme.SoftTaupe
import com.getcoffe.app.ui.theme.Taupe
import com.getcoffe.app.ui.theme.WhiteCream
import kotlinx.coroutines.launch

private data class NavigationItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val navigationItems = listOf(
    NavigationItem("Pesanan", Icons.Outlined.ReceiptLong),
    NavigationItem("Menu", Icons.Outlined.GridView),
    NavigationItem("Meja", Icons.Outlined.TableRestaurant),
    NavigationItem("Laporan", Icons.Outlined.Assessment),
    NavigationItem("Pengaturan", Icons.Outlined.Settings),
    NavigationItem("Produksi", Icons.Outlined.ReceiptLong)
)

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun requestNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GetcoffeTheme {
                GetcoffeApp(
                    onSessionReady = { requestNotificationPermission() }
                )
            }
        }
    }
}

@Composable
fun GetcoffeApp(onSessionReady: () -> Unit) {
    var hasSession by remember { mutableStateOf<Boolean?>(null) }
    var startupError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(hasSession) {
        if (hasSession == true) {
            onSessionReady()
        }
    }

    LaunchedEffect(Unit) {
        try {
            hasSession = AuthRepository.hasSession()
        } catch (error: Exception) {
            startupError = error.message ?: "Gagal memeriksa sesi Supabase."
            hasSession = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Cream
    ) {
        when (hasSession) {
            null -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Espresso)
            }

            false -> LoginScreen(
                initialError = startupError,
                onLogin = { email, password ->
                    scope.launch {
                        try {
                            startupError = null
                            AuthRepository.signIn(email, password)
                            hasSession = true
                        } catch (error: Exception) {
                            startupError = error.message
                                ?: "Login gagal. Periksa email dan password."
                        }
                    }
                },
                errorMessage = startupError
            )

            true -> GetcoffeHome(
                onLogout = {
                    scope.launch {
                        try {
                            try {
                                PushTokenRepository.unregisterCurrentDeviceToken()
                            } catch (_: Exception) {
                                // Logout tetap dilanjutkan jika penghapusan token gagal.
                            }
                            AuthRepository.signOut()
                            hasSession = false
                            startupError = null
                        } catch (error: Exception) {
                            startupError = error.message ?: "Logout gagal."
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun LoginScreen(
    initialError: String?,
    errorMessage: String?,
    onLogin: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(errorMessage) {
        loading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GetcoffeCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Getcoffe",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Espresso
                )
                Text(
                    text = "Masuk ke akun pengelola",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Taupe
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    )
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    )
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (!initialError.isNullOrBlank()) {
                    Text(
                        text = initialError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        loading = true
                        onLogin(email.trim(), password)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = email.isNotBlank() &&
                        password.isNotBlank() && !loading
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Masuk")
                    }
                }
            }
        }
    }
}

@Composable
private fun GetcoffeHome(onLogout: () -> Unit) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    var showOrderList by remember { mutableStateOf(false) }
    var staffContext by remember { mutableStateOf<StaffContext?>(null) }
    var loading by remember { mutableStateOf(true) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        profileError = null
        try {
            staffContext = StaffProfileRepository.getCurrentStaffContext()
            try {
                PushTokenRepository.registerCurrentDeviceToken()
            } catch (_: Exception) {
                // Registrasi token dapat dicoba kembali saat token diperbarui.
            }
        } catch (error: Exception) {
            staffContext = null
            profileError = error.message ?: "Gagal mengambil data profil staf."
        } finally {
            loading = false
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTablet) 32.dp else 18.dp)
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1100.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Getcoffe",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Espresso
                )
                Text(
                    text = "Cafe Management System",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Taupe
                )

                Spacer(modifier = Modifier.height(28.dp))

                GetcoffeCard(modifier = Modifier.fillMaxWidth()) {
                    when {
                        loading -> {
                            CircularProgressIndicator(color = Espresso)
                            Text(
                                text = "Memuat profil dan outlet...",
                                color = Taupe
                            )
                        }

                        profileError != null -> {
                            Text(
                                text = "Profil tidak dapat dimuat",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Espresso
                            )
                            Text(
                                text = profileError ?: "Terjadi kesalahan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { reloadKey++ }) {
                                    Text("Coba lagi")
                                }
                                Button(onClick = onLogout) {
                                    Text("Keluar")
                                }
                            }
                        }

                        staffContext != null -> {
                            val staff = staffContext!!
                            val displayName = staff.fullName
                                ?.takeIf { it.isNotBlank() }
                                ?: staff.email
                                ?: "Staf"

                            Text(
                                text = "Selamat datang,",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Taupe
                            )
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Espresso
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Outlet",
                                style = MaterialTheme.typography.labelMedium,
                                color = Taupe
                            )
                            Text(
                                text = staff.outletName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Espresso
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Role: ${staff.role.replaceFirstChar { it.uppercase() }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Taupe
                            )
                            staff.email?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Taupe
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onLogout) {
                                Text("Keluar")
                            }
                        }
                    }
                }
            }

            if (selectedIndex == 0 && staffContext != null) {
                if (showOrderList) {
                    CashierOrdersScreen(
                        outletId = staffContext!!.outletId,
                        cashierId = staffContext!!.userId,
                        role = staffContext!!.role,
                        onBack = { showOrderList = false },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    CashierCatalogScreen(
                        outletId = staffContext!!.outletId,
                        userId = staffContext!!.userId,
                        onShowOrders = { showOrderList = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (selectedIndex == 3 && staffContext != null) {
                if (staffContext!!.role.lowercase() in setOf("owner", "manager")) {
                    OwnerDashboardScreen(
                        outletId = staffContext!!.outletId,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Dashboard hanya dapat diakses Owner atau Manager.",
                            color = Taupe,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (selectedIndex == 4 && staffContext != null) {
                CustomerWebSettingsScreen(
                    role = staffContext!!.role,
                    modifier = Modifier.weight(1f)
                )
            } else if (selectedIndex == 5 && staffContext?.role?.lowercase() == "barista") {
                BaristaProductionScreen(
                    outletId = staffContext!!.outletId,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                GetcoffeNavigationBar(
                    selectedIndex = selectedIndex,
                    onSelect = {
                        selectedIndex = it
                        showOrderList = false
                    },
                    compact = isTablet,
                    role = staffContext?.role.orEmpty()
                )
            }
        }
    }
}

@Composable
private fun GetcoffeNavigationBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    compact: Boolean,
    role: String
) {
    val visibleNavigationItems = navigationItems.withIndex().filter { (index, _) ->
        if (role.lowercase() == "barista") index == 5 else index != 5
    }

    Row(
        modifier = Modifier
            .background(
                color = WhiteCream.copy(alpha = 0.94f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleNavigationItems.forEach { (index, item) ->
            val selected = selectedIndex == index

            Surface(
                onClick = { onSelect(index) },
                shape = RoundedCornerShape(50),
                color = if (selected) SoftTaupe.copy(alpha = 0.35f)
                else Color.Transparent
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 12.dp,
                        vertical = 8.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) SoftTaupe.copy(alpha = 0.55f)
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = Espresso,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Text(
                        text = item.title,
                        color = Espresso,
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontWeight = if (selected) FontWeight.Bold
                        else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
