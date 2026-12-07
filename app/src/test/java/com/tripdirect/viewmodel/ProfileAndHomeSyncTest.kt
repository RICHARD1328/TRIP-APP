package com.tripdirect.viewmodel

import com.tripdirect.data.model.SavedPlace
import com.tripdirect.data.model.UserProfile
import com.tripdirect.data.model.UserTripSummary
import com.tripdirect.data.repository.MockHomeRepository
import com.tripdirect.data.repository.MockProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileAndHomeSyncTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun userProfileInitials_handlesBlankSingleAndMultiWordNames() {
        assertEquals("TD", UserProfile(name = "").initials)
        assertEquals("PR", UserProfile(name = "Priya").initials)
        assertEquals("PS", UserProfile(name = "Priya Sharma").initials)
        assertEquals("AN", UserProfile(name = "Arun Kumar Nair").initials)
    }

    @Test
    fun mockHomeRepository_hasNoHardcodedDemoUserOrLocation() = runTest(testDispatcher) {
        val repo = MockHomeRepository()
        assertNull(repo.getCurrentUser().getOrNull())
        assertEquals("", repo.getHomeLocation())
        assertNull(repo.getActiveTrip().getOrNull())
    }

    @Test
    fun profileViewModel_tripCountsAndSavingsMatchAddedAndDeletedTrips() = runTest(testDispatcher) {
        val repo = MockProfileRepository(ioDispatcher = testDispatcher)
        val viewModel = ProfileViewModel(repo)
        advanceUntilIdle()

        assertEquals(0, viewModel.stats.value.totalTrips)
        assertEquals(0, viewModel.stats.value.upcomingTrips)
        assertEquals(0, viewModel.stats.value.completedTrips)
        assertEquals(0, viewModel.trips.value.size)

        val upcomingTrip = UserTripSummary(
            id = "t1",
            title = "Munnar",
            dates = "20 Aug - 23 Aug",
            durationDays = 3,
            travelersCount = 2,
            estimatedBudget = 10000.0,
            status = "UPCOMING"
        )
        val completedTrip = UserTripSummary(
            id = "t2",
            title = "Goa",
            dates = "10 Jul - 12 Jul",
            durationDays = 2,
            travelersCount = 2,
            estimatedBudget = 8000.0,
            status = "COMPLETED"
        )

        viewModel.addTrip(upcomingTrip)
        viewModel.addTrip(completedTrip)
        advanceUntilIdle()

        assertEquals(2, viewModel.trips.value.size)
        assertEquals(2, viewModel.stats.value.totalTrips)
        assertEquals(1, viewModel.stats.value.upcomingTrips)
        assertEquals(1, viewModel.stats.value.completedTrips)
        assertTrue(viewModel.profile.value.totalSavings > 0)

        viewModel.deleteTrip("t1")
        advanceUntilIdle()

        assertEquals(1, viewModel.trips.value.size)
        assertEquals(1, viewModel.stats.value.totalTrips)
        assertEquals(0, viewModel.stats.value.upcomingTrips)
        assertEquals(1, viewModel.stats.value.completedTrips)
    }

    @Test
    fun profileViewModel_savedPlacesCountMatchesFavoritesStat() = runTest(testDispatcher) {
        val repo = MockProfileRepository(ioDispatcher = testDispatcher)
        val viewModel = ProfileViewModel(repo)
        advanceUntilIdle()

        viewModel.addSavedPlace(
            SavedPlace(id = "sp1", name = "Ooty Lake", location = "Ooty", destination = "Ooty")
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.savedPlaces.value.size)
        assertEquals(1, viewModel.stats.value.favorites)
        assertEquals(1, viewModel.stats.value.savedPlaces)

        viewModel.removeSavedPlace("sp1")
        advanceUntilIdle()

        assertEquals(0, viewModel.savedPlaces.value.size)
        assertEquals(0, viewModel.stats.value.favorites)
    }
}
