package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.Transaction
import com.example.data.TransactionRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.CategoryShare
import com.example.viewmodel.FinanceUiState
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.FinanceViewModelFactory
import com.example.viewmodel.MonthlyExpenseBar
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = TransactionRepository(database.transactionDao())

        setContent {
            MyApplicationTheme {
                val viewModel: FinanceViewModel = viewModel(
                    factory = FinanceViewModelFactory(repository)
                )
                FinanceDashboardScreen(viewModel = viewModel)
            }
        }
    }
}

// Utility formatting for Indonesian Rupiah
fun formatRupiah(value: Double): String {
    val symbols = DecimalFormatSymbols().apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val df = DecimalFormat("#,##0", symbols)
    return "Rp " + df.format(value)
}

// Format Unix Timestamp to Date string "dd MMM yyyy"
fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}

// Helper to assign icons matching categorized inputs
fun getCategoryIcon(category: String, type: String): ImageVector {
    if (type == "INCOME") return Icons.Filled.DateRange // Wallet represent (using calendar icon as representation in standard core)
    return when (category) {
        "Makanan" -> Icons.Default.Favorite
        "Belanja" -> Icons.Default.ShoppingCart
        "Transportasi" -> Icons.Default.Place
        "Utilitas" -> Icons.Default.Home
        "Hiburan" -> Icons.Default.Star
        "Gaji" -> Icons.Default.Check
        else -> Icons.Default.List
    }
}

// Helper to assign beautiful colors matching categorized inputs
fun getCategoryColor(category: String, type: String): Color {
    if (type == "INCOME") return Color(0xFF10B981) // Emerald Green
    return when (category) {
        "Makanan" -> Color(0xFFF87171) // Red-Pink
        "Belanja" -> Color(0xFFFB923C) // Orange
        "Transportasi" -> Color(0xFF60A5FA) // Sky Blue
        "Utilitas" -> Color(0xFF34D399) // Emerald-Teal
        "Hiburan" -> Color(0xFFC084FC) // Purple
        else -> Color(0xFF94A3B8) // Slate Gray
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceDashboardScreen(viewModel: FinanceViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(0) } // 0 = Daftar Transaksi, 1 = Grafik & Analisis
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF14B8A6)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = "Logo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Uangku",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 20.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF0F766E),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .testTag("add_transaction_fab")
                    .padding(bottom = 16.dp, end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Catatan",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main Summary Panel (Atmosphere Gradient Backdrop)
            SummaryCard(
                balance = uiState.balance,
                totalIncome = uiState.totalIncome,
                totalExpense = uiState.totalExpense
            )

            // Dynamic Segment Tab Bar
            TabSelector(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tab View Content Block with animation
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { index ->
                when (index) {
                    0 -> TransactionListTab(
                        transactions = uiState.transactions,
                        onDeleteTransaction = { viewModel.deleteTransaction(it) }
                    )
                    1 -> VisualAnalysisTab(
                        monthlyExpenses = uiState.monthlyExpenses,
                        categoryShares = uiState.categoryShares
                    )
                }
            }
        }

        // Add Transaction Dialog Modal Popup (Filled Forms)
        if (showAddDialog) {
            AddTransactionDialog(
                onDismiss = { showAddDialog = false },
                onSave = { amount, type, category, note, timestamp ->
                    viewModel.addTransaction(amount, type, category, timestamp, note)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun SummaryCard(
    balance: Double,
    totalIncome: Double,
    totalExpense: Double
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F766E), // Dark Teal
                            Color(0xFF115E59)  // Deep Forest Teal
                        )
                    )
                )
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = "Total Saldo Bersih",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = formatRupiah(balance),
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            // Horizontal Line
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.15f),
                thickness = 1.dp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Mini Income / Expense Rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Income column
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp, // Pointing up as income
                            contentDescription = "Plus",
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Pemasukan",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            text = formatRupiah(totalIncome),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Expense column
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown, // Pointing down as expense
                            contentDescription = "Minus",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Pengeluaran",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            text = formatRupiah(totalExpense),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TabSelector(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val tabHeaders = listOf("Semua Transaksi", "Analisis & Grafik")
        tabHeaders.forEachIndexed { index, title ->
            val isSelected = selectedTab == index
            val backgroundCol by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                animationSpec = tween(200)
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) Color(0xFF0F766E) else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(200)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(backgroundCol)
                    .clickable { onTabSelected(index) }
                    .testTag(if (index == 0) "tab_overview" else "tab_charts")
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor
                )
            }
        }
    }
}

@Composable
fun TransactionListTab(
    transactions: List<Transaction>,
    onDeleteTransaction: (Transaction) -> Unit
) {
    if (transactions.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Kosong",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Belum Ada Transaksi",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tekan tombol '+' di bawah kanan untuk mencatat pengeluaran atau pemasukan pertamamu.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Riwayat Catatan",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp, start = 16.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(transactions, key = { it.id }) { item ->
                    TransactionItemRow(
                        item = item,
                        onDeleteClick = { onDeleteTransaction(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionItemRow(
    item: Transaction,
    onDeleteClick: () -> Unit
) {
    val isExpense = item.type == "EXPENSE"
    val amountColor = if (isExpense) Color(0xFFEF4444) else Color(0xFF10B981)
    val amountPrefix = if (isExpense) "-" else "+"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Icon background with thematic color
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(getCategoryColor(item.category, item.type).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getCategoryIcon(item.category, item.type),
                    contentDescription = item.category,
                    tint = getCategoryColor(item.category, item.type),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Text Title Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.note.ifBlank { item.category },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.category} • ${formatDate(item.date)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            // Price/Amount and Delete button
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$amountPrefix ${formatRupiah(item.amount)}",
                    color = amountColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { onDeleteClick() }
                        .testTag("delete_button_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.43f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VisualAnalysisTab(
    monthlyExpenses: List<MonthlyExpenseBar>,
    categoryShares: List<CategoryShare>
) {
    var selectedMonthIndex by remember { mutableStateOf(-1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // SECTION 1: MONTHLY BAR CHART
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Grafik Pengeluaran Bulanan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Total pengeluaran Anda selama 5-6 bulan terakhir",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Rendering of actual bar charts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        monthlyExpenses.forEachIndexed { idx, bar ->
                            val isSelected = selectedMonthIndex == idx
                            val barScale = remember { Animatable(0f) }

                            LaunchedEffect(bar.percentage) {
                                barScale.animateTo(
                                    targetValue = bar.percentage,
                                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 100f)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedMonthIndex = if (isSelected) -1 else idx
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // Track Background Pill structure
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(14.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    )

                                    // Active solid bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight(barScale.value.coerceIn(0.01f, 1f))
                                            .width(14.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = if (isSelected) {
                                                        listOf(Color(0xFFE11D48), Color(0xFFF43F5E))
                                                    } else {
                                                        listOf(Color(0xFF0D9488), Color(0xFF14B8A6))
                                                    }
                                                )
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = bar.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Selected Bar details display drawer
                    if (selectedMonthIndex != -1 && selectedMonthIndex < monthlyExpenses.size) {
                        val selectedBar = monthlyExpenses[selectedMonthIndex]
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F766E).copy(alpha = 0.08f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Detail Bulan " + selectedBar.label,
                                    fontSize = 11.sp,
                                    color = Color(0xFF0F766E),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pengeluaran: ${formatRupiah(selectedBar.amount)}",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // SECTION 2: CATEGORY SHARES
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Proporsi Kategori",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Alokasi pengeluaran bulanan berdasarkan kategori",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (categoryShares.isEmpty()) {
                        Text(
                            text = "Belum ada data pengeluaran dicatat.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            categoryShares.forEach { share ->
                                CategoryProgressRow(share = share)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryProgressRow(share: CategoryShare) {
    val themeColor = getCategoryColor(share.name, "EXPENSE")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(themeColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = share.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = " (${share.count}x)",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                )
            }
            Text(
                text = "${(share.percentage * 100).toInt()}% • ${formatRupiah(share.amount)}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = themeColor
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Linear Progress bar with animation
        val progressVal = remember { Animatable(0f) }
        LaunchedEffect(share.percentage) {
            progressVal.animateTo(
                targetValue = share.percentage,
                animationSpec = tween(600, easing = FastOutSlowInEasing)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressVal.value.coerceIn(0.01f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(themeColor)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTransactionDialog(
    onDismiss: () -> Unit,
    onSave: (amount: Double, type: String, category: String, note: String, timestamp: Long) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var noteStr by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("EXPENSE") } // INCOME atau EXPENSE
    var selectedCategory by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    // List of predefined standard Indonesian categories
    val expenseCategories = listOf("Makanan", "Belanja", "Transportasi", "Utilitas", "Hiburan", "Lainnya")
    val incomeCategories = listOf("Gaji", "Belanja", "Lainnya") // Simplified options (Gaji, etc)

    Dialog(onDismissRequest = { onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Text(
                    text = "Catat Transaksi Baru",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Toggle Type (INCOME vs EXPENSE selector)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(4.dp)
                ) {
                    // EXPENSE Button option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedType == "EXPENSE") Color(0xFFEF4444) else Color.Transparent)
                            .clickable {
                                selectedType = "EXPENSE"
                                selectedCategory = "" // Reset Category
                            }
                            .testTag("transaction_type_expense")
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Pengeluaran (-)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == "EXPENSE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // INCOME Button option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedType == "INCOME") Color(0xFF10B981) else Color.Transparent)
                            .clickable {
                                selectedType = "INCOME"
                                selectedCategory = "Gaji" // Default select
                            }
                            .testTag("transaction_type_income")
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Pemasukan (+)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == "INCOME") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Input FIELD: Amount Sum
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() }) {
                            amountStr = input
                            hasError = false
                        }
                    },
                    label = { Text("Jumlah Nominal (Rp)") },
                    placeholder = { Text("Contoh: 15000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0F766E),
                        focusedLabelColor = Color(0xFF0F766E)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_amount_input"),
                    isError = hasError && amountStr.isBlank()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Input FIELD: Notes
                OutlinedTextField(
                    value = noteStr,
                    onValueChange = {
                        noteStr = it
                        hasError = false
                    },
                    label = { Text("Catatan / Keterangan") },
                    placeholder = { Text("Misal: Makan nasi goreng padang") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0F766E),
                        focusedLabelColor = Color(0xFF0F766E)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_note_input"),
                    isError = hasError && noteStr.isBlank()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Category selection Chip list
                Text(
                    text = "Pilih Kategori",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                val categoriesToRender = if (selectedType == "EXPENSE") expenseCategories else incomeCategories

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoriesToRender.forEach { categoryName ->
                        val isSelected = selectedCategory == categoryName
                        val categoryColor = getCategoryColor(categoryName, selectedType)
                        val chipBgColor = if (isSelected) categoryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        val chipTextColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(chipBgColor)
                                .clickable {
                                    selectedCategory = categoryName
                                    hasError = false
                                }
                                .testTag("category_chip_$categoryName")
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = getCategoryIcon(categoryName, selectedType),
                                    contentDescription = null,
                                    tint = chipTextColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = categoryName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = chipTextColor
                                )
                            }
                        }
                    }
                }

                // Error message banner
                if (hasError) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMsg,
                        color = Color.Red,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions Button Row (Batal vs Simpan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    // Cancel Trigger Button with high contrast
                    TextButton(
                        onClick = { onDismiss() },
                        modifier = Modifier
                            .testTag("cancel_transaction_button")
                            .minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "Batal",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Safe Save Trigger Button
                    Button(
                        onClick = {
                            val amt = amountStr.toDoubleOrNull()
                            if (amt == null || amt <= 0) {
                                errorMsg = "Jumlah nominal harus berupa angka positif!"
                                hasError = true
                            } else if (noteStr.isBlank()) {
                                errorMsg = "Keterangan/Catatan tambahan tidak boleh kosong!"
                                hasError = true
                            } else if (selectedCategory.isBlank()) {
                                errorMsg = "Silakan klik salah satu kategori di atas!"
                                hasError = true
                            } else {
                                onSave(amt, selectedType, selectedCategory, noteStr, System.currentTimeMillis())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0F766E),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .testTag("save_transaction_button")
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }
}
