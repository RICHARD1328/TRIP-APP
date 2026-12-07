package com.tripdirect.ui.screens.trips

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tripdirect.data.model.*
import com.tripdirect.viewmodel.ProfileViewModel

private fun UserTripSummary.toFullTrip(homeLocation: String): FullTrip {
    val origin = homeLocation.substringBefore(",").trim().ifBlank { "Home" }
    val dateParts = dates.split("-").map { it.trim() }
    val startDateText = dateParts.getOrNull(0).orEmpty().ifBlank { dates }
    val endDateText = dateParts.getOrNull(1).orEmpty().ifBlank { "${durationDays}D" }
    val estimated = estimatedBudget.toInt().coerceAtLeast(0)
    val pkgCost = if (estimated > 0) (estimated * 1.25).toInt() else 0
    val dest = title.trim().ifBlank { "Trip" }

    return FullTrip(
        id = id,
        destination = dest,
        startLocation = origin,
        startDate = startDateText,
        endDate = endDateText,
        travelers = travelersCount,
        budget = estimated,
        estimatedCost = estimated,
        status = status.uppercase(),
        imageUrl = DestinationImageProvider.getDestinationImage(dest),
        packageCost = pkgCost,
        planningCompletedPercentage = if (status.equals("COMPLETED", ignoreCase = true)) 100 else 75,
        daysUntilStart = if (status.equals("UPCOMING", ignoreCase = true)) 7 else 0
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(
    profileViewModel: ProfileViewModel = viewModel(),
    onNavigateToHotels: () -> Unit = {},
    onNavigateToTransport: () -> Unit = {},
    onNavigateToPlaces: () -> Unit = {},
    onNavigateToBudget: () -> Unit = {},
    onNavigateToMap: () -> Unit = {},
    onNavigateToItinerary: () -> Unit = {},
    onNavigateToComparison: () -> Unit = {},
    onNavigateToSafety: () -> Unit = {},
    onNavigateToPlanner: () -> Unit = {},
    onNavigateToExplorePlace: (String) -> Unit = {}
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        profileViewModel.loadProfileData()
    }

    val tripSummaries by profileViewModel.trips.collectAsState()
    val userProfile by profileViewModel.profile.collectAsState()
    val savedPlacesList by profileViewModel.savedPlaces.collectAsState()

    val tripsList = remember(tripSummaries, userProfile.homeLocation) {
        tripSummaries.map { it.toFullTrip(userProfile.homeLocation) }
    }

    val samplePacking = remember {
        mutableStateListOf(
            PackingItem("p1", "ID Proof", true),
            PackingItem("p2", "Clothes", true),
            PackingItem("p3", "Medicines", false),
            PackingItem("p4", "Charger", false),
            PackingItem("p5", "Power Bank", true),
            PackingItem("p6", "Camera", true)
        )
    }

    val sampleDocs = remember {
        mutableStateListOf<TravelDocumentItem>()
    }

    var selectedTab by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    // Dialog States
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddDocDialog by remember { mutableStateOf(false) }
    var selectedTripForAction by remember { mutableStateOf<FullTrip?>(null) }

    // Add document text states
    var newDocTitle by remember { mutableStateOf("") }
    var newDocType by remember { mutableStateOf("ID Proof") }

    val filteredTrips = tripsList.filter { trip ->
        val matchesTab = if (selectedTab == "All") true else trip.status.equals(selectedTab, ignoreCase = true)
        val matchesSearch = if (searchQuery.isBlank()) true else {
            trip.destination.contains(searchQuery, ignoreCase = true) ||
            trip.startLocation.contains(searchQuery, ignoreCase = true) ||
            (trip.hotel?.name?.contains(searchQuery, ignoreCase = true) ?: false)
        }
        matchesTab && matchesSearch
    }

    val upcomingNextTrip = tripsList.firstOrNull { it.status == "UPCOMING" }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "MY TRIPS",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Plan, manage and enjoy your journeys",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onNavigateToPlanner,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Trip", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search your trips (Destination, City, Hotel)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Section Filter Chips: All, Upcoming, Ongoing, Completed
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf("All", "Upcoming", "Ongoing", "Completed")) { tab ->
                        val count = if (tab == "All") tripsList.size else tripsList.count { it.status.equals(tab, ignoreCase = true) }
                        FilterChip(
                            selected = selectedTab.equals(tab, ignoreCase = true),
                            onClick = { selectedTab = tab },
                            label = {
                                Text(
                                    text = "$tab ($count)",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (filteredTrips.isEmpty()) {
            Box(modifier = Modifier.padding(paddingValues)) {
                TripsEmptyState(onPlanMyTrip = onNavigateToPlanner)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Featured Next Adventure Card (Top of Trips screen)
                if (upcomingNextTrip != null && searchQuery.isBlank() && selectedTab != "Completed") {
                    item {
                        FeaturedNextAdventureCard(
                            trip = upcomingNextTrip,
                            onViewItinerary = onNavigateToItinerary
                        )
                    }
                }

                // Vertical List of Trip Cards
                item {
                    Text(
                        text = "MY TRIPS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(filteredTrips) { trip ->
                    TripHeroCard(
                        trip = trip,
                        onViewTrip = onNavigateToItinerary,
                        onEditTrip = {
                            selectedTripForAction = trip
                            showEditDialog = true
                        },
                        onDeleteTrip = {
                            selectedTripForAction = trip
                            showDeleteDialog = true
                        }
                    )
                }

                // If upcoming trip exists, show detailed controls for the active trip (first in filtered)
                val activeTrip = filteredTrips.firstOrNull()
                if (activeTrip != null) {
                    // 6. Trip Progress & 7. Countdown
                    item {
                        TripProgressCard(trip = activeTrip)
                    }

                    // 8. Quick Actions
                    item {
                        val quickActions = listOf(
                            QuickActionItem("Hotels", "🏨", onNavigateToHotels),
                            QuickActionItem("Transport", "🚌", onNavigateToTransport),
                            QuickActionItem("Places", "📍", onNavigateToPlaces),
                            QuickActionItem("Budget", "💰", onNavigateToBudget),
                            QuickActionItem("Map", "🗺️", onNavigateToMap),
                            QuickActionItem("Itinerary", "📅", onNavigateToItinerary)
                        )
                        QuickActionsSection(actions = quickActions)
                    }

                    // 9. Budget Summary
                    item {
                        BudgetSummaryCard(
                            totalBudget = activeTrip.budget,
                            estimatedCost = activeTrip.estimatedCost,
                            packageCost = activeTrip.packageCost
                        )
                    }

                    // 10. Expense Breakdown
                    if (activeTrip.expenses.isNotEmpty()) {
                        item {
                            ExpenseBreakdownCard(expenses = activeTrip.expenses)
                        }
                    }

                    // 11. Self-Plan vs Package Comparison Card
                    item {
                        SelfPlanVsPackageCard(
                            packageCost = activeTrip.packageCost,
                            selfPlanCost = activeTrip.estimatedCost,
                            onCompare = onNavigateToComparison
                        )
                    }

                    // 12. Hotel Preview
                    if (activeTrip.hotel != null) {
                        item {
                            HotelPreviewCard(
                                hotel = activeTrip.hotel,
                                onViewHotel = onNavigateToHotels
                            )
                        }
                    }

                    // 13. Places to Visit (Attractions)
                    if (activeTrip.attractions.isNotEmpty()) {
                        item {
                            AttractionsSection(
                                attractions = activeTrip.attractions,
                                onAttractionClick = { onNavigateToExplorePlace(it.name) }
                            )
                        }
                    }

                    // 14. Nearby Food (Restaurants)
                    if (activeTrip.restaurants.isNotEmpty()) {
                        item {
                            RestaurantsSection(
                                restaurants = activeTrip.restaurants,
                                onViewRestaurant = { onNavigateToPlaces() }
                            )
                        }
                    }

                    // 15. Trip Weather
                    item {
                        WeatherCard(trip = activeTrip)
                    }

                    // 16. Day-By-Day Itinerary Preview
                    if (activeTrip.itinerary.isNotEmpty()) {
                        item {
                            ItineraryPreviewCard(
                                itinerary = activeTrip.itinerary,
                                onViewFullItinerary = onNavigateToItinerary
                            )
                        }
                    }

                    // 17. Route Map Preview
                    if (activeTrip.routeSteps.isNotEmpty()) {
                        item {
                            MapPreviewCard(
                                routeSteps = activeTrip.routeSteps,
                                onOpenMap = onNavigateToMap
                            )
                        }
                    }

                    // 18. Saved Places
                    if (savedPlacesList.isNotEmpty()) {
                        item {
                            SavedPlacesSection(
                                savedPlaces = savedPlacesList.map { it.name to true },
                                onToggleSave = { placeName ->
                                    savedPlacesList.firstOrNull { it.name == placeName }?.let {
                                        profileViewModel.removeSavedPlace(it.id)
                                    }
                                }
                            )
                        }
                    }

                    // 19. Recent Searches
                    item {
                        RecentSearchesSection(
                            recentSearches = listOf("Ooty", "Kodaikanal", "Munnar", "Coorg"),
                            onSelectSearch = { search -> onNavigateToExplorePlace(search) }
                        )
                    }

                    // 20. Packing Checklist
                    item {
                        PackingChecklistCard(
                            itemsList = samplePacking,
                            onToggleItem = { id ->
                                val index = samplePacking.indexOfFirst { it.id == id }
                                if (index != -1) {
                                    val item = samplePacking[index]
                                    samplePacking[index] = item.copy(isPacked = !item.isPacked)
                                }
                            }
                        )
                    }

                    // 21. Travel Documents
                    item {
                        TravelDocumentsCard(
                            documents = sampleDocs,
                            onAddDocument = { showAddDocDialog = true }
                        )
                    }

                    // 22. Emergency / Safety
                    item {
                        SafetyCard(onOpenSafetyCenter = onNavigateToSafety)
                    }

                    // 23. Share Trip
                    item {
                        Button(
                            onClick = { shareTripSummary(context, activeTrip) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SHARE TRIP", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // 25. Delete Trip Confirmation Dialog
    if (showDeleteDialog && selectedTripForAction != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Trip?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${selectedTripForAction?.destination}' trip? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedTripForAction?.let { profileViewModel.deleteTrip(it.id) }
                        showDeleteDialog = false
                        Toast.makeText(context, "Trip deleted", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 24. Edit Trip Dialog
    if (showEditDialog && selectedTripForAction != null) {
        val actionTrip = selectedTripForAction!!
        var editDestination by remember(actionTrip) { mutableStateOf(actionTrip.destination) }
        var editDates by remember(actionTrip) { mutableStateOf("${actionTrip.startDate} - ${actionTrip.endDate}") }
        var editTravelers by remember(actionTrip) { mutableStateOf(actionTrip.travelers.toString()) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("EDIT TRIP", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editDestination,
                        onValueChange = { editDestination = it },
                        label = { Text("Destination") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDates,
                        onValueChange = { editDates = it },
                        label = { Text("Dates") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editTravelers,
                        onValueChange = { editTravelers = it },
                        label = { Text("Travelers") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val existingSummary = tripSummaries.firstOrNull { it.id == actionTrip.id }
                        if (existingSummary != null) {
                            profileViewModel.updateTrip(
                                existingSummary.copy(
                                    title = editDestination.trim().ifBlank { existingSummary.title },
                                    dates = editDates.trim().ifBlank { existingSummary.dates },
                                    travelersCount = editTravelers.toIntOrNull() ?: existingSummary.travelersCount
                                )
                            )
                        }
                        showEditDialog = false
                        Toast.makeText(context, "Trip updated", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Document Dialog
    if (showAddDocDialog) {
        AlertDialog(
            onDismissRequest = { showAddDocDialog = false },
            title = { Text("ADD TRAVEL DOCUMENT", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newDocTitle,
                        onValueChange = { newDocTitle = it },
                        label = { Text("Document Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newDocType,
                        onValueChange = { newDocType = it },
                        label = { Text("Document Type") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newDocTitle.isNotBlank()) {
                            sampleDocs.add(
                                TravelDocumentItem(
                                    id = "d${sampleDocs.size + 1}",
                                    title = newDocTitle,
                                    type = newDocType
                                )
                            )
                            newDocTitle = ""
                            showAddDocDialog = false
                            Toast.makeText(context, "Document added locally", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Add Document")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDocDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
