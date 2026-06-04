package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val type: String, // "INCOME" (Pemasukan) atau "EXPENSE" (Pengeluaran)
    val category: String, // Kategori (misal: "Makanan", "Transportasi", "Gaji", dsb)
    val date: Long, // Waktu transaksi dalam milidetik (timestamp)
    val note: String // Catatan tambahan
)
