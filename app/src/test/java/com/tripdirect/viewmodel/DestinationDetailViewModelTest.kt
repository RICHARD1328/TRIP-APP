package com.tripdirect.viewmodel

import com.tripdirect.data.repository.DestinationRepository
import com.tripdirect.data.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DestinationDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: DestinationRepository
    private lateinit var weatherRepository: WeatherRepository
    private lateinit var viewModel: DestinationDetailViewModel

    private val all18Destinations = listOf(
        "ooty", "munnar", "kodaikanal", "goa", "jaipur", "manali",
        "coorg", "alleppey", "darjeeling", "wayanad", "pondicherry",
        "agra", "delhi", "mumbai", "chennai", "hyderabad", "bengaluru", "kochi"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = DestinationRepository()
        weatherRepository = WeatherRepository()
        viewModel = DestinationDetailViewModel(repository, weatherRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateIsLoading() {
        assertEquals(DestinationDetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun testLoadDestinationImmediatelyEmitsSuccessForAll18Destinations() = runTest {
        for (destId in all18Destinations) {
            viewModel.loadDestination(destId)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue("State for '$destId' should be Success, got $state", state is DestinationDetailUiState.Success)
            val successState = state as DestinationDetailUiState.Success

            assertEquals(destId, successState.destination.id)
            assertFalse("Destination name should not be blank", successState.destination.name.isBlank())
            assertFalse("Hero image should not be blank", successState.heroImageUrl.isBlank())
            assertTrue(
                "Destination '$destId' must have >= 4 popular attractions, found ${successState.destination.popularAttractions.size}",
                successState.destination.popularAttractions.size >= 4
            )

            // Verify each attraction has non-blank details
            successState.destination.popularAttractions.forEach { attraction ->
                assertFalse("Attraction name must not be blank in $destId", attraction.name.isBlank())
                assertFalse("Attraction category must not be blank in $destId", attraction.category.isBlank())
                assertFalse("Attraction description must not be blank in $destId", attraction.description.isBlank())
                assertFalse("Attraction imageUrl must not be blank in $destId", attraction.imageUrl.isBlank())
            }
        }
    }

    @Test
    fun testLoadDestinationOotyContainsSpecificAttractions() = runTest {
        viewModel.loadDestination("ooty")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DestinationDetailUiState.Success)
        val success = state as DestinationDetailUiState.Success

        assertEquals("Ooty", success.destination.name)
        val attractionNames = success.destination.popularAttractions.map { it.name }
        assertTrue("Must contain Ooty Lake", attractionNames.any { it.contains("Ooty Lake") })
        assertTrue("Must contain Botanical Garden", attractionNames.any { it.contains("Botanical Garden") })
        assertTrue("Must contain Doddabetta Peak", attractionNames.any { it.contains("Doddabetta Peak") })
        assertTrue("Must contain Rose Garden", attractionNames.any { it.contains("Rose Garden") })
    }

    @Test
    fun testLoadDestinationMunnarContainsSpecificAttractions() = runTest {
        viewModel.loadDestination("munnar")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DestinationDetailUiState.Success)
        val success = state as DestinationDetailUiState.Success

        assertEquals("Munnar", success.destination.name)
        val attractionNames = success.destination.popularAttractions.map { it.name }
        assertTrue("Must contain Eravikulam", attractionNames.any { it.contains("Eravikulam") })
        assertTrue("Must contain Mattupetty Dam", attractionNames.any { it.contains("Mattupetty") })
        assertTrue("Must contain Top Station", attractionNames.any { it.contains("Top Station") })
    }

    @Test
    fun testLoadDestinationGoaContainsSpecificAttractions() = runTest {
        viewModel.loadDestination("goa")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DestinationDetailUiState.Success)
        val success = state as DestinationDetailUiState.Success

        assertEquals("Goa", success.destination.name)
        val attractionNames = success.destination.popularAttractions.map { it.name }
        assertTrue("Must contain Baga Beach", attractionNames.any { it.contains("Baga Beach") })
        assertTrue("Must contain Fort Aguada", attractionNames.any { it.contains("Fort Aguada") })
        assertTrue("Must contain Basilica of Bom Jesus", attractionNames.any { it.contains("Bom Jesus") })
    }

    @Test
    fun testLoadDestinationWithInvalidIdEmitsError() = runTest {
        viewModel.loadDestination("non_existent_destination_12345")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("State should be Error for nonexistent destination", state is DestinationDetailUiState.Error)
        val errorState = state as DestinationDetailUiState.Error
        assertEquals("Destination not found", errorState.message)
    }

    @Test
    fun testRetryDestinationAfterError() = runTest {
        viewModel.loadDestination("non_existent_destination")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is DestinationDetailUiState.Error)

        viewModel.loadDestination("jaipur")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is DestinationDetailUiState.Success)

        // Now trigger retry
        viewModel.retryDestination()
        advanceUntilIdle()
        val retryState = viewModel.uiState.value
        assertTrue(retryState is DestinationDetailUiState.Success)
        assertEquals("jaipur", (retryState as DestinationDetailUiState.Success).destination.id)
    }

    @Test
    fun testAliasResolutionInViewModel() = runTest {
        // Numeric alias "1" -> ooty
        viewModel.loadDestination("1")
        advanceUntilIdle()
        val state1 = viewModel.uiState.value
        assertTrue(state1 is DestinationDetailUiState.Success)
        assertEquals("ooty", (state1 as DestinationDetailUiState.Success).destination.id)

        // Nickname "Pink City" -> jaipur
        viewModel.loadDestination("Pink City")
        advanceUntilIdle()
        val state2 = viewModel.uiState.value
        assertTrue(state2 is DestinationDetailUiState.Success)
        assertEquals("jaipur", (state2 as DestinationDetailUiState.Success).destination.id)
    }
}
