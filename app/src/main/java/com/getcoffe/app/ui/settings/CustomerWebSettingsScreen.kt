package com.getcoffe.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.Taupe
import com.getcoffe.app.ui.theme.WhiteCream

@Composable
fun CustomerWebSettingsScreen(
    role: String,
    modifier: Modifier = Modifier
) {
    val canManage = role.lowercase() in setOf("owner", "manager")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineMedium,
            color = Espresso,
            fontWeight = FontWeight.Bold
        )

        if (!canManage) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = WhiteCream),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "Pengaturan integrasi hanya dapat diakses Owner atau Manager.",
                    modifier = Modifier.padding(20.dp),
                    color = Taupe
                )
            }
            return@Column
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = WhiteCream),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Hubungkan Web Pelanggan",
                    style = MaterialTheme.typography.titleLarge,
                    color = Espresso,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Status koneksi",
                    style = MaterialTheme.typography.labelMedium,
                    color = Taupe
                )

                Text(
                    text = "Belum terhubung",
                    style = MaterialTheme.typography.titleMedium,
                    color = Espresso,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Website pelanggan Getcoffe belum tersedia. " +
                        "Pengaturan koneksi akan aktif setelah website Stage B dibuat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Taupe
                )

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    label = { Text("URL Website Pelanggan") },
                    placeholder = { Text("Tersedia setelah Stage B") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    label = { Text("Kode Koneksi") },
                    placeholder = { Text("Menunggu website Stage B") },
                    singleLine = true
                )

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false
                ) {
                    Text("Hubungkan Website")
                }

                Text(
                    text = "Fitur tes koneksi dan pemutusan koneksi akan tersedia " +
                        "setelah endpoint website pelanggan siap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Taupe
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = WhiteCream),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "QR Meja",
                    style = MaterialTheme.typography.titleLarge,
                    color = Espresso,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "QR untuk setiap meja akan mengarah ke menu website " +
                        "pelanggan dengan nomor meja yang sesuai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Taupe
                )

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false
                ) {
                    Text("Buat QR Meja")
                }

                Text(
                    text = "Generator QR akan aktif setelah domain website tersedia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Taupe
                )
            }
        }
    }
}
