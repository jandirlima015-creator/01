package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "barbers")
data class Barber(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val role: String,
    val rating: Double,
    val ratingCount: Int,
    val avatar: String, // name of icon or synthetic identifier
    val specialties: String, // comma-separated strings
    val about: String
)

@Entity(tableName = "services")
data class BarberService(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Double,
    val durationMinutes: Int,
    val description: String,
    val category: String // "Cabelo", "Barba", "Combos", "Outros"
)

@Entity(tableName = "appointments")
data class Appointment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val barberId: Int,
    val barberName: String,
    val serviceId: Int,
    val serviceName: String,
    val servicePrice: Double,
    val dateTimeMillis: Long,
    val status: String, // "CONFIRMADO", "CANCELADO"
    val note: String = "",
    val ratingGiven: Int = 0,
    val feedback: String = ""
)
