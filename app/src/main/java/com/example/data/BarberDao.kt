package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BarberDao {
    // Barbers
    @Query("SELECT * FROM barbers")
    fun getAllBarbers(): Flow<List<Barber>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBarber(barber: Barber)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBarbers(barbers: List<Barber>)

    // Services
    @Query("SELECT * FROM services")
    fun getAllServices(): Flow<List<BarberService>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: BarberService)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(services: List<BarberService>)

    // Appointments (Schedules)
    @Query("SELECT * FROM appointments ORDER BY dateTimeMillis ASC")
    fun getAllAppointments(): Flow<List<Appointment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: Appointment)

    @Update
    suspend fun updateAppointment(appointment: Appointment)

    @Query("UPDATE appointments SET status = 'CANCELADO' WHERE id = :id")
    suspend fun cancelAppointment(id: Int)

    @Query("UPDATE appointments SET ratingGiven = :rating, feedback = :feedback WHERE id = :id")
    suspend fun rateAppointment(id: Int, rating: Int, feedback: String)
}
