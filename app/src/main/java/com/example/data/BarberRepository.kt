package com.example.data

import kotlinx.coroutines.flow.Flow

class BarberRepository(private val barberDao: BarberDao) {

    val allBarbers: Flow<List<Barber>> = barberDao.getAllBarbers()
    
    val allServices: Flow<List<BarberService>> = barberDao.getAllServices()
    
    val allAppointments: Flow<List<Appointment>> = barberDao.getAllAppointments()

    suspend fun insertAppointment(appointment: Appointment) {
        barberDao.insertAppointment(appointment)
    }

    suspend fun cancelAppointment(id: Int) {
        barberDao.cancelAppointment(id)
    }

    suspend fun rateAppointment(id: Int, rating: Int, feedback: String) {
        barberDao.rateAppointment(id, rating, feedback)
    }

    suspend fun addBarber(barber: Barber) {
        barberDao.insertBarber(barber)
    }

    suspend fun addService(service: BarberService) {
        barberDao.insertService(service)
    }
}
