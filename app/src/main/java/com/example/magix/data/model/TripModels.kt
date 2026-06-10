package com.example.magix.data.model

import java.util.UUID

data class Trip(
    val id: String = UUID.randomUUID().toString(),
    val location: String,
    val daysCount: Int,
    val budget: String,
    val imageUrl: String,
    val itinerary: List<DayPlan>,
    val checklist: List<ChecklistItem>
)

data class DayPlan(
    val dayNumber: Int,
    val dayName: String,
    val activities: List<ActivityItem>
)

data class ActivityItem(
    val time: String,
    val title: String,
    val description: String
)

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isCompleted: Boolean = false
)
