package com.example.magix.data.repository

import com.example.magix.BuildConfig
import com.example.magix.data.api.GeminiApi
import com.example.magix.data.api.GeminiContent
import com.example.magix.data.api.GeminiGenerationConfig
import com.example.magix.data.api.GeminiPart
import com.example.magix.data.api.GeminiRequest
import com.example.magix.data.api.UnsplashApi
import com.example.magix.data.model.ActivityItem
import com.example.magix.data.model.ChecklistItem
import com.example.magix.data.model.DayPlan
import com.example.magix.data.model.Trip
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.zip
import java.util.UUID

class TravelRepository(
    private val geminiApi: GeminiApi,
    private val unsplashApi: UnsplashApi,
    private val gson: Gson
) {
    fun generateTripPlan(
        location: String,
        budget: String,
        daysCount: Int
    ): Flow<Trip> {
        val geminiKey = BuildConfig.GEMINI_API_KEY
        val unsplashKey = BuildConfig.UNSPLASH_ACCESS_KEY
        val textFlow = flow {
            val prompt = buildPrompt(location, budget, daysCount)
            val responseText = if (geminiKey.isNotBlank()) {
                try {
                    val request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                        generationConfig = GeminiGenerationConfig()
                    )
                    val result = geminiApi.generateContent(geminiKey, request)
                    result.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
                } catch (e: Exception) {
                    android.util.Log.e("MAGIX_TRAVEL", "Gemini API error", e)
                    ""
                }
            } else {
                ""
            }
            emit(parseOrFallback(responseText, location, budget, daysCount))
        }

        val imageFlow = flow {
            val imageUrl = if (unsplashKey.isNotBlank()) {
                try {
                    val result = unsplashApi.searchPhotos(location, unsplashKey, 1)
                    result.results.firstOrNull()?.urls?.regular ?: ""
                } catch (e: Exception) {
                    android.util.Log.e("MAGIX_TRAVEL", "Unsplash API error", e)
                    ""
                }
            } else {
                ""
            }
            emit(imageUrl.ifBlank { getFallbackImageUrl(location) })
        }

        return textFlow.zip(imageFlow) { trip, imageUrl ->
            trip.copy(imageUrl = imageUrl)
        }
    }

    private fun buildPrompt(location: String, budget: String, daysCount: Int): String {
        return """
            Generate a travel plan for $location for $daysCount days with a $budget budget.
            Return ONLY a valid JSON object matching this schema. Do not wrap in markdown or any text.
            {
              "itinerary": [
                {
                  "dayNumber": 1,
                  "dayName": "Day name or title",
                  "activities": [
                    {
                      "time": "Time (e.g. 09:00 AM)",
                      "title": "Activity title",
                      "description": "Short description of the activity"
                    }
                  ]
                }
              ],
              "checklist": ["Item to pack 1", "Item to pack 2"]
            }
        """.trimIndent()
    }

    private fun parseOrFallback(jsonText: String, location: String, budget: String, daysCount: Int): Trip {
        val cleanedJson = cleanJsonString(jsonText)
        if (cleanedJson.isNotBlank()) {
            try {
                val parsed = gson.fromJson(cleanedJson, GeminiResponseSchema::class.java)
                if (parsed.itinerary != null) {
                    val checklistItems = parsed.checklist?.map { ChecklistItem(title = it) } ?: emptyList()
                    return Trip(
                        location = location,
                        daysCount = daysCount,
                        budget = budget,
                        imageUrl = "",
                        itinerary = parsed.itinerary,
                        checklist = checklistItems
                    )
                }
            } catch (e: Exception) {
            }
        }
        return generateMockTrip(location, budget, daysCount)
    }

    private fun cleanJsonString(jsonText: String): String {
        var clean = jsonText.trim()
        if (clean.startsWith("```json")) {
            clean = clean.removePrefix("```json")
        } else if (clean.startsWith("```")) {
            clean = clean.removePrefix("```")
        }
        if (clean.endsWith("```")) {
            clean = clean.removeSuffix("```")
        }
        return clean.trim()
    }

    private fun generateMockTrip(location: String, budget: String, daysCount: Int): Trip {
        val isKapchagay = location.contains("Капчагай", ignoreCase = true) || location.contains("Kapchagay", ignoreCase = true)
        val isAlmaty = location.contains("Алматы", ignoreCase = true) || location.contains("Almaty", ignoreCase = true)

        val itinerary = mutableListOf<DayPlan>()
        val checklist = mutableListOf<ChecklistItem>()

        if (isKapchagay) {
            itinerary.add(
                DayPlan(
                    dayNumber = 1,
                    dayName = "День 1: Выезд и Заселение на Капчагае",
                    activities = listOf(
                        ActivityItem("09:00", "Сборы в Алматы и выезд", "Выезд из города по Капчагайской трассе. Дорога займет около часа."),
                        ActivityItem("11:00", "Заселение в отель/зону отдыха", "Прибытие на Капчагайское водохранилище, заселение в комфортабельный отель с бассейном."),
                        ActivityItem("13:00", "Обед на побережье", "Вкусный обед со свежей рыбой в прибрежном ресторанчике."),
                        ActivityItem("15:00", "Пляжный отдых и купание", "Свободное время на пляже: плавание, катание на гидроциклах или загар."),
                        ActivityItem("19:00", "Ужин под закат", "Прекрасный вечерний ужин с видом на заходящее солнце за водную гладь.")
                    )
                )
            )
            if (daysCount > 1) {
                itinerary.add(
                    DayPlan(
                        dayNumber = 2,
                        dayName = "День 2: Водные приключения и Возвращение",
                        activities = listOf(
                            ActivityItem("09:00", "Завтрак с видом на воду", "Сытный завтрак на террасе отеля."),
                            ActivityItem("10:30", "Аренда лодки или катера", "Прогулка на катере по водохранилищу с посещением живописных бухт."),
                            ActivityItem("14:00", "Барбекю на открытом воздухе", "Пикник на пляже с приготовлением шашлыков."),
                            ActivityItem("17:00", "Сборы и обратный путь", "Сборы вещей, выезд обратно в Алматы с приятной усталостью.")
                        )
                    )
                )
            }
            checklist.addAll(
                listOf(
                    ChecklistItem(title = "Солнцезащитный крем SPF 50"),
                    ChecklistItem(title = "Плавки или купальник"),
                    ChecklistItem(title = "Солнцезащитные очки"),
                    ChecklistItem(title = "Пляжное полотенце"),
                    ChecklistItem(title = "Головной убор (кепка/шляпа)"),
                    ChecklistItem(title = "Питьевая вода в дорогу")
                )
            )
        } else if (isAlmaty) {
            itinerary.add(
                DayPlan(
                    dayNumber = 1,
                    dayName = "День 1: Сердце Алматы и Горы",
                    activities = listOf(
                        ActivityItem("09:00", "Завтрак в кофейне на Панфилова", "Ароматный кофе и круассаны на пешеходной улице в центре города."),
                        ActivityItem("10:30", "Подъем на Медеу", "Поездка на легендарный высокогорный каток Медеу на автобусе или такси."),
                        ActivityItem("12:00", "Канатная дорога на Шымбулак", "Подъем на современный горнолыжный курорт Шымбулак, прогулка на высоте 2260 метров."),
                        ActivityItem("14:00", "Обед в горах", "Казахская национальная или европейская кухня в ресторане Chalet с видом на горы."),
                        ActivityItem("16:30", "Прогулка на Кок-Тобе", "Спуск в город и подъем на гору Кок-Тобе на закате для панорамного вида на город.")
                    )
                )
            )
            if (daysCount > 1) {
                itinerary.add(
                    DayPlan(
                        dayNumber = 2,
                        dayName = "День 2: Культура и Каньоны",
                        activities = listOf(
                            ActivityItem("08:00", "Ранний выезд на Чарынский каньон", "Путешествие в 'Долину замков'. Время в пути около 3 часов."),
                            ActivityItem("11:00", "Пешая прогулка по каньону", "Спуск на дно каньона, прогулка среди невероятных глиняных башен до реки Чарын."),
                            ActivityItem("13:30", "Пикник у бурной реки", "Обед-пикник в беседке у прохладной реки Чарын."),
                            ActivityItem("15:00", "Возвращение в город", "Дорога назад с остановкой на перевале для панорамных фото."),
                            ActivityItem("19:30", "Ужин в этно-ресторане", "Посещение ресторана традиционной кухни для дегустации бешбармака.")
                        )
                    )
                )
            }
            checklist.addAll(
                listOf(
                    ChecklistItem(title = "Удобная трекинговая обувь"),
                    ChecklistItem(title = "Ветровка или легкая куртка"),
                    ChecklistItem(title = "Powerbank для телефона"),
                    ChecklistItem(title = "Солнцезащитные очки"),
                    ChecklistItem(title = "Наличные деньги для сувениров"),
                    ChecklistItem(title = "Увлажняющий гигиенический бальзам")
                )
            )
        } else {
            for (i in 1..daysCount) {
                itinerary.add(
                    DayPlan(
                        dayNumber = i,
                        dayName = "День $i: Знакомство с $location",
                        activities = listOf(
                            ActivityItem("09:00", "Утренний променад", "Прогулка по главным улицам и центральным площадям города."),
                            ActivityItem("11:30", "Главная достопримечательность", "Посещение ключевого туристического объекта локации $location."),
                            ActivityItem("14:00", "Обед с местным колоритом", "Дегустация локальных блюд в популярном заведении."),
                            ActivityItem("16:00", "Музейная или природная экскурсия", "Погружение в историю места или отдых в парковой зоне."),
                            ActivityItem("19:00", "Уютный вечерний ужин", "Отдых после насыщенного дня в атмосферном ресторане.")
                        )
                    )
                )
            }
            checklist.addAll(
                listOf(
                    ChecklistItem(title = "Паспорт и документы"),
                    ChecklistItem(title = "Зарядные устройства"),
                    ChecklistItem(title = "Аптечка первой необходимости"),
                    ChecklistItem(title = "Комфортная сменная обувь"),
                    ChecklistItem(title = "Зонт или дождевик")
                )
            )
        }

        return Trip(
            location = location,
            daysCount = daysCount,
            budget = budget,
            imageUrl = "",
            itinerary = itinerary,
            checklist = checklist
        )
    }

    private fun getFallbackImageUrl(location: String): String {
        return when {
            location.contains("Капчагай", ignoreCase = true) || location.contains("Kapchagay", ignoreCase = true) -> {
                "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop&q=80"
            }
            location.contains("Алматы", ignoreCase = true) || location.contains("Almaty", ignoreCase = true) -> {
                "https://images.unsplash.com/photo-1589779267444-40548106eeef?w=800&auto=format&fit=crop&q=80"
            }
            else -> {
                "https://images.unsplash.com/photo-1488646953014-85cb44e25828?w=800&auto=format&fit=crop&q=80"
            }
        }
    }
}

data class GeminiResponseSchema(
    val itinerary: List<DayPlan>?,
    val checklist: List<String>?
)
