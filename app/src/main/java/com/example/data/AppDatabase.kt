package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

@Database(entities = [Barber::class, BarberService::class, Appointment::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun barberDao(): BarberDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "barbershop_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.barberDao())
                }
            }
        }

        suspend fun populateDatabase(barberDao: BarberDao) {
            // Insere Barbeiros
            val barbers = listOf(
                Barber(
                    name = "Carlos Rocha",
                    role = "Mestre Barbeiro & Visagista",
                    rating = 4.9,
                    ratingCount = 124,
                    avatar = "carlos",
                    specialties = "Barba Lenhador, Toalha Quente, Degradê Navalhado, Visagismo",
                    about = "Com mais de 15 anos de tesoura, Carlos é especialista em barbas tradicionais e corte de navalha. Um verdadeiro mestre da barbearia de herança que une o clássico e o moderno."
                ),
                Barber(
                    name = "Jean \"Fade\" Santos",
                    role = "Especialista em Degradê & Freestyle",
                    rating = 4.8,
                    ratingCount = 98,
                    avatar = "jean",
                    specialties = "Cortes Modernos, High Fade, Freestyle Risquinho, Descoloração",
                    about = "Sempre antenado com as últimas tendências das ruas de São Paulo e Nova York. Especialista em degradês texturizados, listras artísticas e designs modernos e ousados."
                ),
                Barber(
                    name = "Rodolfo Lima",
                    role = "Especialista em Cortes Clássicos",
                    rating = 4.7,
                    ratingCount = 82,
                    avatar = "rodolfo",
                    specialties = "Cortes Clássicos, Pompadour, Acabamento Premium",
                    about = "Apaixonado pela estética vintage. Domina do Pompadour perfeito ao Slick Back clássico dos anos 50. Corte refinado e finalização premium com as melhores ceras do mercado."
                )
            )
            barberDao.insertBarbers(barbers)

            // Insere Serviços
            val services = listOf(
                BarberService(
                    name = "Corte de Cabelo Premium",
                    price = 45.00,
                    durationMinutes = 30,
                    description = "Corte personalizado de acordo com seu estilo capilar, incluindo lavagem, hidratação rápida e finalização de alto padrão.",
                    category = "Cabelo"
                ),
                BarberService(
                    name = "Barba Clássica & Terapia",
                    price = 35.00,
                    durationMinutes = 30,
                    description = "Barba desenhada com máquina e finalizada na navalha, com uso de toalha quente, óleos essenciais e espuma cremosa.",
                    category = "Barba"
                ),
                BarberService(
                    name = "Combo Imperial (Corte + Barba)",
                    price = 75.00,
                    durationMinutes = 60,
                    description = "Nosso pacote premium completo. Corte de cabelo, design de barba com toalha quente e finalização com massagem facial.",
                    category = "Combos"
                ),
                BarberService(
                    name = "Selagem Térmica Capilar",
                    price = 90.00,
                    durationMinutes = 45,
                    description = "Tratamento reconstrutor que reduz o frizz, alinha os fios rebeldes e dá brilho intenso ao cabelo masculino.",
                    category = "Cabelo"
                ),
                BarberService(
                    name = "Limpeza de Pele & Argiloterapia",
                    price = 25.00,
                    durationMinutes = 20,
                    description = "Remoção de cravos e impurezas com argila negra enriquecida com mentol, reduzindo a oleosidade e revigorando a derme.",
                    category = "Outros"
                )
            )
            barberDao.insertServices(services)

            // Insere alguns históricos de agendamentos no passado
            val cal = Calendar.getInstance()
            
            // 1. Agendamento Concluído há 8 dias atrás
            cal.add(Calendar.DAY_OF_YEAR, -8)
            cal.set(Calendar.HOUR_OF_DAY, 14)
            cal.set(Calendar.MINUTE, 0)
            barberDao.insertAppointment(
                Appointment(
                    barberId = 1,
                    barberName = "Carlos Rocha",
                    serviceId = 3,
                    serviceName = "Combo Imperial (Corte + Barba)",
                    servicePrice = 75.00,
                    dateTimeMillis = cal.timeInMillis,
                    status = "CONCLUÍDO",
                    note = "Deixar degradê na 0.5 e barba bem cheia estilo lenhador.",
                    ratingGiven = 5,
                    feedback = "Atendimento excepcional! A toalha quente mudou meu dia."
                )
            )

            // 2. Agendamento Cancelado há 4 dias atrás
            cal.add(Calendar.DAY_OF_YEAR, 4)
            cal.set(Calendar.HOUR_OF_DAY, 10)
            cal.set(Calendar.MINUTE, 30)
            barberDao.insertAppointment(
                Appointment(
                    barberId = 2,
                    barberName = "Jean \"Fade\" Santos",
                    serviceId = 1,
                    serviceName = "Corte de Cabelo Premium",
                    servicePrice = 45.00,
                    dateTimeMillis = cal.timeInMillis,
                    status = "CANCELADO",
                    note = "Acabou surgindo um imprevisto de trabalho."
                )
            )

            // 3. Agendamento Concluído há 3 dias atrás
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 17)
            cal.set(Calendar.MINUTE, 0)
            barberDao.insertAppointment(
                Appointment(
                    barberId = 2,
                    barberName = "Jean \"Fade\" Santos",
                    serviceId = 1,
                    serviceName = "Corte de Cabelo Premium",
                    servicePrice = 45.00,
                    dateTimeMillis = cal.timeInMillis,
                    status = "CONCLUÍDO",
                    note = "Degradê freestyle com risca lateral caprichada.",
                    ratingGiven = 5,
                    feedback = "Jean é fera demais! O risquinho ficou perfeito."
                )
            )
        }
    }
}
