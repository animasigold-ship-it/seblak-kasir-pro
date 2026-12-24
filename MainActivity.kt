package com.kasirseblak.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

private val Red = Color(0xFFC62828)
private val DarkRed = Color(0xFF8E0000)
private val Cream = Color(0xFFFFF8F3)
private fun rupiah(value: Int) = "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(value)

data class MenuItem(val name: String, val price: Int, val stock: Int = 50)
data class Sale(val summary: String, val total: Int, val time: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("kasir_seblak", MODE_PRIVATE)
        setContent {
            var menu by remember {
                mutableStateOf(loadMenu(prefs.getString("menu", null)))
            }
            var sales by remember {
                mutableStateOf(loadSales(prefs.getString("sales", null)))
            }
            var stock by remember { mutableIntStateOf(prefs.getInt("stock", 100)) }
            var tab by remember { mutableStateOf("Kasir") }
            var cart by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
            var spicy by remember { mutableIntStateOf(2) }
            var cash by remember { mutableStateOf("") }
            var notice by remember { mutableStateOf("") }

            fun saveAll() {
                prefs.edit()
                    .putString("menu", menuToJson(menu))
                    .putString("sales", salesToJson(sales))
                    .putInt("stock", stock)
                    .apply()
            }

            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Red, onPrimary = Color.White,
                    secondary = DarkRed, background = Cream,
                    surface = Color.White
                )
            ) {
                Scaffold(
                    topBar = {
                        Column(
                            Modifier.fillMaxWidth().background(Red).padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            Text("🍜 SEBLAK", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                            Text("KASIR PRO • cepat • offline", color = Color.White.copy(alpha = .9f), fontSize = 12.sp)
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = Color.White) {
                            listOf("Dashboard", "Kasir", "Menu", "Stok", "Laporan").forEach { item ->
                                NavigationBarItem(
                                    selected = tab == item,
                                    onClick = { tab = item },
                                    icon = { Text(when(item) { "Dashboard" -> "⌂"; "Kasir" -> "🛒"; "Menu" -> "🍜"; "Stok" -> "📦"; else -> "📊" }, fontSize = 18.sp) },
                                    label = { Text(item, fontSize = 10.sp) }
                                )
                            }
                        }
                    },
                    containerColor = Cream
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                        when (tab) {
                            "Dashboard" -> {
                                Text("Ringkasan Hari Ini", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkRed)
                                Spacer(Modifier.height(12.dp))
                                StatCard("Total penjualan", rupiah(sales.sumOf { it.total }))
                                StatCard("Jumlah transaksi", sales.size.toString())
                                StatCard("Stok bahan (perkiraan)", "$stock porsi")
                                Spacer(Modifier.height(12.dp))
                                Text("Transaksi terbaru", fontWeight = FontWeight.Bold)
                                sales.takeLast(5).reversed().forEach { Text("• ${it.summary} — ${rupiah(it.total)}", modifier = Modifier.padding(vertical = 5.dp)) }
                            }
                            "Kasir" -> {
                                Text("Pilih Menu", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkRed)
                                Text("Level pedas: $spicy", color = DarkRed)
                                Slider(value = spicy.toFloat(), onValueChange = { spicy = it.toInt() }, valueRange = 0f..5f, steps = 4)
                                LazyColumn(Modifier.weight(1f)) {
                                    items(menu) { m ->
                                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(m.name, fontWeight = FontWeight.Bold)
                                                    Text(rupiah(m.price), color = Red)
                                                }
                                                Text("−", modifier = Modifier.clickable { val n = (cart[m.name] ?: 0) - 1; cart = if (n <= 0) cart - m.name else cart + (m.name to n) }.padding(10.dp), fontSize = 22.sp)
                                                Text("${cart[m.name] ?: 0}", fontWeight = FontWeight.Bold)
                                                Text("+", modifier = Modifier.clickable { cart = cart + (m.name to ((cart[m.name] ?: 0) + 1)) }.padding(10.dp), color = Red, fontSize = 22.sp)
                                            }
                                        }
                                    }
                                }
                                val total = menu.sumOf { it.price * (cart[it.name] ?: 0) }
                                Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("Total: ${rupiah(total)}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Red)
                                        OutlinedTextField(value = cash, onValueChange = { cash = it.filter(Char::isDigit) }, label = { Text("Uang diterima (Rp)") }, modifier = Modifier.fillMaxWidth())
                                        val paid = cash.toIntOrNull() ?: 0
                                        Text("Kembalian: ${rupiah((paid - total).coerceAtLeast(0))}")
                                        Button(
                                            onClick = {
                                                if (total > 0 && paid >= total) {
                                                    val desc = cart.filterValues { it > 0 }.entries.joinToString { "${it.key} x${it.value}" } + " • Pedas $spicy"
                                                    sales = sales + Sale(desc, total, System.currentTimeMillis().toString())
                                                    stock = (stock - cart.values.sum()).coerceAtLeast(0)
                                                    cart = emptyMap(); cash = ""; saveAll(); notice = "Transaksi berhasil disimpan"
                                                } else notice = "Isi keranjang dan pastikan uang cukup"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = Red)
                                        ) { Text("BAYAR & SIMPAN TRANSAKSI") }
                                        if (notice.isNotBlank()) Text(notice, color = DarkRed)
                                    }
                                }
                            }
                            "Menu" -> {
                                Text("Daftar Menu", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkRed)
                                var newName by remember { mutableStateOf("") }
                                var newPrice by remember { mutableStateOf("") }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(newName, { newName = it }, label = { Text("Nama menu") }, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedTextField(newPrice, { newPrice = it.filter(Char::isDigit) }, label = { Text("Harga") }, modifier = Modifier.weight(1f))
                                }
                                Button(onClick = {
                                    val p = newPrice.toIntOrNull()
                                    if (newName.isNotBlank() && p != null && p > 0) {
                                        menu = menu + MenuItem(newName.trim(), p); newName = ""; newPrice = ""; saveAll()
                                    }
                                }, colors = ButtonDefaults.buttonColors(containerColor = Red), modifier = Modifier.fillMaxWidth()) { Text("Tambah Menu") }
                                LazyColumn {
                                    items(menu) { m ->
                                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) { Text(m.name, fontWeight = FontWeight.Bold); Text(rupiah(m.price)) }
                                            Text("Hapus", color = Red, modifier = Modifier.clickable { menu = menu.filterNot { it.name == m.name }; saveAll() }.padding(8.dp))
                                        }
                                        Divider()
                                    }
                                }
                            }
                            "Stok" -> {
                                Text("Stok Bahan / Porsi", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkRed)
                                Text("Stok ini adalah pencatat jumlah porsi, bukan inventaris per bahan.")
                                Spacer(Modifier.height(12.dp))
                                StatCard("Perkiraan stok tersedia", "$stock porsi")
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(onClick = { stock = (stock - 1).coerceAtLeast(0); saveAll() }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("− 1") }
                                    Spacer(Modifier.width(12.dp))
                                    Button(onClick = { stock += 1; saveAll() }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("+ 1") }
                                    Spacer(Modifier.width(12.dp))
                                    OutlinedButton(onClick = { stock = 100; saveAll() }) { Text("Atur 100") }
                                }
                            }
                            else -> {
                                Text("Laporan Penjualan", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DarkRed)
                                StatCard("Total seluruh penjualan", rupiah(sales.sumOf { it.total }))
                                StatCard("Total transaksi", sales.size.toString())
                                LazyColumn {
                                    items(sales.reversed()) { s ->
                                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Column(Modifier.padding(12.dp)) {
                                                Text(s.summary, fontWeight = FontWeight.Bold)
                                                Text(rupiah(s.total), color = Red)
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
}

@Composable
private fun StatCard(title: String, value: String) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.Gray, fontSize = 13.sp)
            Text(value, color = DarkRed, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun loadMenu(raw: String?): List<MenuItem> {
    if (raw.isNullOrBlank()) return listOf(
        MenuItem("Seblak Original", 10000), MenuItem("Seblak Ceker", 15000),
        MenuItem("Seblak Seafood", 18000), MenuItem("Seblak Komplit", 20000),
        MenuItem("Seblak Tulang", 16000)
    )
    return try {
        val a = JSONArray(raw); (0 until a.length()).map { val o = a.getJSONObject(it); MenuItem(o.getString("name"), o.getInt("price")) }
    } catch (_: Exception) { emptyList() }
}
private fun menuToJson(items: List<MenuItem>) = JSONArray().apply {
    items.forEach { put(JSONObject().put("name", it.name).put("price", it.price)) }
}.toString()
private fun loadSales(raw: String?): List<Sale> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val a = JSONArray(raw); (0 until a.length()).map { val o = a.getJSONObject(it); Sale(o.getString("summary"), o.getInt("total"), o.getString("time")) }
    } catch (_: Exception) { emptyList() }
}
private fun salesToJson(items: List<Sale>) = JSONArray().apply {
    items.forEach { put(JSONObject().put("summary", it.summary).put("total", it.total).put("time", it.time)) }
}.toString()
