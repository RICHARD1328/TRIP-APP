package com.tripdirect.data.repository

import com.tripdirect.data.UserPreferencesManager
import com.tripdirect.data.local.database.TripDirectDatabase
import com.tripdirect.data.local.entity.SavedPlaceEntity
import com.tripdirect.data.local.entity.TripEntity
import com.tripdirect.data.model.BudgetPreference
import com.tripdirect.data.model.NotificationSettings
import com.tripdirect.data.model.SavedPlace
import com.tripdirect.data.model.TravelPreference
import com.tripdirect.data.model.TravelStyle
import com.tripdirect.data.model.UserProfile
import com.tripdirect.data.model.UserStats
import com.tripdirect.data.model.UserTripSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ProfileRepository {
    suspend fun getProfile(): UserProfile
    suspend fun updateProfile(profile: UserProfile): UserProfile
    suspend fun getUserStats(): UserStats
    suspend fun getSavedPlaces(): List<SavedPlace>
    suspend fun addSavedPlace(place: SavedPlace): List<SavedPlace>
    suspend fun removeSavedPlace(placeId: String): List<SavedPlace>
    suspend fun isPlaceSaved(placeId: String): Boolean
    suspend fun getUserTrips(): List<UserTripSummary>
    suspend fun addTrip(trip: UserTripSummary): List<UserTripSummary>
    suspend fun updateTrip(trip: UserTripSummary): List<UserTripSummary>
    suspend fun deleteTrip(tripId: String): List<UserTripSummary>
    suspend fun getTravelPreferences(): TravelPreference
    suspend fun updateTravelPreferences(prefs: TravelPreference): TravelPreference
    suspend fun getBudgetPreferences(): BudgetPreference
    suspend fun updateBudgetPreferences(prefs: BudgetPreference): BudgetPreference
    suspend fun getNotificationSettings(): NotificationSettings
    suspend fun updateNotificationSettings(settings: NotificationSettings): NotificationSettings
}

class MockProfileRepository(
    private val database: TripDirectDatabase? = null,
    private val preferencesManager: UserPreferencesManager? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ProfileRepository {

    private var currentProfile = UserProfile()
    private val inMemorySavedPlaces = mutableListOf<SavedPlace>()
    private val inMemoryTrips = mutableListOf<UserTripSummary>()

    private var travelPrefs = TravelPreference()
    private var budgetPrefs = BudgetPreference()
    private var notificationPrefs = NotificationSettings()

    private fun computeFinancials(trips: List<UserTripSummary>): Triple<Int, Int, Int> {
        val selfPlanned = trips.sumOf { it.estimatedBudget.toInt() }
        val tourPackage = (selfPlanned * 1.25).toInt()
        val savings = (tourPackage - selfPlanned).coerceAtLeast(0)
        return Triple(savings, tourPackage, selfPlanned)
    }

    override suspend fun getProfile(): UserProfile = withContext(ioDispatcher) {
        val prefs = preferencesManager?.getUserProfilePreferences()
        val trips = getUserTrips()
        val places = getSavedPlaces()
        val (savings, tourPkg, selfPlan) = computeFinancials(trips)
        val completedCount = trips.count { it.status.equals("COMPLETED", ignoreCase = true) }

        currentProfile = if (prefs != null) {
            currentProfile.copy(
                id = if (prefs.email.isNotBlank()) "user_${prefs.email.hashCode()}" else "",
                name = prefs.name,
                email = prefs.email,
                phone = prefs.phone,
                homeLocation = prefs.homeLocation,
                defaultTravelers = prefs.defaultTravelers,
                preferredCurrency = prefs.preferredCurrency,
                preferredLanguage = prefs.preferredLanguage,
                totalSavings = savings,
                tourPackageSpent = tourPkg,
                selfPlanSpent = selfPlan,
                placesVisitedCount = completedCount,
                favoritesCount = places.size
            )
        } else {
            currentProfile.copy(
                totalSavings = savings,
                tourPackageSpent = tourPkg,
                selfPlanSpent = selfPlan,
                placesVisitedCount = completedCount,
                favoritesCount = places.size
            )
        }
        currentProfile
    }

    override suspend fun updateProfile(profile: UserProfile): UserProfile = withContext(ioDispatcher) {
        preferencesManager?.saveUserProfileDetails(
            name = profile.name,
            email = profile.email,
            phone = profile.phone,
            homeLocation = profile.homeLocation
        )
        currentProfile = profile
        currentProfile
    }

    override suspend fun getUserStats(): UserStats = withContext(ioDispatcher) {
        val places = getSavedPlaces()
        val trips = getUserTrips()
        val upcoming = trips.count { it.status.equals("UPCOMING", ignoreCase = true) }
        val completed = trips.count { it.status.equals("COMPLETED", ignoreCase = true) }
        val (savings, _, _) = computeFinancials(trips)
        UserStats(
            totalTrips = trips.size,
            upcomingTrips = upcoming,
            completedTrips = completed,
            placesVisited = completed,
            totalSaved = savings,
            favorites = places.size,
            savedPlaces = places.size,
            itineraries = trips.size,
            reviews = 0
        )
    }

    override suspend fun getSavedPlaces(): List<SavedPlace> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                return@withContext db.savedPlaceDao().getSavedPlacesList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        inMemorySavedPlaces.toList()
    }

    override suspend fun addSavedPlace(place: SavedPlace): List<SavedPlace> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                db.savedPlaceDao().insertSavedPlace(SavedPlaceEntity.fromDomainModel(place))
                return@withContext db.savedPlaceDao().getSavedPlacesList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        if (inMemorySavedPlaces.none { it.id == place.id }) {
            inMemorySavedPlaces.add(place)
        }
        inMemorySavedPlaces.toList()
    }

    override suspend fun removeSavedPlace(placeId: String): List<SavedPlace> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                db.savedPlaceDao().deleteSavedPlace(placeId)
                return@withContext db.savedPlaceDao().getSavedPlacesList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        inMemorySavedPlaces.removeAll { it.id == placeId }
        inMemorySavedPlaces.toList()
    }

    override suspend fun isPlaceSaved(placeId: String): Boolean = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                return@withContext db.savedPlaceDao().isSaved(placeId)
            } catch (e: Exception) {
                // Ignore
            }
        }
        inMemorySavedPlaces.any { it.id == placeId }
    }

    override suspend fun getUserTrips(): List<UserTripSummary> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                return@withContext db.tripDao().getAllTripsList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        inMemoryTrips.toList()
    }

    override suspend fun addTrip(trip: UserTripSummary): List<UserTripSummary> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                db.tripDao().insertTrip(TripEntity.fromDomainModel(trip))
                return@withContext db.tripDao().getAllTripsList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        inMemoryTrips.removeAll { it.id == trip.id }
        inMemoryTrips.add(0, trip)
        inMemoryTrips.toList()
    }

    override suspend fun updateTrip(trip: UserTripSummary): List<UserTripSummary> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                db.tripDao().updateTrip(TripEntity.fromDomainModel(trip))
                return@withContext db.tripDao().getAllTripsList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        val index = inMemoryTrips.indexOfFirst { it.id == trip.id }
        if (index != -1) inMemoryTrips[index] = trip
        inMemoryTrips.toList()
    }

    override suspend fun deleteTrip(tripId: String): List<UserTripSummary> = withContext(ioDispatcher) {
        database?.let { db ->
            try {
                db.tripDao().deleteTrip(tripId)
                db.itineraryDao().deleteItinerary(tripId)
                return@withContext db.tripDao().getAllTripsList().map { it.toDomainModel() }
            } catch (e: Exception) {
                // Ignore
            }
        }
        inMemoryTrips.removeAll { it.id == tripId }
        inMemoryTrips.toList()
    }

    override suspend fun getTravelPreferences(): TravelPreference {
        val styleName = preferencesManager?.getUserProfilePreferences()?.travelStyle
        val parsedStyle = styleName?.let {
            TravelStyle.entries.firstOrNull { entry -> entry.name.equals(it, ignoreCase = true) }
        }
        if (parsedStyle != null) {
            travelPrefs = travelPrefs.copy(travelStyle = parsedStyle)
        }
        return travelPrefs
    }

    override suspend fun updateTravelPreferences(prefs: TravelPreference): TravelPreference {
        travelPrefs = prefs
        preferencesManager?.saveTravelStyle(
            prefs.travelStyle.name.lowercase().replaceFirstChar { it.uppercase() }
        )
        return travelPrefs
    }

    override suspend fun getBudgetPreferences(): BudgetPreference {
        return budgetPrefs
    }

    override suspend fun updateBudgetPreferences(prefs: BudgetPreference): BudgetPreference {
        budgetPrefs = prefs
        return budgetPrefs
    }

    override suspend fun getNotificationSettings(): NotificationSettings {
        return notificationPrefs
    }

    override suspend fun updateNotificationSettings(settings: NotificationSettings): NotificationSettings {
        notificationPrefs = settings
        return notificationPrefs
    }
}
