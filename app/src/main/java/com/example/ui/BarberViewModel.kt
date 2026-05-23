package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class BarberViewModel(private val repository: BarberRepository) : ViewModel() {

    // Data from database
    val barbers: StateFlow<List<Barber>> = repository.allBarbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val services: StateFlow<List<BarberService>> = repository.allServices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appointments: StateFlow<List<Appointment>> = repository.allAppointments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Input State
    private val _selectedBarber = MutableStateFlow<Barber?>(null)
    val selectedBarber: StateFlow<Barber?> = _selectedBarber.asStateFlow()

    private val _selectedService = MutableStateFlow<BarberService?>(null)
    val selectedService: StateFlow<BarberService?> = _selectedService.asStateFlow()

    private val _selectedDate = MutableStateFlow<Calendar>(Calendar.getInstance().apply {
        // Set to start of today or tomorrow if late
        val hour = get(Calendar.HOUR_OF_DAY)
        if (hour >= 19) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    })
    val selectedDate: StateFlow<Calendar> = _selectedDate.asStateFlow()

    private val _selectedTime = MutableStateFlow<String?>(null)
    val selectedTime: StateFlow<String?> = _selectedTime.asStateFlow()

    private val _appointmentNote = MutableStateFlow("")
    val appointmentNote: StateFlow<String> = _appointmentNote.asStateFlow()

    // Status feeds
    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    // Generic list of default timeslots
    val defaultSlots = listOf(
        "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
        "13:00", "13:30", "14:00", "14:30", "15:00", "15:30",
        "16:00", "16:30", "17:00", "17:30", "18:00", "18:30"
    )

    // Helper: list of booked timeslots for the selected day and barber
    val bookedSlots: StateFlow<Set<String>> = combine(
        appointments,
        _selectedBarber,
        _selectedDate
    ) { appts, barber, date ->
        if (barber == null) return@combine emptySet<String>()
        val calendarHelper = Calendar.getInstance()
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val selectedDayStr = format.format(date.time)

        appts.filter { 
            it.status == "CONFIRMADO" && it.barberId == barber.id 
        }.mapNotNull { 
            calendarHelper.timeInMillis = it.dateTimeMillis
            val apptDayStr = format.format(calendarHelper.time)
            if (apptDayStr == selectedDayStr) {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                timeFormat.format(calendarHelper.time)
            } else {
                null
            }
        }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun selectBarber(barber: Barber?) {
        _selectedBarber.value = barber
        _selectedTime.value = null // reset time on barber change to avoid conflicts
    }

    fun selectService(service: BarberService?) {
        _selectedService.value = service
    }

    fun selectDate(calendar: Calendar) {
        _selectedDate.value = calendar
        _selectedTime.value = null // reset time on date change
    }

    fun selectTime(time: String?) {
        _selectedTime.value = time
    }

    fun updateNote(note: String) {
        _appointmentNote.value = note
    }

    // Submit a new Appointment
    fun makeAppointment() {
        val barber = _selectedBarber.value
        val service = _selectedService.value
        val time = _selectedTime.value
        val note = _appointmentNote.value

        if (barber == null) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.Error("Por favor, selecione um barbeiro.")) }
            return
        }
        if (service == null) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.Error("Por favor, selecione um serviço.")) }
            return
        }
        if (time == null) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.Error("Por favor, escolha um horário disponível.")) }
            return
        }

        // Parse time and date
        try {
            val date = _selectedDate.value
            val timeParts = time.split(":")
            val hour = timeParts[0].toInt()
            val minute = timeParts[1].toInt()

            val bookingCalendar = Calendar.getInstance().apply {
                timeInMillis = date.timeInMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Check if user is booking in the past
            if (bookingCalendar.timeInMillis < System.currentTimeMillis()) {
                viewModelScope.launch { _uiEvent.emit(UiEvent.Error("Oops! Não é possível agendar em um horário que já passou.")) }
                return
            }

            val appointment = Appointment(
                barberId = barber.id,
                barberName = barber.name,
                serviceId = service.id,
                serviceName = service.name,
                servicePrice = service.price,
                dateTimeMillis = bookingCalendar.timeInMillis,
                status = "CONFIRMADO",
                note = note
            )

            viewModelScope.launch(Dispatchers.IO) {
                repository.insertAppointment(appointment)
                _uiEvent.emit(UiEvent.Success("Agendamento confirmado com sucesso para ${barber.name}!"))
                
                // Reset fields
                _selectedService.value = null
                _selectedTime.value = null
                _appointmentNote.value = ""
            }
        } catch (e: Exception) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.Error("Erro ao processar horário: ${e.localizedMessage}")) }
        }
    }

    fun cancelAppointment(appointmentId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.cancelAppointment(appointmentId)
                _uiEvent.emit(UiEvent.Success("Agendamento cancelado com sucesso."))
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.Error("Erro ao cancelar agendamento: ${e.localizedMessage}"))
            }
        }
    }

    fun rateAndFeedbackAppointment(appointmentId: Int, rating: Int, feedback: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.rateAppointment(appointmentId, rating, feedback)
                _uiEvent.emit(UiEvent.Success("Muito obrigado pelo seu feedback!"))
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.Error("Erro ao enviar avaliação: ${e.localizedMessage}"))
            }
        }
    }

    // Add manual completed cut history log
    fun logManualHaircut(barberName: String, serviceName: String, price: Double, note: String, dateOffsetDays: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -dateOffsetDays)
                }
                val manual = Appointment(
                    barberId = 999, // manual code
                    barberName = barberName,
                    serviceId = 999, // manual code
                    serviceName = serviceName,
                    servicePrice = price,
                    dateTimeMillis = cal.timeInMillis,
                    status = "CONCLUÍDO",
                    note = note
                )
                repository.insertAppointment(manual)
                _uiEvent.emit(UiEvent.Success("Corte de cabelo registrado com sucesso no histórico!"))
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.Error("Erro ao registrar no histórico: ${e.localizedMessage}"))
            }
        }
    }

    sealed interface UiEvent {
        data class Success(val message: String) : UiEvent
        data class Error(val message: String) : UiEvent
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appDatabase = AppDatabase.getDatabase(context, CoroutineScope(Dispatchers.IO))
            val repository = BarberRepository(appDatabase.barberDao())
            return BarberViewModel(repository) as T
        }
    }
}
