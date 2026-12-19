
package com.tizichi.shippernote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Black = Color(0xFF000000)
private val Glass = Color(0xFF171C27)
private val Blue = Color(0xFF55A7FF)
private val White = Color(0xFFF5F7FF)
private val Muted = Color(0xFF9BA7B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ShipperNoteApp()
        }
    }
}

@Composable
fun ShipperNoteApp() {
    var page by remember { mutableIntStateOf(0) }
    var frosted by remember { mutableStateOf(true) }

    val tabs = listOf("Ghi chú", "Tiến độ", "Thông tin", "Cài đặt")
    val icons = listOf("📝", "📦", "👤", "⚙️")

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Black,
            surface = Glass,
            primary = Blue,
            onBackground = White,
            onSurface = White
        )
    ) {
        Scaffold(
            containerColor = Black,
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFF10141D),
                    contentColor = White
                ) {
                    tabs.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = page == index,
                            onClick = { page = index },
                            icon = {
                                Text(icons[index], fontSize = 19.sp)
                            },
                            label = {
                                Text(title, fontSize = 10.sp)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Blue,
                                selectedTextColor = Blue,
                                indicatorColor = Color(0xFF24364F),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Black)
                    .padding(padding)
                    .padding(horizontal = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(22.dp))

                Text(
                    "SHIPPER NOTE",
                    color = Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(8.dp))

                when (page) {
                    0 -> NotesScreen(frosted)
                    1 -> ProgressScreen(frosted)
                    2 -> CustomerScreen(frosted)
                    3 -> SettingsScreen(frosted) {
                        frosted = it
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun GlassCard(
    frosted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (frosted) Glass else Color(0xFF101010),
                RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                if (frosted) Color(0xFF34445C) else Color(0xFF292929),
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
fun ScreenTitle(title: String, subtitle: String) {
    Text(title, color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(5.dp))
    Text(subtitle, color = Muted, fontSize = 13.sp)
    Spacer(Modifier.height(20.dp))
}

@Composable
fun NotesScreen(frosted: Boolean) {
    var content by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("Ghi chú hôm nay") }

    ScreenTitle("Ghi chú", "Lưu thông tin giao hàng nhanh chóng")

    GlassCard(frosted) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Tên trang") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("Nội dung ghi chú") },
            placeholder = { Text("Nhập nội dung tại đây...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            minLines = 5
        )

        Spacer(Modifier.height(12.dp))
        Text("Nhấn Enter để xuống dòng", color = Muted, fontSize = 12.sp)
    }

    Spacer(Modifier.height(16.dp))
    Button(
        onClick = { content = "" },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Blue)
    ) {
        Text("Xóa nội dung")
    }
}

@Composable
fun ProgressScreen(frosted: Boolean) {
    ScreenTitle("Tiến độ", "Theo dõi công việc giao hàng")

    var done by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    GlassCard(frosted) {
        Text("Tiến độ hôm nay", color = White, fontSize = 18.sp,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("$done / $total đơn hoàn thành", color = Blue, fontSize = 22.sp)
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
            color = Blue,
            trackColor = Color(0xFF303744)
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { total++ }) {
                Text("+ Thêm đơn")
            }
            OutlinedButton(onClick = {
                if (done < total) done++
            }) {
                Text("Hoàn thành")
            }
        }
    }
}

@Composable
fun CustomerScreen(frosted: Boolean) {
    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("") }

    ScreenTitle("Thông tin", "Danh bạ khách hàng")

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Tìm tên khách hàng...") },
        singleLine = true
    )

    Spacer(Modifier.height(14.dp))

    GlassCard(frosted) {
        Text("Thêm khách hàng", color = Blue, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên khách hàng *") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Số điện thoại") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Địa chỉ") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (name.isNotBlank()) {
                    selected = name
                    name = ""
                    phone = ""
                    address = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Thêm khách")
        }
    }

    Spacer(Modifier.height(14.dp))

    if (selected.isNotBlank() &&
        selected.contains(search, ignoreCase = true)
    ) {
        GlassCard(frosted) {
            Text(selected, color = White, fontWeight = FontWeight.Bold)
            Text("Thông tin khách hàng vừa nhập", color = Muted)
        }
    }
}

@Composable
fun SettingsScreen(
    frosted: Boolean,
    onFrostedChange: (Boolean) -> Unit
) {
    ScreenTitle("Cài đặt", "Tùy chỉnh giao diện ứng dụng")

    GlassCard(frosted) {
        Text("Giao diện", color = Blue, fontSize = 18.sp,
            fontWeight = FontWeight.Bold)

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Kính mờ Liquid Glass", color = White)
                Text(
                    "Bật hoặc tắt hiệu ứng kính toàn ứng dụng",
                    color = Muted,
                    fontSize = 12.sp
                )
            }

            Switch(
                checked = frosted,
                onCheckedChange = onFrostedChange
            )
        }

        HorizontalDivider(color = Color(0xFF343C4A))

        Spacer(Modifier.height(12.dp))
        Text("Chế độ AMOLED", color = White)
        Text("Nền đen giúp tiết kiệm pin trên màn hình AMOLED.",
            color = Muted, fontSize = 12.sp)
    }

    Spacer(Modifier.height(14.dp))

    GlassCard(frosted) {
        Text("Thông tin ứng dụng", color = Blue,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("SHIPPER NOTE", color = White)
        Text("Phiên bản thử nghiệm 0.1", color = Muted)
        Text("Dành cho công việc giao hàng cá nhân", color = Muted)
    }
}
