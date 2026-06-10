package com.example.magix.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.magix.data.model.ChecklistItem
import com.example.magix.data.model.Trip
import com.example.magix.data.repository.TravelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripUiState(
    val trips: List<Trip> = emptyList(),
    val isGenerating: Boolean = false,
    val error: String? = null
)

class TripViewModel(
    private val repository: TravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TripUiState())
    val uiState: StateFlow<TripUiState> = _uiState.asStateFlow()

    init {
        val defaultTrip = repository.generateTripPlan(
            location = "Капчагай",
            budget = "Средний",
            daysCount = 2
        )
        viewModelScope.launch {
            defaultTrip.collect { trip ->
                _uiState.update { it.copy(trips = listOf(trip)) }
            }
        }
    }

    fun generateTrip(location: String, budget: String, daysCount: Int) {
        viewModelScope.launch {
            repository.generateTripPlan(
                location = location,
                budget = budget,
                daysCount = daysCount
            ).onStart {
                _uiState.update { it.copy(isGenerating = true, error = null) }
            }.catch { e ->
                _uiState.update { it.copy(isGenerating = false, error = e.localizedMessage) }
            }.collect { newTrip ->
                _uiState.update {
                    it.copy(
                        trips = it.trips + newTrip,
                        isGenerating = false
                    )
                }
            }
        }
    }

    fun toggleChecklistItem(tripId: String, itemId: String) {
        _uiState.update { state ->
            val updatedTrips = state.trips.map { trip ->
                if (trip.id == tripId) {
                    val updatedChecklist = trip.checklist.map { item ->
                        if (item.id == itemId) {
                            item.copy(isCompleted = !item.isCompleted)
                        } else {
                            item
                        }
                    }
                    trip.copy(checklist = updatedChecklist)
                } else {
                    trip
                }
            }
            state.copy(trips = updatedTrips)
        }
    }

    fun addChecklistItem(tripId: String, title: String) {
        if (title.isBlank()) return
        _uiState.update { state ->
            val updatedTrips = state.trips.map { trip ->
                if (trip.id == tripId) {
                    trip.copy(checklist = trip.checklist + ChecklistItem(title = title))
                } else {
                    trip
                }
            }
            state.copy(trips = updatedTrips)
        }
    }

    fun deleteChecklistItem(tripId: String, itemId: String) {
        _uiState.update { state ->
            val updatedTrips = state.trips.map { trip ->
                if (trip.id == tripId) {
                    val updatedChecklist = trip.checklist.filter { it.id != itemId }
                    trip.copy(checklist = updatedChecklist)
                } else {
                    trip
                }
            }
            state.copy(trips = updatedTrips)
        }
    }
}
