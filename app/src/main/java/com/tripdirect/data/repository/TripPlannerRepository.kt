package com.tripdirect.data.repository

import com.tripdirect.data.model.*
import kotlinx.coroutines.delay
import java.util.UUID

interface TripPlannerRepository {
    suspend fun generateTripPlan(request: TripPlanRequest): TripPlan
    suspend fun optimizeTrip(tripPlan: TripPlan): TripPlan
    suspend fun modifyTrip(tripPlan: TripPlan, instruction: String): TripPlan
}

class MockTripPlannerRepository(
    private val destinationRepository: DestinationRepository = DestinationRepository()
) : TripPlannerRepository {

    override suspend fun generateTripPlan(request: TripPlanRequest): TripPlan {
        delay(600)

        val numDays = try {
            val s = java.time.LocalDate.parse(request.startDate)
            val e = java.time.LocalDate.parse(request.endDate)
            val diff = java.time.temporal.ChronoUnit.DAYS.between(s, e).toInt() + 1
            diff.coerceIn(1, 14)
        } catch (_: Exception) {
            3
        }

        val totalBudget = request.budget
        val transportCost = (totalBudget * 0.25).toInt()
        val accommodationCost = (totalBudget * 0.35).toInt()
        val foodCost = (totalBudget * 0.20).toInt()
        val activitiesCost = (totalBudget * 0.10).toInt()
        val localTransportCost = (totalBudget * 0.05).toInt()
        val miscellaneousCost = (totalBudget - (transportCost + accommodationCost + foodCost + activitiesCost + localTransportCost)).coerceAtLeast(0)

        val budgetSummary = TripBudget(
            transport = transportCost,
            accommodation = accommodationCost,
            food = foodCost,
            activities = activitiesCost,
            localTransport = localTransportCost,
            miscellaneous = miscellaneousCost,
            total = totalBudget,
            userBudget = request.budget
        )

        val destObj = destinationRepository.getDestinationById(request.destination)
        val destName = destObj?.name ?: request.destination.replaceFirstChar { it.uppercase() }
        val attractions = destObj?.popularAttractions ?: emptyList()

        var attractionIndex = 0
        fun nextAttraction(defaultTitle: String, defaultDesc: String): Pair<String, String> {
            return if (attractions.isNotEmpty()) {
                val att = attractions[attractionIndex % attractions.size]
                attractionIndex++
                Pair(att.name, att.description.ifBlank { defaultDesc })
            } else {
                Pair(defaultTitle, defaultDesc)
            }
        }

        val days = (1..numDays).map { dayNum ->
            val items = mutableListOf<ItineraryItem>()
            val dateStr = try {
                val s = java.time.LocalDate.parse(request.startDate)
                s.plusDays((dayNum - 1).toLong()).toString()
            } catch (_: Exception) {
                "Day $dayNum"
            }

            if (dayNum == 1) {
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Travel to $destName",
                        type = ItineraryItemType.TRANSPORT,
                        startTime = "07:30 AM",
                        endTime = "12:30 PM",
                        location = request.from.ifBlank { "Origin" },
                        description = "Scenic journey from ${request.from.ifBlank { "home" }} to $destName (${request.transportPreference.ifBlank { "road" }} transit)",
                        estimatedCost = transportCost / 2,
                        travelTimeMinutes = 300,
                        durationMinutes = 300
                    )
                )
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Hotel Check-in & Refresh",
                        type = ItineraryItemType.HOTEL,
                        startTime = "01:00 PM",
                        endTime = "02:30 PM",
                        location = destName,
                        description = "Check-in at ${request.hotelPreference.ifBlank { "Boutique Resort" }} in $destName",
                        estimatedCost = accommodationCost / numDays,
                        travelTimeMinutes = 15,
                        durationMinutes = 90
                    )
                )
                val (attTitle1, attDesc1) = nextAttraction("$destName Sightseeing", "Explore iconic viewpoints and local natural beauty")
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = attTitle1,
                        type = ItineraryItemType.ATTRACTION,
                        startTime = "03:00 PM",
                        endTime = "05:30 PM",
                        location = destName,
                        description = attDesc1,
                        estimatedCost = 150 * request.travelers,
                        travelTimeMinutes = 20,
                        durationMinutes = 150
                    )
                )
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Dinner & Evening Leisure",
                        type = ItineraryItemType.RESTAURANT,
                        startTime = "07:30 PM",
                        endTime = "09:00 PM",
                        location = destName,
                        description = "Traditional regional specialties and dining in $destName",
                        estimatedCost = (foodCost / numDays) / 2,
                        travelTimeMinutes = 15,
                        durationMinutes = 90
                    )
                )
            } else if (dayNum == numDays) {
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Breakfast & Hotel Check-out",
                        type = ItineraryItemType.HOTEL,
                        startTime = "08:00 AM",
                        endTime = "09:30 AM",
                        location = destName,
                        description = "Morning breakfast and baggage clearance",
                        estimatedCost = 0,
                        travelTimeMinutes = 0,
                        durationMinutes = 90
                    )
                )
                val (attTitleFinal, attDescFinal) = nextAttraction("$destName Souvenirs & Stroll", "Final souvenir shopping and scenic viewpoints")
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = attTitleFinal,
                        type = ItineraryItemType.ATTRACTION,
                        startTime = "10:00 AM",
                        endTime = "12:30 PM",
                        location = destName,
                        description = attDescFinal,
                        estimatedCost = 100 * request.travelers,
                        travelTimeMinutes = 15,
                        durationMinutes = 150
                    )
                )
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Lunch at Town Center",
                        type = ItineraryItemType.RESTAURANT,
                        startTime = "01:00 PM",
                        endTime = "02:00 PM",
                        location = destName,
                        description = "Lunch before journey home",
                        estimatedCost = 250 * request.travelers,
                        travelTimeMinutes = 10,
                        durationMinutes = 60
                    )
                )
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Return Journey to ${request.from.ifBlank { "Home" }}",
                        type = ItineraryItemType.TRANSPORT,
                        startTime = "02:30 PM",
                        endTime = "08:00 PM",
                        location = destName,
                        description = "Return transit to ${request.from.ifBlank { "origin" }}",
                        estimatedCost = transportCost / 2,
                        travelTimeMinutes = 330,
                        durationMinutes = 330
                    )
                )
            } else {
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Morning Breakfast",
                        type = ItineraryItemType.RESTAURANT,
                        startTime = "08:00 AM",
                        endTime = "09:00 AM",
                        location = destName,
                        description = "Fresh morning breakfast",
                        estimatedCost = 0,
                        travelTimeMinutes = 0,
                        durationMinutes = 60
                    )
                )
                val (attTitle1, attDesc1) = nextAttraction("$destName Nature Exploration", "Explore picturesque highlights")
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = attTitle1,
                        type = ItineraryItemType.ATTRACTION,
                        startTime = "09:30 AM",
                        endTime = "12:30 PM",
                        location = destName,
                        description = attDesc1,
                        estimatedCost = 150 * request.travelers,
                        travelTimeMinutes = 20,
                        durationMinutes = 180
                    )
                )
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Local Cuisine Lunch",
                        type = ItineraryItemType.RESTAURANT,
                        startTime = "01:00 PM",
                        endTime = "02:00 PM",
                        location = destName,
                        description = "Authentic dishes and refreshments",
                        estimatedCost = 300 * request.travelers,
                        travelTimeMinutes = 15,
                        durationMinutes = 60
                    )
                )
                val (attTitle2, attDesc2) = nextAttraction("$destName Cultural Landmark", "Historical and scenic spot visit")
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = attTitle2,
                        type = ItineraryItemType.ATTRACTION,
                        startTime = "02:30 PM",
                        endTime = "05:30 PM",
                        location = destName,
                        description = attDesc2,
                        estimatedCost = 100 * request.travelers,
                        travelTimeMinutes = 20,
                        durationMinutes = 180
                    )
                )
                items.add(
                    ItineraryItem(
                        id = UUID.randomUUID().toString(),
                        title = "Evening Market & Dinner",
                        type = ItineraryItemType.RESTAURANT,
                        startTime = "07:00 PM",
                        endTime = "09:00 PM",
                        location = destName,
                        description = "Stroll in local market followed by dinner",
                        estimatedCost = 400 * request.travelers,
                        travelTimeMinutes = 15,
                        durationMinutes = 120
                    )
                )
            }

            val dayTitle = when (dayNum) {
                1 -> "Arrival & Exploration"
                numDays -> "Departure & Return"
                2 -> "Scenic Highlights & Culture"
                else -> "Day $dayNum Adventures"
            }

            TripDay(
                dayNumber = dayNum,
                title = dayTitle,
                date = dateStr,
                items = items,
                estimatedCost = items.sumOf { it.estimatedCost }
            )
        }

        val interestStr = if (request.interests.isNotEmpty()) request.interests.joinToString(", ") else "Sightseeing & Nature"
        val summary = "Customized ${request.pace.lowercase()} $numDays-day $destName itinerary tailored for ${request.travelers} traveler(s), focusing on $interestStr within your ₹${request.budget} budget."

        return TripPlan(
            id = UUID.randomUUID().toString(),
            from = request.from,
            destination = destName,
            startDate = request.startDate,
            endDate = request.endDate,
            travelers = request.travelers,
            budget = request.budget,
            interests = request.interests,
            travelStyle = request.travelStyle,
            hotelPreference = request.hotelPreference,
            transportPreference = request.transportPreference,
            days = days,
            budgetSummary = budgetSummary,
            summary = summary
        )
    }

    override suspend fun optimizeTrip(tripPlan: TripPlan): TripPlan {
        delay(600)
        val updatedBudget = tripPlan.budgetSummary.copy(total = (tripPlan.budgetSummary.total * 0.95).toInt())
        return tripPlan.copy(budgetSummary = updatedBudget, summary = "Optimized: " + tripPlan.summary)
    }

    override suspend fun modifyTrip(tripPlan: TripPlan, instruction: String): TripPlan {
        delay(600)
        val updatedSummary = "Modified based on: \"$instruction\".\n" + tripPlan.summary
        return tripPlan.copy(summary = updatedSummary)
    }
}
