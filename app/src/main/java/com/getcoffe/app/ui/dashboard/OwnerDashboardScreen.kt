package com.getcoffe.app.ui.dashboard

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.getcoffe.app.data.dashboard.OwnerDashboardExporter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.getcoffe.app.data.dashboard.DashboardBestSelling
import com.getcoffe.app.data.dashboard.DashboardPaymentMethod
import com.getcoffe.app.data.dashboard.DashboardPeakHour
import com.getcoffe.app.data.dashboard.DashboardShift
import com.getcoffe.app.data.dashboard.OwnerDashboardData
import com.getcoffe.app.data.dashboard.OwnerDashboardRepository
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.Taupe
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dashboardLocale = Locale("id", "ID")

private fun rupiah(value: Double): String =
    NumberFormat.getCurrencyInstance(dashboardLocale)
        .format(value)
        .substringBefore(",") 

private fun paymentLabel(method: String): String =
    when (method.lowercase()) {
        "cash" -> "Tunai"
        "qris" -> "QRIS"
        "debit" -> "Debit"
        else -> method
    }

@Composable
fun OwnerDashboardScreen(
    outletId: String,
    modifier: Modifier = Modifier
) {
    var dashboard by remember { mutableStateOf<OwnerDashboardData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var exportMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                dashboard?.let {
                    OwnerDashboardExporter.exportCsv(context, uri, it)
                    exportMessage = "Laporan CSV berhasil disimpan."
                }
            } catch (error: Exception) {
                exportMessage = error.message ?: "Gagal mengekspor CSV."
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                dashboard?.let {
                    OwnerDashboardExporter.exportPdf(context, uri, it)
                    exportMessage = "Laporan PDF berhasil disimpan."
                }
            } catch (error: Exception) {
                exportMessage = error.message ?: "Gagal mengekspor PDF."
            }
        }
    }

    LaunchedEffect(outletId, refreshKey) {
        loading = true
        errorMessage = null
        try {
            dashboard = OwnerDashboardRepository.getDashboard(outletId)
        } catch (error: Exception) {
            errorMessage = error.message ?: "Gagal memuat dashboard."
        } finally {
            loading = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Dashboard",
                style = MaterialTheme.typography.headlineMedium,
                color = Espresso
            )
            Text(
                LocalDate.now(ZoneId.of("Asia/Jakarta")).format(
                    DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", dashboardLocale)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Taupe
            )
        }

        when {
            loading -> {
                CircularProgressIndicator(color = Espresso)
                Text("Memuat ringkasan outlet...", color = Taupe)
            }

            errorMessage != null -> {
                GetcoffeCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Dashboard tidak dapat dimuat", color = Espresso)
                    Text(
                        errorMessage ?: "Terjadi kesalahan.",
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(onClick = { refreshKey++ }) {
                        Text("Coba lagi")
                    }
                }
            }

            dashboard != null -> {
                val data = dashboard!!

                Text(
                    "Ringkasan hari ini",
                    style = MaterialTheme.typography.titleLarge,
                    color = Espresso
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard("Omzet", rupiah(data.summary.revenue), Modifier.weight(1f))
                    MetricCard(
                        "Jumlah pesanan",
                        data.summary.orderCount.toString(),
                        Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        "Rata-rata pesanan",
                        rupiah(data.summary.averageOrderValue),
                        Modifier.weight(1f)
                    )
                    MetricCard(
                        "Waktu produksi",
                        data.summary.averageProductionMinutes?.let {
                            "${"%.1f".format(dashboardLocale, it)} menit"
                        } ?: "Belum tersedia",
                        Modifier.weight(1f)
                    )
                }

                DashboardSection("Menu terlaris") {
                    if (data.bestSelling.isEmpty()) {
                        EmptyDashboardText("Belum ada data penjualan menu.")
                    } else {
                        data.bestSelling.forEachIndexed { index, item ->
                            BestSellingRow(index + 1, item)
                        }
                    }
                }

                DashboardSection("Jam ramai") {
                    if (data.peakHours.isEmpty()) {
                        EmptyDashboardText("Belum ada data pesanan.")
                    } else {
                        data.peakHours.forEach { PeakHourRow(it) }
                    }
                }

                DashboardSection("Metode pembayaran") {
                    if (data.paymentMethods.isEmpty()) {
                        EmptyDashboardText("Belum ada pembayaran hari ini.")
                    } else {
                        data.paymentMethods.forEach { PaymentMethodRow(it) }
                    }
                }

                DashboardSection("Rekap shift kasir") {
                    if (data.shifts.isEmpty()) {
                        EmptyDashboardText("Belum ada shift hari ini.")
                    } else {
                        data.shifts.forEach { ShiftRow(it) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { csvLauncher.launch("laporan-getcoffe.csv") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ekspor CSV")
                    }
                    Button(
                        onClick = { pdfLauncher.launch("laporan-getcoffe.pdf") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ekspor PDF")
                    }
                }

                exportMessage?.let {
                    Text(
                        text = it,
                        color = if (it.startsWith("Laporan")) Espresso
                        else MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = { refreshKey++ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Muat ulang dashboard")
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    GetcoffeCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = Taupe)
        Text(value, style = MaterialTheme.typography.titleMedium, color = Espresso)
    }
}

@Composable
private fun DashboardSection(
    title: String,
    content: @Composable () -> Unit
) {
    GetcoffeCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Espresso)
        Spacer(modifier = Modifier.height(4.dp))
        content()
    }
}

@Composable
private fun EmptyDashboardText(message: String) {
    Text(message, style = MaterialTheme.typography.bodyMedium, color = Taupe)
}

@Composable
private fun BestSellingRow(rank: Int, item: DashboardBestSelling) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("$rank. ${item.name}", color = Espresso)
        Text("${item.quantity} terjual", color = Taupe)
    }
}

@Composable
private fun PeakHourRow(item: DashboardPeakHour) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "%02d:00–%02d:00".format(item.hour, (item.hour + 1) % 24),
            color = Espresso
        )
        Text("${item.orderCount} pesanan", color = Taupe)
    }
}

@Composable
private fun PaymentMethodRow(item: DashboardPaymentMethod) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(paymentLabel(item.method), color = Espresso)
            Text(rupiah(item.amount), color = Espresso)
        }
        Text(
            "${item.transactionCount} transaksi",
            style = MaterialTheme.typography.bodySmall,
            color = Taupe
        )
    }
}

@Composable
private fun ShiftRow(item: DashboardShift) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            "Kasir ${item.cashierId.take(8)}",
            style = MaterialTheme.typography.titleSmall,
            color = Espresso
        )
        Text("Modal awal: ${rupiah(item.openingCash)}", color = Taupe)
        Text(
            "Kas seharusnya: ${item.expectedCash?.let(::rupiah) ?: "Belum dihitung"}",
            color = Taupe
        )
        Text(
            "Kas akhir: ${item.closingCash?.let(::rupiah) ?: "Shift masih terbuka"}",
            color = Taupe
        )
    }
}
