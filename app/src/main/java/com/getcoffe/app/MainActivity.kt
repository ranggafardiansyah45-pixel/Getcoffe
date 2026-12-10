package com.getcoffe.app

import android.os.Bundle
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.getcoffe.app.ui.theme.Cream
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.GetcoffeTheme
import com.getcoffe.app.ui.theme.SoftTaupe
import com.getcoffe.app.ui.theme.Taupe
import com.getcoffe.app.ui.theme.WhiteCream

private data class NavigationItem(
    val title: String,
    val icon: ImageVector
)

private val navigationItems = listOf(
    NavigationItem("Pesanan", Icons.Outlined.ReceiptLong),
    NavigationItem("Menu", Icons.Outlined.GridView),
    NavigationItem("Meja", Icons.Outlined.TableRestaurant),
    NavigationItem("Laporan", Icons.Outlined.Assessment),
    NavigationItem("Pengaturan", Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GetcoffeTheme {
                GetcoffeApp()
            }
        }
    }
}

@Composable
fun GetcoffeApp() {
    var selectedIndex by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Cream
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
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

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Cafe Management System",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Taupe
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    GetcoffeCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Getcoffe",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Espresso
                        )

                        Text(
                            text = "Sistem manajemen cafe dan kedai kopi.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Taupe
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GetcoffeNavigationBar(
                        selectedIndex = selectedIndex,
                        onSelect = { selectedIndex = it },
                        compact = isTablet
                    )
                }
            }
        }
    }
}

@Composable
private fun GetcoffeNavigationBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    compact: Boolean
) {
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
        navigationItems.forEachIndexed { index, item ->
            val selected = selectedIndex == index

            androidx.compose.material3.Surface(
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
