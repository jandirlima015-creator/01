package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Appointment
import com.example.data.Barber
import com.example.data.BarberService
import com.example.ui.BarberViewModel
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

enum class BarberTab(val title: String, val activeIcon: ImageVector, val inactiveIcon: ImageVector) {
    HOME("Agendar", Icons.Default.DateRange, Icons.Default.DateRange),
    BARBERS("Barbeiros", Icons.Default.Person, Icons.Default.Person),
    HISTORY("Minha Agenda", Icons.Default.List, Icons.Default.List)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarberUiScreen(viewModel: BarberViewModel) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(BarberTab.HOME) }

    // Listen to UI events (success / error messages)
    LaunchedEffect(key1 = true) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is BarberViewModel.UiEvent.Success -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
                is BarberViewModel.UiEvent.Error -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = GoldPrimary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "✂",
                                    fontSize = 18.sp,
                                    color = CharcoalBackground,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "BARBEARIA ELITE",
                                fontSize = 16.sp,
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                            Text(
                                text = "Atendimento Masculino Premium",
                                fontSize = 11.sp,
                                color = SlateSubText,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                },
                actions = {
                    UserProfileBadge()
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CharcoalBackground,
                    titleContentColor = GoldPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CharcoalSurface,
                tonalElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                BarberTab.values().forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.title,
                                tint = if (selected) GoldPrimary else SlateSubText
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) GoldPrimary else SlateSubText
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MutedSlate
                        ),
                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                    )
                }
            }
        },
        containerColor = CharcoalBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(200))
                },
                label = "TabTransition"
            ) { targetTab ->
                when (targetTab) {
                    BarberTab.HOME -> BookingTabScreen(viewModel, onNavigateToBarbers = { currentTab = BarberTab.BARBERS })
                    BarberTab.BARBERS -> BarbersTabScreen(viewModel, onSelectBarberAndBook = { barber ->
                        viewModel.selectBarber(barber)
                        currentTab = BarberTab.HOME
                    })
                    BarberTab.HISTORY -> HistoryTabScreen(viewModel)
                }
            }
        }
    }
}

@Composable
fun UserProfileBadge() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(end = 16.dp)
            .background(MutedSlate, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(GoldPrimary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "J",
                color = CharcoalBackground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Olá, Jandir",
            fontSize = 12.sp,
            color = PlatinumText,
            fontWeight = FontWeight.Medium
        )
    }
}

// ==========================================
// 1. HOME / BOOKING TAB SCREEN
// ==========================================
@Composable
fun BookingTabScreen(viewModel: BarberViewModel, onNavigateToBarbers: () -> Unit) {
    val barbers by viewModel.barbers.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val selectedBarber by viewModel.selectedBarber.collectAsStateWithLifecycle()
    val selectedService by viewModel.selectedService.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val selectedTime by viewModel.selectedTime.collectAsStateWithLifecycle()
    val bookedSlots by viewModel.bookedSlots.collectAsStateWithLifecycle()
    val note by viewModel.appointmentNote.collectAsStateWithLifecycle()

    var activeCategory by remember { mutableStateOf("Todos") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Welcoming Card with Gold Touch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(CharcoalSurface, MutedSlate)
                    )
                )
                .drawBehind {
                    // Accent Line in Gold on left
                    drawLine(
                        color = GoldPrimary,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 10f
                    )
                }
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "Agende seu Momento",
                    fontSize = 20.sp,
                    color = PlatinumText,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Selecione o serviço ideal, o barbeiro de sua preferência e marque seu horário com segurança e agilidade.",
                    fontSize = 13.sp,
                    color = SlateSubText,
                    lineHeight = 18.sp
                )
            }
        }

        // SECTION 1: SERVICES SELECTION
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "1. Escolha o Serviço",
                fontSize = 15.sp,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            // Category Filter Scroll
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Todos", "Cabelo", "Barba", "Combos", "Outros").forEach { cat ->
                    val isActive = activeCategory == cat
                    Surface(
                        onClick = { activeCategory = cat },
                        modifier = Modifier.height(34.dp),
                        shape = RoundedCornerShape(17.dp),
                        color = if (isActive) GoldPrimary else CharcoalSurface,
                        border = BorderStroke(1.dp, if (isActive) GoldPrimary else MutedSlate)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = cat,
                                color = if (isActive) CharcoalBackground else SlateSubText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Services Grid (Filter by category)
            val filteredServices = if (activeCategory == "Todos") services else services.filter { it.category == activeCategory }
            
            if (filteredServices.isEmpty()) {
                Text(
                    text = "Nenhum serviço disponível nesta categoria.",
                    color = SlateSubText,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                filteredServices.forEach { service ->
                    val isSelected = selectedService?.id == service.id
                    ServiceItemCard(
                        service = service,
                        isSelected = isSelected,
                        onClick = { viewModel.selectService(service) }
                    )
                }
            }
        }

        // SECTION 2: BARBER SELECTION
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "2. Escolha o Profissional",
                    fontSize = 15.sp,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onNavigateToBarbers) {
                    Text("Ver Perfis", color = GoldTertiary, fontSize = 12.sp)
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(barbers) { barber ->
                    val isSelected = selectedBarber?.id == barber.id
                    BarberCompactCard(
                        barber = barber,
                        isSelected = isSelected,
                        onClick = { viewModel.selectBarber(barber) }
                    )
                }
            }
        }

        // SECTION 3: DATE SELECTION
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "3. Selecione o Dia",
                fontSize = 15.sp,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )

            HorizontalCalendarStrip(
                selectedDate = selectedDate,
                onDateSelected = { viewModel.selectDate(it) }
            )
        }

        // SECTION 4: TIME SLOTS SELECTION
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "4. Escolha o Horário",
                fontSize = 15.sp,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )

            if (selectedBarber == null) {
                Text(
                    text = "⚠️ Por favor, selecione um profissional acima para checar os horários.",
                    color = GoldSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(vertical = 5.dp)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(StarInactive, CircleShape)
                    )
                    Text("Indisponível", color = SlateSubText, fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(MutedSlate, CircleShape)
                    )
                    Text("Livre", color = SlateSubText, fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(GoldPrimary, CircleShape)
                    )
                    Text("Selecionado", color = SlateSubText, fontSize = 11.sp)
                }

                // Grid of 3 columns for Timeslots
                val chunks = viewModel.defaultSlots.chunked(3)
                chunks.forEach { rowSlots ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSlots.forEach { slot ->
                            val isBooked = bookedSlots.contains(slot)
                            val isSelectedSlot = selectedTime == slot
                            
                            Box(modifier = Modifier.weight(1f)) {
                                TimeSlotChip(
                                    time = slot,
                                    isBooked = isBooked,
                                    isSelected = isSelectedSlot,
                                    onClick = { if (!isBooked) viewModel.selectTime(slot) }
                                )
                            }
                        }
                        // Fill extra blank spots if chunk is not full
                        if (rowSlots.size < 3) {
                            repeat(3 - rowSlots.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // SECTION 5: NOTES (OPTIONAL)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Observações Adicionais (Opcional)",
                fontSize = 14.sp,
                color = PlatinumText,
                fontWeight = FontWeight.Medium
            )
            OutlinedTextField(
                value = note,
                onValueChange = { viewModel.updateNote(it) },
                placeholder = { Text("Preferencia de corte, corte diferenciado, bebida ou café...", color = SlateSubText, fontSize = 13.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appointment_notes_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = MutedSlate,
                    focusedTextColor = PlatinumText,
                    unfocusedTextColor = PlatinumText,
                    focusedContainerColor = CharcoalSurface,
                    unfocusedContainerColor = CharcoalSurface
                ),
                maxLines = 3
            )
        }

        // SUBMIT ACTION BUTTON
        val isFormValid = selectedBarber != null && selectedService != null && selectedTime != null
        Button(
            onClick = { viewModel.makeAppointment() },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_booking_button"),
            enabled = isFormValid,
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldPrimary,
                contentColor = CharcoalBackground,
                disabledContainerColor = MutedSlate,
                disabledContentColor = SlateSubText
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Confirm",
                    tint = if (isFormValid) CharcoalBackground else SlateSubText
                )
                Text(
                    text = "CONFIRMAR MEU HORÁRIO",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun ServiceItemCard(service: BarberService, isSelected: Boolean, onClick: () -> Unit) {
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_card_${service.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, if (isSelected) GoldPrimary else MutedSlate),
        tonalElevation = if (isSelected) 8.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.name,
                    fontSize = 15.sp,
                    color = if (isSelected) GoldPrimary else PlatinumText,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = service.description,
                    fontSize = 12.sp,
                    color = SlateSubText,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Duração",
                            tint = GoldSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${service.durationMinutes} min",
                            color = SlateSubText,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = currencyFormat.format(service.price),
                        color = GoldPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(
                        if (isSelected) GoldPrimary else Color.Transparent,
                        CircleShape
                    )
                    .border(
                        1.dp,
                        if (isSelected) GoldPrimary else SlateSubText,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = CharcoalBackground,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BarberCompactCard(barber: Barber, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(130.dp)
            .testTag("barber_compact_card_${barber.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, if (isSelected) GoldPrimary else MutedSlate)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Barber Avatar Placeholder
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(MutedSlate, CharcoalBackground)
                        ),
                        shape = CircleShape
                    )
                    .border(1.5.dp, if (isSelected) GoldPrimary else GoldSecondary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = barber.name.split(" ").mapNotNull { it.firstOrNull() }.joinToString("").take(2).uppercase(),
                    color = GoldPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = barber.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PlatinumText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Rating",
                    tint = StarActive,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = String.format("%.1f", barber.rating),
                    color = PlatinumText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "(${barber.ratingCount})",
                    color = SlateSubText,
                    fontSize = 11.sp
                )
            }

            Text(
                text = barber.role.split("&").first().trim(),
                fontSize = 10.sp,
                color = SlateSubText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HorizontalCalendarStrip(selectedDate: Calendar, onDateSelected: (Calendar) -> Unit) {
    val formatterDayNum = SimpleDateFormat("dd", Locale("pt", "BR"))
    val formatterDayWeek = SimpleDateFormat("EEE", Locale("pt", "BR"))
    val formatterMonth = SimpleDateFormat("MMMM", Locale("pt", "BR"))

    val calendarList = remember {
        val list = mutableListOf<Calendar>()
        val startCal = Calendar.getInstance()
        // If late in evening (past 19:00), push start day to tomorrow
        if (startCal.get(Calendar.HOUR_OF_DAY) >= 19) {
            startCal.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        for (i in 0 until 10) {
            val c = Calendar.getInstance().apply {
                timeInMillis = startCal.timeInMillis
                add(Calendar.DAY_OF_YEAR, i)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            list.add(c)
        }
        list
    }

    val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val selectedStr = format.format(selectedDate.time)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Displays selected Month Name in capitalized Portuguese
        Text(
            text = formatterMonth.format(selectedDate.time).replaceFirstChar { it.uppercase() },
            fontSize = 13.sp,
            color = SlateSubText,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            calendarList.forEach { cal ->
                val dayStr = format.format(cal.time)
                val isSelected = dayStr == selectedStr

                Surface(
                    onClick = { onDateSelected(cal) },
                    modifier = Modifier
                        .width(62.dp)
                        .height(72.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) GoldPrimary else CharcoalSurface,
                    border = BorderStroke(1.dp, if (isSelected) GoldPrimary else MutedSlate)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = formatterDayWeek.format(cal.time).replace(".", "").uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) CharcoalBackground else SlateSubText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatterDayNum.format(cal.time),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) CharcoalBackground else PlatinumText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimeSlotChip(time: String, isBooked: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        shape = RoundedCornerShape(10.dp),
        color = when {
            isBooked -> StarInactive
            isSelected -> GoldPrimary
            else -> CharcoalSurface
        },
        border = BorderStroke(
            1.dp,
            when {
                isBooked -> Color.Transparent
                isSelected -> GoldPrimary
                else -> MutedSlate
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isBooked) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Ocupado",
                        tint = SlateSubText,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = time,
                    color = when {
                        isBooked -> SlateSubText
                        isSelected -> CharcoalBackground
                        else -> PlatinumText
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (isBooked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
            }
        }
    }
}

// ==========================================
// 2. BARBERS PROFILE TAB SCREEN
// ==========================================
@Composable
fun BarbersTabScreen(viewModel: BarberViewModel, onSelectBarberAndBook: (Barber) -> Unit) {
    val barbers by viewModel.barbers.collectAsStateWithLifecycle()
    var selectedBarberDetail by remember { mutableStateOf<Barber?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Nossos Barbeiros",
                fontSize = 20.sp,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Profissionais certificados com atendimento vip e focado na estética masculina ideal.",
                fontSize = 13.sp,
                color = SlateSubText
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(barbers) { barber ->
                BarberDetailedCard(
                    barber = barber,
                    onViewProfile = { selectedBarberDetail = barber },
                    onBookImmediately = { onSelectBarberAndBook(barber) }
                )
            }
        }
    }

    // Detail Dialog (Sub Bottom Sheet replica)
    selectedBarberDetail?.let { barber ->
        BarberDetailDialog(
            barber = barber,
            onDismiss = { selectedBarberDetail = null },
            onBook = {
                onSelectBarberAndBook(barber)
                selectedBarberDetail = null
            }
        )
    }
}

@Composable
fun BarberDetailedCard(barber: Barber, onViewProfile: () -> Unit, onBookImmediately: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("barber_detailed_card_${barber.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, MutedSlate)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile image spacer
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MutedSlate, CircleShape)
                    .border(2.dp, GoldPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = barber.name.split(" ").mapNotNull { it.firstOrNull() }.joinToString("").take(2).uppercase(),
                    color = GoldPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = barber.name,
                    fontSize = 16.sp,
                    color = PlatinumText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = barber.role,
                    fontSize = 12.sp,
                    color = GoldSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Avaliação",
                        tint = StarActive,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = String.format("%.1f", barber.rating),
                        color = PlatinumText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "(${barber.ratingCount} avaliações)",
                        color = SlateSubText,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                // Specialties Flow row
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    barber.specialties.split(",").take(2).forEach { spec ->
                        Box(
                            modifier = Modifier
                                .background(MutedSlate, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(spec.trim(), fontSize = 9.sp, color = SlateSubText, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action section icon button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onViewProfile,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MutedSlate, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Detalhes",
                        tint = GoldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                IconButton(
                    onClick = onBookImmediately,
                    modifier = Modifier
                        .size(36.dp)
                        .background(GoldPrimary, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Agendar",
                        tint = CharcoalBackground,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BarberDetailDialog(barber: Barber, onDismiss: () -> Unit, onBook: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("barber_detail_dialog_${barber.id}"),
            shape = RoundedCornerShape(20.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GoldPrimary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Diagonal header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(MutedSlate, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = barber.name.substring(0, 1),
                                color = GoldPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                barber.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlatinumText
                            )
                            Text(
                                barber.role,
                                fontSize = 12.sp,
                                color = GoldPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(30.dp)
                            .background(MutedSlate, CircleShape)
                    ) {
                        Icon(Icons.Default.Clear, "Close", tint = PlatinumText, modifier = Modifier.size(16.dp))
                    }
                }

                Divider(color = MutedSlate)

                // Bio Description
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SOBRE O PROFISSIONAL", fontSize = 11.sp, color = GoldSecondary, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                    Text(
                        barber.about,
                        fontSize = 13.sp,
                        color = SlateSubText,
                        lineHeight = 18.sp
                    )
                }

                // Specialties full list
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ESPECIALIDADES", fontSize = 11.sp, color = GoldSecondary, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        barber.specialties.split(",").forEach { spec ->
                            Box(
                                modifier = Modifier
                                    .background(MutedSlate, RoundedCornerShape(12.dp))
                                    .border(0.5.dp, GoldSecondary, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(spec.trim(), fontSize = 11.sp, color = PlatinumText, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }

                // Action booking list
                Button(
                    onClick = onBook,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CharcoalBackground),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = "Schedule", tint = CharcoalBackground)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AGENDAR COM ELE", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }
    }
}

// FlowRow layout simulator to represent multiple items wrapping easily
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    // Basic single row with scroll is simple, but we can wrap cards using standard Box or row. 
    // For simplicity, a wrapping flow simulator or Row with horizontal scroll works elegantly
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

// ==========================================
// 3. HISTORY & SCHEDULES TAB SCREEN
// ==========================================
@Composable
fun HistoryTabScreen(viewModel: BarberViewModel) {
    val appointments by viewModel.appointments.collectAsStateWithLifecycle()
    
    // Filter into Upcoming and Past/Historical
    val upcomingAppointments = appointments.filter { it.status == "CONFIRMADO" && it.dateTimeMillis >= System.currentTimeMillis() }
    val historicAppointments = appointments.filter { it.status == "CONCLUÍDO" || it.status == "CANCELADO" || (it.status == "CONFIRMADO" && it.dateTimeMillis < System.currentTimeMillis()) }

    var historySection by remember { mutableStateOf("agenda") } // "agenda" or "historico"
    var showReviewDialogForApptId by remember { mutableStateOf<Int?>(null) }
    var showManualCutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming header and action FAB row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Minha Agenda & Cortes",
                    fontSize = 20.sp,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Acompanhe seus horários e avalie seu histórico.",
                    fontSize = 12.sp,
                    color = SlateSubText
                )
            }
            
            // Add manual Log button
            Button(
                onClick = { showManualCutDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MutedSlate, contentColor = GoldPrimary),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, "add", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Logar Corte", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Horizontal toggle header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface, RoundedCornerShape(10.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (historySection == "agenda") GoldPrimary else Color.Transparent)
                    .clickable { historySection = "agenda" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Próximos (${upcomingAppointments.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (historySection == "agenda") CharcoalBackground else SlateSubText
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (historySection == "historico") GoldPrimary else Color.Transparent)
                    .clickable { historySection = "historico" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Histórico (${historicAppointments.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (historySection == "historico") CharcoalBackground else SlateSubText
                )
            }
        }

        // Screen sections
        if (historySection == "agenda") {
            if (upcomingAppointments.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.DateRange,
                    title = "Nenhum agendamento futuro",
                    desc = "Você não possui reservas em aberto. Que tal marcar um horário na aba 'Agendar' agora?"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(upcomingAppointments) { appointment ->
                        UpcomingAppointmentCard(
                            appt = appointment,
                            onCancel = { viewModel.cancelAppointment(appointment.id) }
                        )
                    }
                }
            }
        } else {
            if (historicAppointments.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.List,
                    title = "Histórico vazio",
                    desc = "Você não possui cortes anteriores registrados ou finalizados."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Show newest first
                    items(historicAppointments.sortedByDescending { it.dateTimeMillis }) { appointment ->
                        HistoricAppointmentCard(
                            appt = appointment,
                            onRateClick = { showReviewDialogForApptId = appointment.id }
                        )
                    }
                }
            }
        }
    }

    // Single Review Modal/Dialog
    showReviewDialogForApptId?.let { apptId ->
        RatingReviewDialog(
            appointmentId = apptId,
            onDismiss = { showReviewDialogForApptId = null },
            onSubmitRating = { rating, feedback ->
                viewModel.rateAndFeedbackAppointment(apptId, rating, feedback)
                showReviewDialogForApptId = null
            }
        )
    }

    // Manual Cut Dialog
    if (showManualCutDialog) {
        ManualCutLogDialog(
            onDismiss = { showManualCutDialog = false },
            onSubmitManualLog = { barberName, serviceName, price, notes, daysAgo ->
                viewModel.logManualHaircut(barberName, serviceName, price, notes, daysAgo)
                showManualCutDialog = false
            }
        )
    }
}

@Composable
fun UpcomingAppointmentCard(appt: Appointment, onCancel: () -> Unit) {
    val formatterDate = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR"))
    val formatterTime = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upcoming_appt_card_${appt.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, MutedSlate)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Date & Time in gold banner style
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Star, "Selo", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "AGENDADO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = formatterTime.format(Date(appt.dateTimeMillis)) + " hs",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlatinumText
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body
            Text(
                text = formatterDate.format(Date(appt.dateTimeMillis)).replaceFirstChar { it.uppercase() },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = PlatinumText
            )
            Text(
                text = "${appt.serviceName} com ${appt.barberName}",
                fontSize = 13.sp,
                color = SlateSubText,
                modifier = Modifier.padding(top = 2.dp)
            )

            if (appt.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MutedSlate, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Obs: \"${appt.note}\"",
                        fontSize = 11.sp,
                        color = SlateSubText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Divider(color = MutedSlate)
            Spacer(modifier = Modifier.height(10.dp))

            // Footer and Cancel Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currencyFormat.format(appt.servicePrice),
                    color = GoldPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = onCancel,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.testTag("cancel_button_${appt.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Clear, "cancel", tint = RedCancel, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "DESISTIR / CANCELAR",
                            color = RedCancel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoricAppointmentCard(appt: Appointment, onRateClick: () -> Unit) {
    val formatterDate = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    val formatterTime = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    val isCancelled = appt.status == "CANCELADO"
    val isRated = appt.ratingGiven > 0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("historic_appt_card_${appt.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CharcoalSurface,
        border = if (isCancelled) BorderStroke(1.dp, MutedSlate) else BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Status marker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatterDate.format(Date(appt.dateTimeMillis)) + " às " + formatterTime.format(Date(appt.dateTimeMillis)),
                    color = SlateSubText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Box(
                    modifier = Modifier
                        .background(
                            if (isCancelled) RedCancel.copy(alpha = 0.15f) else GreenSuccess.copy(alpha = 0.15f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isCancelled) "CANCELADO" else "CONCLUÍDO",
                        color = if (isCancelled) RedCancel else GreenSuccess,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body
            Text(
                text = appt.serviceName,
                fontSize = 15.sp,
                color = if (isCancelled) SlateSubText else PlatinumText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Barbeiro: ${appt.barberName}",
                fontSize = 13.sp,
                color = SlateSubText,
                modifier = Modifier.padding(top = 2.dp)
            )

            if (appt.note.isNotBlank()) {
                Text(
                    text = "Nota: \"${appt.note}\"",
                    fontSize = 11.sp,
                    color = SlateSubText,
                    modifier = Modifier.padding(top = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MutedSlate)
            Spacer(modifier = Modifier.height(10.dp))

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currencyFormat.format(appt.servicePrice),
                    color = if (isCancelled) SlateSubText else GoldPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                if (!isCancelled) {
                    if (isRated) {
                        // Display rating given
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row {
                                repeat(5) { starIndex ->
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "*",
                                        tint = if (starIndex < appt.ratingGiven) StarActive else StarInactive,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            if (appt.feedback.isNotBlank()) {
                                Text(
                                    text = "Avaliado",
                                    color = GoldPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        // Booking exists but not yet rated
                        Button(
                            onClick = onRateClick,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CharcoalBackground),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "Rate", tint = CharcoalBackground, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AVALIAR CORTE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RatingReviewDialog(appointmentId: Int, onDismiss: () -> Unit, onSubmitRating: (Int, String) -> Unit) {
    var rating by remember { mutableStateOf(5) }
    var feedback by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Como ficou seu corte?",
                    fontSize = 16.sp,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sua avaliação ajuda a manter a Barbearia Elite no mais alto padrão de qualidade capilar.",
                    fontSize = 12.sp,
                    color = SlateSubText,
                    textAlign = TextAlign.Center
                )

                // Five stars layout selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { index ->
                        val starRating = index + 1
                        val isActive = starRating <= rating
                        IconButton(
                            onClick = { rating = starRating },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "$starRating",
                                tint = if (isActive) StarActive else SlateSubText,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                // Comment section
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    placeholder = { Text("O que achou do atendimento, café, corte...", color = SlateSubText, fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = MutedSlate,
                        focusedTextColor = PlatinumText,
                        unfocusedTextColor = PlatinumText,
                        focusedContainerColor = CharcoalBackground,
                        unfocusedContainerColor = CharcoalBackground
                    ),
                    maxLines = 2
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PlatinumText),
                        border = BorderStroke(1.dp, MutedSlate)
                    ) {
                        Text("CANCELAR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onSubmitRating(rating, feedback) },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CharcoalBackground)
                    ) {
                        Text("ENVIAR NOTA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualCutLogDialog(onDismiss: () -> Unit, onSubmitManualLog: (String, String, Double, String, Int) -> Unit) {
    var barberName by remember { mutableStateOf("") }
    var serviceName by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var daysAgoStr by remember { mutableStateOf("0") } // default today (0 days ago)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Registrar Corte Manual",
                        fontSize = 16.sp,
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(24.dp)
                            .background(MutedSlate, CircleShape)
                    ) {
                        Icon(Icons.Default.Clear, "close", tint = PlatinumText, modifier = Modifier.size(12.dp))
                    }
                }

                Text(
                    text = "Registrou corte em uma de nossas filiais fisicas ou parceiras? Logue-o em sua agenda de estilos.",
                    fontSize = 11.sp,
                    color = SlateSubText
                )

                Divider(color = MutedSlate)

                // Barber Name Form
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Nome do Barbeiro", fontSize = 11.sp, color = PlatinumText, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = barberName,
                        onValueChange = { barberName = it },
                        placeholder = { Text("Ex: Carlos, Jean...", color = SlateSubText, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = MutedSlate,
                            focusedTextColor = PlatinumText,
                            unfocusedTextColor = PlatinumText
                        )
                    )
                }

                // Service Name Form
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Corte ou Serviço realizado", fontSize = 11.sp, color = PlatinumText, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = serviceName,
                        onValueChange = { serviceName = it },
                        placeholder = { Text("Ex: Degradê americano, barba, pigmentação", color = SlateSubText, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = MutedSlate,
                            focusedTextColor = PlatinumText,
                            unfocusedTextColor = PlatinumText
                        )
                    )
                }

                // Price and Date row Form
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Valor pago (R$)", fontSize = 11.sp, color = PlatinumText, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = priceStr,
                            onValueChange = { priceStr = it },
                            placeholder = { Text("Ex: 45.00", color = SlateSubText, fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = MutedSlate,
                                focusedTextColor = PlatinumText,
                                unfocusedTextColor = PlatinumText
                            )
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dias atrás", fontSize = 11.sp, color = PlatinumText, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = daysAgoStr,
                            onValueChange = { daysAgoStr = it },
                            placeholder = { Text("0 = hoje, 1 = ontem...", color = SlateSubText, fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = MutedSlate,
                                focusedTextColor = PlatinumText,
                                unfocusedTextColor = PlatinumText
                            )
                        )
                    }
                }

                // Notes Form
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Notas de Estilo", fontSize = 11.sp, color = PlatinumText, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Ex: Degradê navalhado ficou top, usar menos cera...", color = SlateSubText, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = MutedSlate,
                            focusedTextColor = PlatinumText,
                            unfocusedTextColor = PlatinumText
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Action form buttons
                val isFormFilled = barberName.isNotBlank() && serviceName.isNotBlank()
                Button(
                    onClick = {
                        val parsedPrice = priceStr.toDoubleOrNull() ?: 0.0
                        val parsedDays = daysAgoStr.toIntOrNull() ?: 0
                        onSubmitManualLog(barberName, serviceName, parsedPrice, note, parsedDays)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    enabled = isFormFilled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = CharcoalBackground,
                        disabledContainerColor = MutedSlate,
                        disabledContentColor = SlateSubText
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("SALVAR CORTES", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// CENTRAL EMPTY STATE COMPONENT
// ==========================================
@Composable
fun EmptyStateView(icon: ImageVector, title: String, desc: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(MutedSlate, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldPrimary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            color = PlatinumText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = desc,
            color = SlateSubText,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}
