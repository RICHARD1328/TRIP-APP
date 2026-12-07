package com.tripdirect.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tripdirect.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import com.tripdirect.data.network.AiPlannerApi
import com.tripdirect.data.network.ApiClient

class DestinationRepository {

    private val api: AiPlannerApi
        get() = ApiClient.getAiPlannerApi()

    private val savedDestinationIds = MutableStateFlow<Set<String>>(setOf("ooty", "1"))
    val savedIds: StateFlow<Set<String>> = savedDestinationIds.asStateFlow()

    suspend fun getSocialContentForDestination(destinationId: String, destName: String): List<SocialContent> {
        return try {
            val resp = api.getDestinationDetail(destinationId)
            if (resp.isSuccessful && resp.body() != null) {
                val d = resp.body()!!
                val list = d.social_content.map { sDto ->
                    SocialContent(
                        id = sDto.id,
                        destinationId = sDto.destination_id,
                        platform = sDto.platform,
                        title = sDto.title,
                        reelUrl = sDto.reel_url,
                        thumbnailUrl = sDto.thumbnail_url,
                        creatorName = sDto.creator_name,
                        description = sDto.description,
                        verified = sDto.verified,
                        active = sDto.active
                    )
                }
                if (list.isNotEmpty()) return list
            }
            getFallbackSocialContent(destName)
        } catch (e: Exception) {
            getFallbackSocialContent(destName)
        }
    }

    fun getFallbackSocialContent(destName: String): List<SocialContent> {
        val key = destName.lowercase()
        return when {
            "munnar" in key -> listOf(
                SocialContent(
                    id = "social_munnar_1",
                    destinationId = "munnar",
                    platform = "instagram",
                    title = "Munnar Tea Gardens & Misty Peaks",
                    reelUrl = "https://www.instagram.com/reel/C3MunnarReel1/",
                    thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/09/Munnar_-_Tea_Plantations.jpg/1280px-Munnar_-_Tea_Plantations.jpg",
                    creatorName = "KeralaTravelVibes",
                    description = "Breathtaking aerial view of Munnar's rolling tea plantations and cloud-capped hills.",
                    verified = true,
                    active = true
                ),
                SocialContent(
                    id = "social_munnar_2",
                    destinationId = "munnar",
                    platform = "instagram",
                    title = "Top Station Sunset Point",
                    reelUrl = "https://www.instagram.com/reel/C3MunnarReel2/",
                    thumbnailUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800",
                    creatorName = "WanderlustIndia",
                    description = "Watching golden hour above the clouds at Top Station Munnar.",
                    verified = true,
                    active = true
                )
            )
            "ooty" in key -> listOf(
                SocialContent(
                    id = "social_ooty_1",
                    destinationId = "ooty",
                    platform = "instagram",
                    title = "Nilgiri Mountain Toy Train Ride",
                    reelUrl = "https://www.instagram.com/reel/C4OotyReel99/",
                    thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/5/55/Ooty_Emerald_Lake.jpg",
                    creatorName = "TamilNaduExplorers",
                    description = "Riding the iconic UNESCO heritage steam train from Coonoor to Ooty.",
                    verified = true,
                    active = true
                ),
                SocialContent(
                    id = "social_ooty_2",
                    destinationId = "ooty",
                    platform = "instagram",
                    title = "Ooty Lake Boating & Rose Garden",
                    reelUrl = "https://www.instagram.com/reel/C4OotyReel88/",
                    thumbnailUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800",
                    creatorName = "SouthIndiaStories",
                    description = "Boating on serene Ooty Lake and exploring thousands of roses in bloom.",
                    verified = true,
                    active = true
                )
            )
            "coorg" in key -> listOf(
                SocialContent(
                    id = "social_coorg_1",
                    destinationId = "coorg",
                    platform = "instagram",
                    title = "Coorg Coffee Plantation Walk & Abbey Falls",
                    reelUrl = "https://www.instagram.com/reel/C5CoorgReel12/",
                    thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f6/ABBEY_FALLS_%2CCOORG_%2CKARNATAKA.jpg/1280px-ABBEY_FALLS_%2CCOORG_%2CKARNATAKA.jpg",
                    creatorName = "KarnatakaDiaries",
                    description = "Smelling fresh coffee beans and visiting roaring Abbey Falls in Madikeri.",
                    verified = true,
                    active = true
                )
            )
            "goa" in key -> listOf(
                SocialContent(
                    id = "social_goa_1",
                    destinationId = "goa",
                    platform = "instagram",
                    title = "Goa Golden Hour Sunset at Palolem Beach",
                    reelUrl = "https://www.instagram.com/reel/C6GoaReel77/",
                    thumbnailUrl = "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?w=800",
                    creatorName = "GoaTravelReels",
                    description = "Relaxing beach vibes, palm trees, and ocean sunsets in South Goa.",
                    verified = true,
                    active = true
                )
            )
            else -> emptyList()
        }
    }

    fun toggleSave(destinationId: String) {
        val current = savedDestinationIds.value.toMutableSet()
        if (current.contains(destinationId)) {
            current.remove(destinationId)
        } else {
            current.add(destinationId)
        }
        savedDestinationIds.value = current
    }

    /**
     * Loads destinations from local assets JSON file if context is provided.
     * Falls back to built-in local destinations dataset.
     */
    fun loadDestinationsFromAssets(context: Context): List<Destination> {
        return try {
            val jsonString = context.assets.open("destinations.json").bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<Destination>>() {}.type
            Gson().fromJson<List<Destination>>(jsonString, type) ?: destinationsList
        } catch (e: Exception) {
            destinationsList
        }
    }

    fun getAllDestinations(): List<Destination> = destinationsList

    fun getTouristPlaces(destinationId: String): List<TouristPlace> {
        return getDestinationById(destinationId)?.popularAttractions ?: emptyList()
    }

    fun getDestinationById(id: String?): Destination? {
        if (id.isNullOrBlank()) return null
        
        // Handle URL encoding or route prefixes if passed
        val decoded = try {
            java.net.URLDecoder.decode(id.trim(), "UTF-8")
        } catch (_: Exception) {
            id.trim()
        }
        val cleanId = decoded
            .removePrefix("destination/")
            .removePrefix("destination_details/")
            .trim()
            .lowercase()

        // 1. Direct ID, Name or Official Name match
        destinationsList.firstOrNull { 
            it.id.equals(cleanId, ignoreCase = true) || 
            it.name.equals(cleanId, ignoreCase = true) ||
            (it.officialName != null && it.officialName.lowercase().contains(cleanId))
        }?.let { return it }

        // 2. Numeric / Regional Aliases
        val aliasId = when (cleanId) {
            "1" -> "ooty"
            "2" -> "munnar"
            "3" -> "kodaikanal"
            "4" -> "goa"
            "5" -> "jaipur"
            "6" -> "manali"
            "7" -> "coorg"
            "8" -> "alleppey"
            "9" -> "darjeeling"
            "10" -> "wayanad"
            "11" -> "pondicherry"
            "12" -> "agra"
            "13" -> "delhi"
            "14" -> "mumbai"
            "15" -> "chennai"
            "16" -> "hyderabad"
            "17" -> "bengaluru"
            "18" -> "kochi"
            "kerala" -> "munnar"
            "pink city" -> "jaipur"
            "city of taj" -> "agra"
            "bombay" -> "mumbai"
            "bangalore" -> "bengaluru"
            "madras" -> "chennai"
            "cochin" -> "kochi"
            "kodagu" -> "coorg"
            "udhagamandalam" -> "ooty"
            "city of pearls" -> "hyderabad"
            else -> null
        }
        if (aliasId != null) {
            destinationsList.firstOrNull { it.id == aliasId }?.let { return it }
        }

        // 3. Partial substring match
        return destinationsList.firstOrNull { 
            it.name.lowercase().contains(cleanId) || 
            cleanId.contains(it.id.lowercase()) ||
            it.state.lowercase().contains(cleanId)
        }
    }

    fun searchDestinations(query: String): List<Destination> {
        if (query.isBlank()) return destinationsList
        val lower = query.trim().lowercase()
        return destinationsList.filter { 
            it.name.lowercase().contains(lower) || 
            it.state.lowercase().contains(lower) || 
            it.region.lowercase().contains(lower) 
        }
    }

    private val destinationsList = listOf(
        // 1. OOTY
        Destination(
            id = "ooty",
            name = "Ooty",
            officialName = "Udhagamandalam / Ootacamund",
            tagline = "Queen of the Nilgiris",
            state = "Tamil Nadu",
            country = "India",
            region = "Nilgiris",
            rating = 4.5,
            category = "Hill Station",
            description = "Ooty is a scenic hill destination in the Nilgiris of Tamil Nadu, known for its cool climate, tea estates, gardens, lakes and mountain scenery.",
            estimatedDailyBudget = "₹2,000–₹4,000/day",
            weather = "18°C • Mild & Pleasant",
            latitude = 11.4102,
            longitude = 76.6950,
            googleSearchQuery = "Ooty Tamil Nadu India",
            fallbackImageUrl = "https://upload.wikimedia.org/wikipedia/commons/5/55/Ooty_Emerald_Lake.jpg",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_ooty_1",
                    name = "Ooty Lake",
                    category = "Boating & Nature",
                    rating = 4.4,
                    description = "Scenic artificial lake built by John Sullivan in 1824 offering pedal, row, and motor boat rides amidst eucalyptus trees.",
                    ticketPriceStatus = "₹30 entry • Boating extra",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.4086,
                    longitude = 76.6896,
                    destinationId = "ooty", entryFee = 30
                ),
                AttractionInfo(
                    id = "att_ooty_2",
                    name = "Government Botanical Garden",
                    category = "Flora & Nature",
                    rating = 4.5,
                    description = "55-acre terraced garden laid out in 1848 featuring over a thousand species of exotic flora, lush lawns, and a 20-million-year-old fossil tree trunk.",
                    ticketPriceStatus = "₹50 entry",
                    imageUrl = "https://images.unsplash.com/photo-1585320806297-9794b3e4eeae?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.4162,
                    longitude = 76.7118,
                    destinationId = "ooty", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_ooty_3",
                    name = "Doddabetta Peak",
                    category = "Viewpoint & Trek",
                    rating = 4.6,
                    description = "Highest mountain peak in the Nilgiri Hills at 2,637 meters offering sweeping 360-degree panoramic views and a popular telescope house.",
                    ticketPriceStatus = "₹10 entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.4011,
                    longitude = 76.7360,
                    destinationId = "ooty", entryFee = 10
                ),
                AttractionInfo(
                    id = "att_ooty_4",
                    name = "Government Rose Garden",
                    category = "Flora & Garden",
                    rating = 4.5,
                    description = "Largest rose garden in India spanning five curved terraces with over 20,000 varieties of vibrant roses on the slopes of Elk Hill.",
                    ticketPriceStatus = "₹40 entry",
                    imageUrl = "https://images.unsplash.com/photo-1496062031456-07b8f162a322?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.4072,
                    longitude = 76.7153,
                    destinationId = "ooty", entryFee = 40
                ),
                AttractionInfo(
                    id = "att_ooty_5",
                    name = "Nilgiri Mountain Railway",
                    category = "Heritage Train",
                    rating = 4.8,
                    description = "UNESCO World Heritage meter-gauge toy train with blue steam engines traveling through 16 tunnels, 250 bridges, and steep mountain valleys.",
                    ticketPriceStatus = "Check ticket availability",
                    imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.4070,
                    longitude = 76.7020,
                    destinationId = "ooty", entryFee = 200
                ),
                AttractionInfo(
                    id = "att_ooty_6",
                    name = "Tea Factory and Museum",
                    category = "Culture & Tasting",
                    rating = 4.4,
                    description = "Educational hill station factory demonstrating the complete tea manufacturing journey from green leaf plucking to packaging with cardamom tea tasting.",
                    ticketPriceStatus = "₹10 entry • Tea tasting included",
                    imageUrl = "https://images.unsplash.com/photo-1576092768241-dec231879fc3?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.4230,
                    longitude = 76.7280,
                    destinationId = "ooty", entryFee = 10
                )
            ),
            hotels = listOf(
                HotelInfo(
                    id = "h1",
                    name = "Savoy - IHCL SeleQtions",
                    rating = 4.6,
                    priceInfo = "Prices vary — check current availability",
                    distance = "1.5 km from Town Center",
                    facilities = listOf("Free Wi-Fi", "Heritage Bar", "Spa", "Garden View"),
                    imageUrl = "https://images.unsplash.com/photo-1566073771259-6a8506099945?q=80&w=600&auto=format&fit=crop"
                ),
                HotelInfo(
                    id = "h2",
                    name = "Sterling Ooty Fern Hill",
                    rating = 4.4,
                    priceInfo = "Prices vary — check current availability",
                    distance = "2.8 km from Ooty Lake",
                    facilities = listOf("Mountain View", "Restaurant", "Games Room"),
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop"
                ),
                HotelInfo(
                    id = "h3",
                    name = "Sinclairs Retreat Ooty",
                    rating = 4.3,
                    priceInfo = "Prices vary — check current availability",
                    distance = "3.1 km from Botanical Garden",
                    facilities = listOf("Valley View", "Free Parking", "Buffet"),
                    imageUrl = "https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?q=80&w=600&auto=format&fit=crop"
                )
            ),
            transportInfo = TransportInfo(
                railway = "Nearest broad gauge railway station is Mettupalayam (40 km). Connects via Nilgiri Mountain Railway toy train.",
                airport = "Coimbatore International Airport (CJB) is approximately 88 km away.",
                bus = "Frequent government and private buses run from Bengaluru, Mysuru, Coimbatore, and Chennai.",
                road = "Well connected via NH181. Picturesque drive through 36 hairpin bends via Kallatty route or Coonoor route."
            ),
            localTransport = listOf(LocalTransportOption("Auto Rickshaw", "Metered or negotiated rate. Typical short trips ₹100–₹250."), LocalTransportOption("Taxi / Cab", "Daily sightseeing cabs typical ₹1,800–₹3,000 per day."), LocalTransportOption("Rental Scooter", "Available in town from ₹500–₹800/day.")),
            bestTime = listOf(BestTimeInfo("🌤 Pleasant Season", "October to March", "Cool and comfortable weather ideal for sightseeing."), BestTimeInfo("🌸 Summer Season", "April to June", "Popular flower show season and escape from summer heat."), BestTimeInfo("🌧 Monsoon Season", "July to September", "Heavy misty rainfall across tea hills; quiet season.")),
            thingsToDo = listOf(ThingToDoInfo("🌿 Nature", "Tea Garden Walk", "Stroll through rolling green tea estates in Coonoor and Ooty."), ThingToDoInfo("🏞 Sightseeing", "Nilgiri Toy Train Ride", "Ride the historic steam-operated toy train through tunnels."), ThingToDoInfo("🍴 Food", "Handmade Chocolate Tasting", "Sample freshly made homemade dark and milk chocolates."), ThingToDoInfo("📸 Photography", "Doddabetta Sunset", "Capture the golden hour over misty Blue Mountains.")),
            localFood = listOf(LocalFoodInfo("Ooty Homemade Chocolates", "Rich artisanal chocolates flavored with nuts, rum, and berries.", "Local Speciality"), LocalFoodInfo("Nilgiri Fresh Tea", "Fragrant high-altitude hill tea direct from local tea factories.", "Local Speciality"), LocalFoodInfo("Varkey (Ooty Bakery Snack)", "Crispy, flaky traditional hill baked pastry snack.", "Local Speciality")),
            safetyInformation = "Ooty is generally safe for tourists. Exercise caution on winding hill roads, especially in foggy condition. Keep warm clothing handy during night hours.",
            reviews = listOf(ReviewInfo("Anita S.", 4.5, "The view from Doddabetta was incredible! The weather in November was crisp and fresh.", "2 weeks ago"), ReviewInfo("Rahul M.", 5.0, "Riding the Nilgiri toy train was a highlight for our family. Highly recommend booking in advance.", "1 month ago"))
        ),

        // 2. MUNNAR
        Destination(
            id = "munnar",
            name = "Munnar",
            officialName = "Munnar Hill Station",
            tagline = "Green Heaven of Western Ghats",
            state = "Kerala",
            country = "India",
            region = "Idukki",
            rating = 4.7,
            category = "Hill Station",
            description = "Munnar is a tranquil hill town in Idukki district of Kerala, celebrated for its sprawling tea plantations, misty valleys, waterfalls, and rare Nilgiri Tahr wildlife.",
            estimatedDailyBudget = "₹2,500–₹4,500/day",
            weather = "19°C • Cool & Misty",
            latitude = 10.0889,
            longitude = 77.0595,
            googleSearchQuery = "Munnar Kerala India",
            fallbackImageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/09/Munnar_-_Tea_Plantations.jpg/1280px-Munnar_-_Tea_Plantations.jpg",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_munnar_1",
                    name = "Eravikulam National Park",
                    category = "Wildlife & Nature",
                    rating = 4.7,
                    description = "High-altitude sanctuary protecting the endangered Nilgiri Tahr wild goat, rolling grasslands, and slopes covered in Neelakurinji blooms.",
                    ticketPriceStatus = "₹200 entry (Indian national)",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.1500,
                    longitude = 77.0600,
                    destinationId = "munnar", entryFee = 200
                ),
                AttractionInfo(
                    id = "att_munnar_2",
                    name = "Mattupetty Dam",
                    category = "Scenic Waterway",
                    rating = 4.5,
                    description = "Solid gravity masonry dam surrounded by lush green tea hills and mist, famous for speedboat rides and wild elephant sightings.",
                    ticketPriceStatus = "₹10 entry • Boating extra",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.1062,
                    longitude = 77.1246,
                    destinationId = "munnar", entryFee = 10
                ),
                AttractionInfo(
                    id = "att_munnar_3",
                    name = "Tea Gardens (KDHP)",
                    category = "Tea Plantations",
                    rating = 4.8,
                    description = "Endless rolling green tea estates carpeted across misty hillsides, offering picturesque photo spots, plantation walks, and fresh air.",
                    ticketPriceStatus = "Free entry for roadside views",
                    imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/09/Munnar_-_Tea_Plantations.jpg/1280px-Munnar_-_Tea_Plantations.jpg",
                    latitude = 10.0889,
                    longitude = 77.0595,
                    destinationId = "munnar", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_munnar_4",
                    name = "Top Station",
                    category = "Viewpoint",
                    rating = 4.8,
                    description = "Highest altitude viewpoint in Munnar on the Kerala-Tamil Nadu border providing breathtaking panoramic vistas above blanket clouds.",
                    ticketPriceStatus = "₹25 entry",
                    imageUrl = "https://images.unsplash.com/photo-1589182373726-e4f658ab50f0?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.1240,
                    longitude = 77.2440,
                    destinationId = "munnar", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_munnar_5",
                    name = "Kundala Lake",
                    category = "Boating & Lake",
                    rating = 4.6,
                    description = "Picturesque arched dam reservoir surrounded by eucalyptus trees, known for Kashmiri-style Shikara boat rides and cherry blossom trees.",
                    ticketPriceStatus = "₹150 for Shikara boat",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.1194,
                    longitude = 77.1758,
                    destinationId = "munnar", entryFee = 10
                ),
                AttractionInfo(
                    id = "att_munnar_6",
                    name = "Tea Museum (KDHP)",
                    category = "Heritage & History",
                    rating = 4.6,
                    description = "Century-old tea estate museum showcasing antique tea rollers, heritage photographs, and live demonstrations of artisanal tea processing.",
                    ticketPriceStatus = "₹125 entry",
                    imageUrl = "https://images.unsplash.com/photo-1576092768241-dec231879fc3?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.0910,
                    longitude = 77.0540,
                    destinationId = "munnar", entryFee = 125
                )
            ),
            hotels = listOf(
                HotelInfo(
                    id = "hm1",
                    name = "Blanket Hotel & Spa",
                    rating = 4.8,
                    priceInfo = "Prices vary — check current availability",
                    distance = "Attukad Waterfall view",
                    facilities = listOf("Spa", "Infinity Pool", "Waterfall View"),
                    imageUrl = "https://images.unsplash.com/photo-1566073771259-6a8506099945?q=80&w=600&auto=format&fit=crop"
                ),
                HotelInfo(
                    id = "hm2",
                    name = "Tea County Munnar",
                    rating = 4.5,
                    priceInfo = "Prices vary — check current availability",
                    distance = "Munnar Town center",
                    facilities = listOf("Free Wi-Fi", "Ayurvedic Massage", "Garden"),
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop"
                )
            ),
            transportInfo = TransportInfo(
                railway = "Nearest railway stations are Ernakulam (120 km) and Aluva (110 km).",
                airport = "Cochin International Airport (COK) is 110 km away (approx. 3.5 hour scenic hill drive).",
                bus = "KSRTC buses connect Munnar directly from Kochi, Trivandrum, Madurai and Bengaluru.",
                road = "Scenic mountain highways (NH85) with tea garden vistas on all approaches."
            ),
            localTransport = listOf(LocalTransportOption("Auto", "Short city rides ₹80–₹200."), LocalTransportOption("Cab / Jeep", "Full day Munnar sightseeing cab ₹2,200–₹3,500.")),
            bestTime = listOf(BestTimeInfo("🌤 Peak Season", "September to May", "Chilly morning mist and clear sunny afternoons.")),
            thingsToDo = listOf(ThingToDoInfo("🌿 Nature", "Tea Plantation Trekking", "Walk along winding tea slopes guided by local naturalists."), ThingToDoInfo("🍴 Food", "Kerala Sadya Meal", "Traditional Kerala banana leaf feast with fresh cardamom tea.")),
            localFood = listOf(LocalFoodInfo("Appam with Stew", "Fluffy rice pancakes served with aromatic coconut milk vegetable/chicken stew.", "Local Speciality"), LocalFoodInfo("Kerala Spiced Cardamom Tea", "Freshly brewed tea infused with local green cardamom.", "Local Speciality")),
            safetyInformation = "Drive carefully during monsoon landslides risk. Wildlife warnings apply near national park boundaries.",
            reviews = listOf(ReviewInfo("David P.", 5.0, "Stunning green hill views! The tea museum and Eravikulam park are must visits.", "3 weeks ago"))
        ),

        // 3. KODAIKANAL
        Destination(
            id = "kodaikanal",
            name = "Kodaikanal",
            officialName = "Kodaikanal Hill Station",
            tagline = "Princess of Hill Stations",
            state = "Tamil Nadu",
            country = "India",
            region = "Dindigul",
            rating = 4.4,
            category = "Hill Station",
            description = "Kodaikanal is a serene hill station centered around a star-shaped lake, thick pine forests, cascading waterfalls and granite rock formations.",
            estimatedDailyBudget = "₹1,800–₹3,500/day",
            weather = "17°C • Cool Breeze",
            latitude = 10.2381,
            longitude = 77.4892,
            googleSearchQuery = "Kodaikanal Tamil Nadu India",
            fallbackImageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/57/Kodaikanal_Lake_2.jpg/1280px-Kodaikanal_Lake_2.jpg",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_kodai_1",
                    name = "Kodaikanal Lake",
                    category = "Boating & Leisure",
                    rating = 4.5,
                    description = "Star-shaped artificial lake created in 1863, featuring pedestrian cycling tracks, pony rides, and serene rowboat cruises.",
                    ticketPriceStatus = "Free entry • Boating from ₹100",
                    imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/57/Kodaikanal_Lake_2.jpg/1280px-Kodaikanal_Lake_2.jpg",
                    latitude = 10.2338,
                    longitude = 77.4855,
                    destinationId = "kodaikanal", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_kodai_2",
                    name = "Coaker's Walk",
                    category = "Walkway & Viewpoint",
                    rating = 4.6,
                    description = "One-kilometer paved pedestrian walkway skirting steep mountain slopes, offering breathtaking bird's-eye views of the valley and Dolphin's Nose.",
                    ticketPriceStatus = "₹30 entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.2307,
                    longitude = 77.4947,
                    destinationId = "kodaikanal", entryFee = 30
                ),
                AttractionInfo(
                    id = "att_kodai_3",
                    name = "Bryant Park",
                    category = "Botanical Garden",
                    rating = 4.4,
                    description = "Landscaped botanical park situated next to Kodai Lake, featuring vibrant hybrid flowerbeds, glasshouses, and an annual May horticulture fair.",
                    ticketPriceStatus = "₹30 entry",
                    imageUrl = "https://images.unsplash.com/photo-1585320806297-9794b3e4eeae?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.2319,
                    longitude = 77.4921,
                    destinationId = "kodaikanal", entryFee = 30
                ),
                AttractionInfo(
                    id = "att_kodai_4",
                    name = "Pillar Rocks",
                    category = "Rock Formations",
                    rating = 4.6,
                    description = "Three vertical granite rock pillars towering 122 meters above cloud-shrouded chasms, managed by Tamil Nadu Forest Department.",
                    ticketPriceStatus = "₹10 entry",
                    imageUrl = "https://images.unsplash.com/photo-1589182373726-e4f658ab50f0?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.2078,
                    longitude = 77.4697,
                    destinationId = "kodaikanal", entryFee = 10
                ),
                AttractionInfo(
                    id = "att_kodai_5",
                    name = "Bear Shola Falls",
                    category = "Waterfall",
                    rating = 4.3,
                    description = "Tranquil seasonal forest waterfall surrounded by dense shola woods, historically named because bears visited to drink fresh water.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1432405972618-c60b0225b8f9?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.2450,
                    longitude = 77.4819,
                    destinationId = "kodaikanal", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_kodai_6",
                    name = "Pine Forest",
                    category = "Nature Trail",
                    rating = 4.7,
                    description = "Towering century-old pine timberwoods planted by Mr. Bryant in 1906, offering shady nature walks and cinematic landscape photography.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.2150,
                    longitude = 77.4680,
                    destinationId = "kodaikanal", entryFee = 0
                )
            ),
            hotels = listOf(
                HotelInfo(
                    id = "hk1",
                    name = "The Carlton Kodaikanal",
                    rating = 4.7,
                    priceInfo = "Prices vary — check current availability",
                    distance = "Overlooking Kodai Lake",
                    facilities = listOf("Lakefront", "5 Star", "Boating Access"),
                    imageUrl = "https://images.unsplash.com/photo-1566073771259-6a8506099945?q=80&w=600&auto=format&fit=crop"
                )
            ),
            transportInfo = TransportInfo(
                railway = "Nearest station is Kodai Road (80 km).",
                airport = "Madurai Airport (IXM) is 120 km away.",
                bus = "Direct buses from Chennai, Bengaluru, Madurai and Coimbatore.",
                road = "Scenic mountain ghat road from Batlagundu or Palani."
            ),
            localTransport = listOf(LocalTransportOption("Bicycle rental", "Popular around Kodai lake loop line for ₹100/hr."), LocalTransportOption("Cab", "Local sightseeing tourist taxi package ₹1,800/day.")),
            bestTime = listOf(BestTimeInfo("🌤 Best Season", "September to May", "Pleasant weather with clear lake reflections.")),
            thingsToDo = listOf(ThingToDoInfo("🌿 Nature", "Cycling around Lake", "Rent a bicycle and ride around the 5 km lake circuit.")),
            localFood = listOf(LocalFoodInfo("Kodai Cheese & Butter", "Handcrafted artisanal hill cheese produced by local dairy farms.", "Local Speciality")),
            safetyInformation = "Watch step around steep cliff viewpoints. Beware of monkeys around public parks.",
            reviews = listOf(ReviewInfo("Priya K.", 4.5, "The pine forest walk felt surreal in early morning fog!", "1 month ago"))
        ),

        // 4. GOA
        Destination(
            id = "goa",
            name = "Goa",
            officialName = "State of Goa",
            tagline = "Sun, Sand & Portuguese Heritage",
            state = "Goa",
            country = "India",
            region = "Konkan Coast",
            rating = 4.8,
            category = "Beach & Coastline",
            description = "Goa is India's coastal paradise, famous for pristine sandy beaches, Portuguese architecture, vibrant nightlife, spice plantations, and seafood cuisine.",
            estimatedDailyBudget = "₹3,000–₹7,000/day",
            weather = "28°C • Warm & Tropical",
            latitude = 15.2993,
            longitude = 74.1240,
            googleSearchQuery = "Goa India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_goa_1",
                    name = "Baga Beach",
                    category = "Beach & Water Sports",
                    rating = 4.6,
                    description = "North Goa's most energetic beach, renowned for thrilling watersports including parasailing and jet skiing, beach shacks, and vibrant nightlife.",
                    ticketPriceStatus = "Free entry • Watersports variable",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 15.5553,
                    longitude = 73.7517,
                    destinationId = "goa", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_goa_2",
                    name = "Calangute Beach",
                    category = "Beach & Leisure",
                    rating = 4.5,
                    description = "Known as the 'Queen of Beaches', stretching across a vast golden-sand shoreline filled with sunbeds, seafood eateries, and souvenir shops.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?q=80&w=600&auto=format&fit=crop",
                    latitude = 15.5442,
                    longitude = 73.7553,
                    destinationId = "goa", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_goa_3",
                    name = "Fort Aguada",
                    category = "Heritage Monument",
                    rating = 4.6,
                    description = "Well-preserved 17th-century Portuguese coastal fortress and lighthouse offering commanding panoramic views of Sinquerim Beach and the Arabian Sea.",
                    ticketPriceStatus = "₹50 entry",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 15.4920,
                    longitude = 73.7737,
                    destinationId = "goa", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_goa_4",
                    name = "Basilica of Bom Jesus",
                    category = "UNESCO Heritage",
                    rating = 4.8,
                    description = "World Heritage baroque church in Old Goa completed in 1605, enshrining the sacred mortal remains of Saint Francis Xavier.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 15.5008,
                    longitude = 73.9116,
                    destinationId = "goa", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_goa_5",
                    name = "Anjuna Beach",
                    category = "Beach & Flea Market",
                    rating = 4.5,
                    description = "Famous rocky cove beach known for scenic sunset cliffs, beachfront cafes, and the legendary Wednesday flea market selling crafts and apparel.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 15.5733,
                    longitude = 73.7410,
                    destinationId = "goa", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_goa_6",
                    name = "Dudhsagar Waterfalls",
                    category = "Nature Adventure",
                    rating = 4.8,
                    description = "Magnificent four-tiered waterfall on the Mandovi River tumbling down 310 meters amidst the lush Western Ghats forest in Bhagwan Mahaveer Sanctuary.",
                    ticketPriceStatus = "₹100 entry • Jeep safari extra",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 15.3144,
                    longitude = 74.3144,
                    destinationId = "goa", entryFee = 100
                )
            ),
            hotels = listOf(
                HotelInfo(
                    id = "hg1",
                    name = "Taj Exotica Resort & Spa Goa",
                    rating = 4.8,
                    priceInfo = "Prices vary — check current availability",
                    distance = "Benaulim Beach Front",
                    facilities = listOf("Private Beach", "Pool", "Spa"),
                    imageUrl = "https://images.unsplash.com/photo-1566073771259-6a8506099945?q=80&w=600&auto=format&fit=crop"
                )
            ),
            transportInfo = TransportInfo(
                railway = "Major railway stations are Madgaon (MAO) and Thivim (THVM).",
                airport = "Dabolim Airport (GOI) and Manohar International Airport Mopa (GOX).",
                bus = "KSRTC, Kadamba and private sleeper buses run from Mumbai, Pune, Bengaluru.",
                road = "Coastal highway scenic routes (NH66)."
            ),
            localTransport = listOf(LocalTransportOption("Scooter / Bike Rental", "Most popular choice, ₹350–₹600 per day."), LocalTransportOption("Goa Miles Taxi", "App-based and prepaid taxi counters at airport/stations.")),
            bestTime = listOf(BestTimeInfo("☀️ Peak Beach Season", "November to February", "Clear blue skies, dry weather and sea festivities.")),
            thingsToDo = listOf(ThingToDoInfo("🏄 Adventure", "Water Sports", "Try parasailing, jet skiing, and banana boat rides at Calangute."), ThingToDoInfo("🍴 Food", "Sunset Beach Shack Dining", "Enjoy fresh grilled red snapper with local Goan feni.")),
            localFood = listOf(LocalFoodInfo("Goan Fish Curry Rice", "Tangy and spicy coconut curry dish infused with Kokum and fresh catch.", "Local Speciality"), LocalFoodInfo("Bebinca", "Traditional multi-layered Goan coconut milk dessert cake.", "Local Speciality")),
            safetyInformation = "Follow beach safety flags and lifesaver guidelines before swimming in ocean currents.",
            reviews = listOf(ReviewInfo("Carlos R.", 5.0, "Unmatched sunset views at Anjuna and historic charm in Panjim Fontainhas!", "2 weeks ago"))
        ),

        // 5. JAIPUR
        Destination(
            id = "jaipur",
            name = "Jaipur",
            officialName = "Pink City",
            tagline = "The Royal Pink City",
            state = "Rajasthan",
            country = "India",
            region = "Marwar",
            rating = 4.6,
            category = "Heritage Architecture",
            description = "Jaipur is the royal capital of Rajasthan, famous for its terracotta-pink fortresses, grand palaces like Hawa Mahal and Amber Fort, vibrant bazaars, and rich Rajput legacy.",
            estimatedDailyBudget = "₹2,500–₹5,500/day",
            weather = "26°C • Sunny",
            latitude = 26.9124,
            longitude = 75.7873,
            googleSearchQuery = "Jaipur Rajasthan India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1477587458883-47145ed94245?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_jaipur_1",
                    name = "Hawa Mahal",
                    category = "Palace of Winds",
                    rating = 4.7,
                    description = "Iconic five-story red and pink sandstone honeycomb facade constructed in 1799 with 953 ornately carved jharokha windows.",
                    ticketPriceStatus = "₹50 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1599661046827-dacff0c0f09a?w=800&q=80",
                    latitude = 26.9239,
                    longitude = 75.8267,
                    destinationId = "jaipur", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_jaipur_2",
                    name = "Amber Fort",
                    category = "Hill Citadel",
                    rating = 4.8,
                    description = "Grand Rajput fortress overlooking Maota Lake, famous for artistic Hindu elements, grand ramparts, cobbled paths, and the glittering Sheesh Mahal.",
                    ticketPriceStatus = "₹100 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1524492412937-b28074a5d7da?w=800&q=80",
                    latitude = 26.9855,
                    longitude = 75.8513,
                    destinationId = "jaipur", entryFee = 100
                ),
                AttractionInfo(
                    id = "att_jaipur_3",
                    name = "City Palace",
                    category = "Royal Residence",
                    rating = 4.6,
                    description = "Majestic royal residence complex in Old Jaipur blending Rajput, Mughal, and European architecture, housing museum courtyards and Chandra Mahal.",
                    ticketPriceStatus = "₹200 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 26.9258,
                    longitude = 75.8237,
                    destinationId = "jaipur", entryFee = 200
                ),
                AttractionInfo(
                    id = "att_jaipur_4",
                    name = "Jantar Mantar",
                    category = "UNESCO Observatory",
                    rating = 4.6,
                    description = "World's largest stone astronomical observatory built by Maharaja Sawai Jai Singh II, featuring 19 architectural astronomy instruments.",
                    ticketPriceStatus = "₹50 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 26.9248,
                    longitude = 75.8246,
                    destinationId = "jaipur", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_jaipur_5",
                    name = "Jal Mahal",
                    category = "Water Palace",
                    rating = 4.5,
                    description = "Picturesque palace situated in the center of Man Sagar Lake, showcasing Rajput architecture surrounded by the Aravalli hills.",
                    ticketPriceStatus = "Viewed from promenade",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 26.9535,
                    longitude = 75.8462,
                    destinationId = "jaipur", entryFee = 0
                )
            ),
            hotels = listOf(
                HotelInfo(
                    id = "hj1",
                    name = "Rambagh Palace Jaipur",
                    rating = 4.9,
                    priceInfo = "Prices vary — check current availability",
                    distance = "Former Royal Residence",
                    facilities = listOf("5 Star Heritage", "Pool", "Royal Gardens"),
                    imageUrl = "https://images.unsplash.com/photo-1566073771259-6a8506099945?q=80&w=600&auto=format&fit=crop"
                )
            ),
            transportInfo = TransportInfo(
                railway = "Jaipur Junction (JP) connects directly to Delhi, Mumbai, Kolkata, Ahmedabad.",
                airport = "Jaipur International Airport (JAI) located in Sanganer (13 km).",
                bus = "RSRTC buses run frequently from Delhi ISBT Kashmere Gate.",
                road = "Delhi-Jaipur Expressway (NH48) approx 4-5 hours."
            ),
            localTransport = listOf(LocalTransportOption("E-Rickshaw / Auto", "Convenient for narrow Pink City market streets."), LocalTransportOption("Jaipur Metro", "Connects Mansarovar to Badi Chaupar near Hawa Mahal.")),
            bestTime = listOf(BestTimeInfo("🏰 Royal Season", "October to March", "Pleasant weather ideal for exploring forts without summer heat.")),
            thingsToDo = listOf(ThingToDoInfo("🛍 Shopping", "Bapu Bazaar Handicrafts", "Shop for traditional Jaipuri quilts, Mojari shoes, and silver jewelry.")),
            localFood = listOf(LocalFoodInfo("Dal Baati Churma", "Authentic Rajasthani baked wheat ball served with lentils and pure ghee churma.", "Local Speciality"), LocalFoodInfo("Pyaaz Kachori", "Crispy deep-fried pastry stuffed with spicy onion filling.", "Local Speciality")),
            safetyInformation = "Keep belongings safe in crowded bazaar corridors. Confirm auto rates before starting rides.",
            reviews = listOf(ReviewInfo("Vikram S.", 5.0, "Amber fort light show at dusk is unforgettable!", "2 weeks ago"))
        ),

        // 6. MANALI
        Destination(
            id = "manali",
            name = "Manali",
            officialName = "Manali Himachal",
            tagline = "Valley of the Gods",
            state = "Himachal Pradesh",
            country = "India",
            region = "Kullu Valley",
            rating = 4.6,
            category = "Mountains & Snow",
            description = "Manali is a high-altitude Himalayan resort town known for snow sports in Solang Valley, Rohtang Pass views, old cedar wood temples, and pine valley treks.",
            estimatedDailyBudget = "₹2,500–₹5,000/day",
            weather = "12°C • Cool & Refreshing",
            latitude = 32.2432,
            longitude = 77.1892,
            googleSearchQuery = "Manali Himachal Pradesh India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1626621341517-bbf3d9990a23?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_manali_1",
                    name = "Hadimba Devi Temple",
                    category = "Heritage & Pagoda",
                    rating = 4.7,
                    description = "1553 four-tiered wooden pagoda temple surrounded by towering deodar pine forests in Dhungri Park, dedicated to Hadimba Devi.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1584551246679-0daf3d275d0f?w=800&q=80",
                    latitude = 32.2483,
                    longitude = 77.1805,
                    destinationId = "manali", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_manali_2",
                    name = "Solang Valley",
                    category = "Adventure & Snow",
                    rating = 4.7,
                    description = "Spectacular adventure valley between Manali and Kothi, popular for paragliding, zorbing, snow motorbikes, and winter skiing slopes.",
                    ticketPriceStatus = "Free entry • Activities separate",
                    imageUrl = "https://images.unsplash.com/photo-1605649487212-47bdab064df7?w=800&q=80",
                    latitude = 32.3166,
                    longitude = 77.1578,
                    destinationId = "manali", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_manali_3",
                    name = "Old Manali",
                    category = "Culture & Cafes",
                    rating = 4.5,
                    description = "Quiet Bohemian village with traditional Himachali stone-and-wood houses, apple orchards, indie cafes, and vibrant live music scenes.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 32.2536,
                    longitude = 77.1818,
                    destinationId = "manali", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_manali_4",
                    name = "Manu Temple",
                    category = "Sacred Shrine",
                    rating = 4.5,
                    description = "Historical stone pagoda shrine dedicated to sage Manu, considered the creator of human race, offering serene views over Beas river.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 32.2589,
                    longitude = 77.1811,
                    destinationId = "manali", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_manali_5",
                    name = "Vashisht Hot Springs",
                    category = "Thermal Baths",
                    rating = 4.4,
                    description = "Natural sulfur hot mineral water springs with dedicated traditional stone bathing pools believed to possess curative medicinal properties.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1589182373726-e4f658ab50f0?q=80&w=600&auto=format&fit=crop",
                    latitude = 32.2612,
                    longitude = 77.1901,
                    destinationId = "manali", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_manali_6",
                    name = "Rohtang Pass",
                    category = "High Mountain Pass",
                    rating = 4.8,
                    description = "Epic mountain pass at 3,978 meters elevation on the Pir Panjal Range, offering snow activities and connecting Kullu with Lahaul Valley.",
                    ticketPriceStatus = "NGT Permit required",
                    imageUrl = "https://images.unsplash.com/photo-1626621341517-bbf3d9990a23?w=800&q=80",
                    latitude = 32.3716,
                    longitude = 77.2466,
                    destinationId = "manali", entryFee = 550
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Chandigarh (310 km)",
                airport = "Kullu Bhuntar Airport (50 km)",
                bus = "Frequent Volvo buses from Delhi & Chandigarh",
                road = "NH21 scenic Beas river drive"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Check Rohtang pass permits in advance during peak snow season.",
            reviews = listOf()
        ),

        // 7. COORG
        Destination(
            id = "coorg",
            name = "Coorg",
            officialName = "Kodagu",
            tagline = "Scotland of India",
            state = "Karnataka",
            country = "India",
            region = "Western Ghats",
            rating = 4.4,
            category = "Coffee Hills",
            description = "Coorg is famous for lush coffee plantations, misty green hills, Abbey Falls, elephant camps, and authentic Kodava culture.",
            estimatedDailyBudget = "₹2,000–₹4,000/day",
            weather = "20°C • Mild",
            latitude = 12.4244,
            longitude = 75.7382,
            googleSearchQuery = "Coorg Karnataka India",
            fallbackImageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f6/ABBEY_FALLS_%2CCOORG_%2CKARNATAKA.jpg/1280px-ABBEY_FALLS_%2CCOORG_%2CKARNATAKA.jpg",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_coorg_1",
                    name = "Abbey Falls",
                    category = "Waterfall & Nature",
                    rating = 4.6,
                    description = "Cascading waterfall roaring into the Kaveri river canyon amidst aromatic private coffee estates and spice groves, viewed from a suspension bridge.",
                    ticketPriceStatus = "₹15 entry",
                    imageUrl = "https://images.unsplash.com/photo-1432405972618-c60b0225b8f9?w=800&q=80",
                    latitude = 12.4519,
                    longitude = 75.7196,
                    destinationId = "coorg", entryFee = 15
                ),
                AttractionInfo(
                    id = "att_coorg_2",
                    name = "Raja's Seat",
                    category = "Sunset Viewpoint",
                    rating = 4.5,
                    description = "Historic terraced garden and brick arch structure in Madikeri where the Kodagu kings enjoyed golden hour sunsets over rolling valleys.",
                    ticketPriceStatus = "₹10 entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800&q=80",
                    latitude = 12.4208,
                    longitude = 75.7369,
                    destinationId = "coorg", entryFee = 10
                ),
                AttractionInfo(
                    id = "att_coorg_3",
                    name = "Dubare Elephant Camp",
                    category = "Wildlife Eco-Camp",
                    rating = 4.5,
                    description = "Elephant training camp on the riverbank of the Cauvery, offering river boat crossing, elephant grooming, feeding, and still-water river rafting.",
                    ticketPriceStatus = "₹100 entry • Raft ₹30",
                    imageUrl = "https://images.unsplash.com/photo-1557050543-4d5f4e07ef46?w=800&q=80",
                    latitude = 12.3686,
                    longitude = 75.9056,
                    destinationId = "coorg", entryFee = 100
                ),
                AttractionInfo(
                    id = "att_coorg_4",
                    name = "Mandalpatti Peak",
                    category = "Jeep Safari & Trek",
                    rating = 4.7,
                    description = "Spectacular hilltop ridge in Pushpagiri forest reached by an exhilarating 4x4 jeep ride over rugged mountain trails, offering panoramic fog vistas.",
                    ticketPriceStatus = "₹25 entry • Jeep extra",
                    imageUrl = "https://images.unsplash.com/photo-1589182373726-e4f658ab50f0?q=80&w=600&auto=format&fit=crop",
                    latitude = 12.5152,
                    longitude = 75.7028,
                    destinationId = "coorg", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_coorg_5",
                    name = "Coffee Plantations",
                    category = "Plantation Walk",
                    rating = 4.6,
                    description = "Lush shaded plantations of Arabica and Robusta coffee intercropped with pepper, cardamom, and citrus, offering estate walks and fresh brewing.",
                    ticketPriceStatus = "₹100–₹250 guided tour",
                    imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f6/ABBEY_FALLS_%2CCOORG_%2CKARNATAKA.jpg/1280px-ABBEY_FALLS_%2CCOORG_%2CKARNATAKA.jpg",
                    latitude = 12.4244,
                    longitude = 75.7382,
                    destinationId = "coorg", entryFee = 100
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Mysuru (120 km)",
                airport = "Kannur Airport (90 km) / Mysuru (120 km)",
                bus = "Buses from Bengaluru & Mysuru",
                road = "SH88 highway drive"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Drive cautiously on forest curves, especially during heavy monsoon rains.",
            reviews = listOf()
        ),

        // 8. ALLEPPEY
        Destination(
            id = "alleppey",
            name = "Alleppey",
            officialName = "Alappuzha",
            tagline = "Venice of the East",
            state = "Kerala",
            country = "India",
            region = "Backwaters",
            rating = 4.7,
            category = "Backwaters",
            description = "Alleppey is famous for serene palm-fringed backwater canals, traditional houseboat cruises, Punnamada Lake, and paddy field vistas.",
            estimatedDailyBudget = "₹2,500–₹6,000/day",
            weather = "27°C • Humid Tropical",
            latitude = 9.4981,
            longitude = 76.3388,
            googleSearchQuery = "Alleppey Kerala India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1602216056096-3b40cc0c9944?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_alleppey_1",
                    name = "Kerala Backwaters",
                    category = "Waterways & Nature",
                    rating = 4.9,
                    description = "World-famous tranquil network of interconnected lagoons, rivers, and palm-shaded canals weaving through picturesque rural villages and paddy fields.",
                    ticketPriceStatus = "Free views • Boat cruise varies",
                    imageUrl = "https://images.unsplash.com/photo-1602216056096-3b40cc0c9944?q=80&w=1200&auto=format&fit=crop",
                    latitude = 9.4981,
                    longitude = 76.3388,
                    destinationId = "alleppey", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_alleppey_2",
                    name = "Houseboat Experience",
                    category = "Cruise Experience",
                    rating = 4.8,
                    description = "Authentic converted Kettuvallam houseboats handcrafted with coir and anjili wood, offering day and overnight cruises with freshly prepared Kerala sadya.",
                    ticketPriceStatus = "Day cruises from ₹6,000",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.5010,
                    longitude = 76.3500,
                    destinationId = "alleppey", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_alleppey_3",
                    name = "Alappuzha Beach",
                    category = "Beach & Heritage",
                    rating = 4.4,
                    description = "Expansive sandy beach with a historic 150-year-old sea pier extending into the Arabian Sea, an iconic candy-striped lighthouse, and sea breezes.",
                    ticketPriceStatus = "Free entry • Lighthouse ₹20",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.4912,
                    longitude = 76.3177,
                    destinationId = "alleppey", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_alleppey_4",
                    name = "Marari Beach",
                    category = "Pristine Beach",
                    rating = 4.7,
                    description = "Quiet, untouched white-sand beach lined with coconut palms in Mararikulam fishing village, ideal for peaceful strolls and swimming.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.5982,
                    longitude = 76.2974,
                    destinationId = "alleppey", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_alleppey_5",
                    name = "Vembanad Lake",
                    category = "Scenic Lake",
                    rating = 4.7,
                    description = "Longest lake in India and the heart of Kerala backwater tourism, famed for the annual Nehru Trophy boat race and migrating waterfowl.",
                    ticketPriceStatus = "Public ferry from ₹15",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.5833,
                    longitude = 76.4167,
                    destinationId = "alleppey", entryFee = 0
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Alappuzha Railway Station (ALLP)",
                airport = "Cochin International Airport (85 km)",
                bus = "Direct buses from Kochi and Trivandrum",
                road = "AC Canal roads"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Only hire licensed houseboat operators with valid safety jackets.",
            reviews = listOf()
        ),

        // 9. DARJEELING
        Destination(
            id = "darjeeling",
            name = "Darjeeling",
            officialName = "Queen of the Hills",
            tagline = "Queen of the Hills",
            state = "West Bengal",
            country = "India",
            region = "Himalayas",
            rating = 4.5,
            category = "Hill Station",
            description = "Darjeeling is world-renowned for its aromatic tea gardens, views of Kanchenjunga peak, Toy Train heritage railway, and vibrant Buddhist monasteries.",
            estimatedDailyBudget = "₹2,000–₹4,500/day",
            weather = "14°C • Cool",
            latitude = 27.0410,
            longitude = 88.2663,
            googleSearchQuery = "Darjeeling West Bengal India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_darj_1",
                    name = "Tiger Hill",
                    category = "Sunrise & Mountain View",
                    rating = 4.8,
                    description = "Celebrated mountain peak situated at 2,590 meters offering dazzling sunrise views illuminating Mount Kanchenjunga and Mount Everest.",
                    ticketPriceStatus = "₹50 entry",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=1200&auto=format&fit=crop",
                    latitude = 27.0089,
                    longitude = 88.2831,
                    destinationId = "darjeeling", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_darj_2",
                    name = "Batasia Loop",
                    category = "Heritage Railway",
                    rating = 4.7,
                    description = "Remarkable 360-degree spiral railway loop engineered for the toy train, surrounded by manicured floral gardens and Gorkha War Memorial.",
                    ticketPriceStatus = "₹20 entry",
                    imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.0167,
                    longitude = 88.2467,
                    destinationId = "darjeeling", entryFee = 20
                ),
                AttractionInfo(
                    id = "att_darj_3",
                    name = "Darjeeling Himalayan Railway",
                    category = "UNESCO Toy Train",
                    rating = 4.8,
                    description = "Historic narrow-gauge heritage mountain railway operating since 1881 between New Jalpaiguri and Darjeeling.",
                    ticketPriceStatus = "Joy ride ₹1,000–₹1,500",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.0433,
                    longitude = 88.2636,
                    destinationId = "darjeeling", entryFee = 1000
                ),
                AttractionInfo(
                    id = "att_darj_4",
                    name = "Happy Valley Tea Estate",
                    category = "Tea Estate & Factory",
                    rating = 4.6,
                    description = "Darjeeling's second-oldest tea garden founded in 1854, offering guided walking tours of tea slopes and fresh aromatic tasting.",
                    ticketPriceStatus = "₹100 factory tour",
                    imageUrl = "https://images.unsplash.com/photo-1576092768241-dec231879fc3?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.0520,
                    longitude = 88.2610,
                    destinationId = "darjeeling", entryFee = 100
                ),
                AttractionInfo(
                    id = "att_darj_5",
                    name = "Peace Pagoda & Japanese Temple",
                    category = "Spiritual Landmark",
                    rating = 4.6,
                    description = "Serene Buddhist monument built under the guidance of Nichidatsu Fuji, depicting four avatars of Buddha with views of town.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1589182373726-e4f658ab50f0?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.0306,
                    longitude = 88.2583,
                    destinationId = "darjeeling", entryFee = 0
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "New Jalpaiguri (NJP 70 km)",
                airport = "Bagdogra Airport (IXB 75 km)",
                bus = "Shared Jeeps and buses from Siliguri",
                road = "Hill Cart Road"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Early morning trip to Tiger Hill requires warm layers.",
            reviews = listOf()
        ),

        // 10. WAYANAD
        Destination(
            id = "wayanad",
            name = "Wayanad",
            officialName = "Green Paradise",
            tagline = "Green Paradise of Kerala",
            state = "Kerala",
            country = "India",
            region = "Western Ghats",
            rating = 4.5,
            category = "Nature & Wildlife",
            description = "Wayanad features prehistoric Edakkal Caves, spice plantations, Banasura Sagar Dam, and wild elephant sanctuaries.",
            estimatedDailyBudget = "₹2,000–₹4,000/day",
            weather = "21°C • Refreshing",
            latitude = 11.6854,
            longitude = 76.1320,
            googleSearchQuery = "Wayanad Kerala India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1593693397690-362cb9666fc2?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_wayanad_1",
                    name = "Banasura Sagar Dam",
                    category = "Engineering & Boating",
                    rating = 4.7,
                    description = "Largest earthen dam in India and second largest in Asia, impounding the Karamanathodu tributary with scenic islands and speedboating.",
                    ticketPriceStatus = "₹40 entry • Speedboat ₹450",
                    imageUrl = "https://images.unsplash.com/photo-1593693397690-362cb9666fc2?q=80&w=1200&auto=format&fit=crop",
                    latitude = 11.6692,
                    longitude = 75.9572,
                    destinationId = "wayanad", entryFee = 40
                ),
                AttractionInfo(
                    id = "att_wayanad_2",
                    name = "Edakkal Caves",
                    category = "Archaeology & Trek",
                    rating = 4.6,
                    description = "Two natural rock-split caves situated at 1,200m on Ambukuthi Mala, showcasing prehistoric petroglyphs and Stone Age pictorial engravings.",
                    ticketPriceStatus = "₹50 entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.6247,
                    longitude = 76.2344,
                    destinationId = "wayanad", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_wayanad_3",
                    name = "Chembra Peak",
                    category = "Trekking & Mountain",
                    rating = 4.7,
                    description = "Highest peak in the Wayanad hills standing at 2,100 meters, famous for a perennial heart-shaped mountain lake near its summit.",
                    ticketPriceStatus = "Trekking permit ₹750/group",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.5122,
                    longitude = 76.0886,
                    destinationId = "wayanad", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_wayanad_4",
                    name = "Pookode Lake",
                    category = "Freshwater Lake",
                    rating = 4.4,
                    description = "Idyllic natural freshwater lake nestled among evergreen forests, featuring pedal boating, freshwater aquarium, and a spice shop.",
                    ticketPriceStatus = "₹30 entry • Boating extra",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.5414,
                    longitude = 76.0289,
                    destinationId = "wayanad", entryFee = 30
                ),
                AttractionInfo(
                    id = "att_wayanad_5",
                    name = "Soochipara Falls",
                    category = "Waterfall",
                    rating = 4.5,
                    description = "Three-tiered Sentinel Rock waterfall falling into a large pool surrounded by dense deciduous and evergreen forests in Vellarimala.",
                    ticketPriceStatus = "₹80 entry",
                    imageUrl = "https://images.unsplash.com/photo-1432405972618-c60b0225b8f9?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.5133,
                    longitude = 76.1625,
                    destinationId = "wayanad", entryFee = 80
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Kozhikode (110 km)",
                airport = "Calicut International Airport (100 km)",
                bus = "Buses from Kozhikode, Mysuru & Bengaluru",
                road = "Thamarassery Ghat Pass"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Avoid night driving through forest corridors.",
            reviews = listOf()
        ),

        // 11. PONDICHERRY
        Destination(
            id = "pondicherry",
            name = "Pondicherry",
            officialName = "Puducherry",
            tagline = "French Riviera of the East",
            state = "Puducherry",
            country = "India",
            region = "Coromandel Coast",
            rating = 4.5,
            category = "Coastal & Heritage",
            description = "Pondicherry is famous for mustard-yellow French Quarter villas, promenade beach walks, Sri Aurobindo Ashram, and experimental city Auroville.",
            estimatedDailyBudget = "₹2,000–₹4,500/day",
            weather = "28°C • Coastal Breeze",
            latitude = 11.9416,
            longitude = 79.8083,
            googleSearchQuery = "Pondicherry Puducherry India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_pondy_1",
                    name = "Promenade Beach",
                    category = "Rock Beach & Promenade",
                    rating = 4.6,
                    description = "1.5-kilometer beachfront boulevard facing the Bay of Bengal, pedestrianized during evening hours for scenic walks past French villas.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=1200&auto=format&fit=crop",
                    latitude = 11.9338,
                    longitude = 79.8358,
                    destinationId = "pondicherry", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_pondy_2",
                    name = "Auroville & Matrimandir",
                    category = "Experimental Township",
                    rating = 4.7,
                    description = "Universal township founded by Mirra Alfassa ('The Mother'), featuring the iconic golden dome Matrimandir dedicated to human unity.",
                    ticketPriceStatus = "Free entry • Prior booking for inner chamber",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 12.0070,
                    longitude = 79.8106,
                    destinationId = "pondicherry", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_pondy_3",
                    name = "Sri Aurobindo Ashram",
                    category = "Spiritual Retreat",
                    rating = 4.6,
                    description = "Peaceful spiritual community founded in 1926 by Sri Aurobindo, centered around a flower-decked marble samadhi courtyard.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.9366,
                    longitude = 79.8336,
                    destinationId = "pondicherry", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_pondy_4",
                    name = "White Town (French Quarter)",
                    category = "Heritage Quarter",
                    rating = 4.7,
                    description = "Picturesque colonial residential neighborhood famous for mustard-yellow facades, bougainvillea gates, boutique bakeries, and art galleries.",
                    ticketPriceStatus = "Free walk",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.9320,
                    longitude = 79.8320,
                    destinationId = "pondicherry", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_pondy_5",
                    name = "Paradise Beach",
                    category = "Secluded Beach",
                    rating = 4.5,
                    description = "Golden sand peninsula beach accessed via a scenic ferry boat ride across the Chunnambar backwaters.",
                    ticketPriceStatus = "₹30 entry • Ferry ₹350",
                    imageUrl = "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?q=80&w=600&auto=format&fit=crop",
                    latitude = 11.8767,
                    longitude = 79.8175,
                    destinationId = "pondicherry", entryFee = 30
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Puducherry Station (PDY)",
                airport = "Chennai Airport (135 km)",
                bus = "Frequent buses from Chennai ECR",
                road = "East Coast Road drive"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Rent bicycles or scooters to easily navigate White Town lanes.",
            reviews = listOf()
        ),

        // 12. AGRA
        Destination(
            id = "agra",
            name = "Agra",
            officialName = "City of Taj",
            tagline = "City of the Taj Mahal",
            state = "Uttar Pradesh",
            country = "India",
            region = "Braj",
            rating = 4.8,
            category = "World Wonder Heritage",
            description = "Agra is home to the world-famous Taj Mahal, Agra Fort, and Fatehpur Sikri, standing as testament to Mughal architectural magnificence.",
            estimatedDailyBudget = "₹2,000–₹5,000/day",
            weather = "25°C • Sunny",
            latitude = 27.1767,
            longitude = 78.0081,
            googleSearchQuery = "Agra Uttar Pradesh India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1564507592333-c60657eea523?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_agra_1",
                    name = "Taj Mahal",
                    category = "World Wonder",
                    rating = 4.9,
                    description = "World-renowned ivory-white marble mausoleum on the south bank of Yamuna River, commissioned in 1631 by Mughal Emperor Shah Jahan.",
                    ticketPriceStatus = "₹50 entry (Indian) • ₹1,100 (Foreign)",
                    imageUrl = "https://images.unsplash.com/photo-1564507592333-c60657eea523?q=80&w=1200&auto=format&fit=crop",
                    latitude = 27.1751,
                    longitude = 78.0421,
                    destinationId = "agra", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_agra_2",
                    name = "Agra Fort",
                    category = "Mughal Citadel",
                    rating = 4.7,
                    description = "Massive red sandstone fortress and UNESCO World Heritage site that served as the primary imperial residence of Mughal emperors until 1638.",
                    ticketPriceStatus = "₹50 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1524492412937-b28074a5d7da?w=800&q=80",
                    latitude = 27.1795,
                    longitude = 78.0211,
                    destinationId = "agra", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_agra_3",
                    name = "Fatehpur Sikri",
                    category = "UNESCO City",
                    rating = 4.7,
                    description = "Preserved 16th-century Mughal capital city founded by Emperor Akbar, featuring Buland Darwaza, Jama Masjid, and Panch Mahal.",
                    ticketPriceStatus = "₹50 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.0945,
                    longitude = 77.6679,
                    destinationId = "agra", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_agra_4",
                    name = "Mehtab Bagh",
                    category = "Charbagh Garden",
                    rating = 4.5,
                    description = "Mughal charbagh garden complex on the opposite bank of Yamuna river, aligned perfectly with the Taj Mahal for sunset reflections.",
                    ticketPriceStatus = "₹25 entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.1798,
                    longitude = 78.0440,
                    destinationId = "agra", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_agra_5",
                    name = "Tomb of I'timad-ud-Daulah",
                    category = "Baby Taj",
                    rating = 4.5,
                    description = "Exquisite white marble Mughal tomb commissioned by Nur Jahan, often described as the 'jewel box' precursor to the Taj Mahal.",
                    ticketPriceStatus = "₹30 entry",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 27.1929,
                    longitude = 78.0311,
                    destinationId = "agra", entryFee = 30
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Agra Cantt (AGC)",
                airport = "Delhi IGI Airport (200 km)",
                bus = "Superfast Express trains & Yamuna Expressway buses",
                road = "Yamuna Expressway (2.5 hrs from Delhi)"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Purchase Taj Mahal tickets online to skip monument queues.",
            reviews = listOf()
        ),

        // 13. DELHI
        Destination(
            id = "delhi",
            name = "Delhi",
            officialName = "National Capital Territory of Delhi",
            tagline = "Heart of India",
            state = "Delhi",
            country = "India",
            region = "North India",
            rating = 4.6,
            category = "Metropolis & Heritage",
            description = "Delhi seamlessly blends millennia of history with modern sprawl, featuring the Red Fort, Qutub Minar, India Gate, and iconic street food bazaars.",
            estimatedDailyBudget = "₹2,500–₹6,000/day",
            weather = "24°C • Pleasant",
            latitude = 28.6139,
            longitude = 77.2090,
            googleSearchQuery = "Delhi India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1587474260584-136574528ed5?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_delhi_1",
                    name = "India Gate",
                    category = "War Memorial",
                    rating = 4.7,
                    description = "42-meter triumphal arch war memorial designed by Edwin Lutyens along Kartavya Path, dedicated to 84,000 soldiers of the British Indian Army.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1587474260584-136574528ed5?q=80&w=1200&auto=format&fit=crop",
                    latitude = 28.6129,
                    longitude = 77.2295,
                    destinationId = "delhi", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_delhi_2",
                    name = "Qutub Minar",
                    category = "UNESCO Minaret",
                    rating = 4.7,
                    description = "72.5-meter fluted red sandstone victory tower built in 1192, featuring Arabic inscriptions and the rust-resistant 4th-century Iron Pillar of Delhi.",
                    ticketPriceStatus = "₹40 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 28.5244,
                    longitude = 77.1855,
                    destinationId = "delhi", entryFee = 40
                ),
                AttractionInfo(
                    id = "att_delhi_3",
                    name = "Red Fort",
                    category = "Mughal Fortress",
                    rating = 4.6,
                    description = "Historic red sandstone fortress complex constructed in 1639 by Shah Jahan as the palace of Shahjahanabad, venue of Independence Day flag hoisting.",
                    ticketPriceStatus = "₹50 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1524492412937-b28074a5d7da?w=800&q=80",
                    latitude = 28.6562,
                    longitude = 77.2410,
                    destinationId = "delhi", entryFee = 50
                ),
                AttractionInfo(
                    id = "att_delhi_4",
                    name = "Humayun's Tomb",
                    category = "Mughal Garden Tomb",
                    rating = 4.7,
                    description = "First substantial example of Mughal garden tomb architecture in India, built in 1570, serving as the direct inspiration for the Taj Mahal.",
                    ticketPriceStatus = "₹40 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 28.5933,
                    longitude = 77.2507,
                    destinationId = "delhi", entryFee = 40
                ),
                AttractionInfo(
                    id = "att_delhi_5",
                    name = "Lotus Temple",
                    category = "Bahai House of Worship",
                    rating = 4.6,
                    description = "Architectural marvel constructed of 27 free-standing marble petals forming a lotus blossom, open to all people irrespective of religion.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 28.5535,
                    longitude = 77.2588,
                    destinationId = "delhi", entryFee = 0
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "New Delhi (NDLS), Old Delhi (DLI), Hazrat Nizamuddin",
                airport = "Indira Gandhi International Airport (DEL)",
                bus = "Interstate Bus Terminals (ISBT)",
                road = "Delhi Metro world-class network"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Use Delhi Metro for fast transit across city hubs.",
            reviews = listOf()
        ),

        // 14. MUMBAI
        Destination(
            id = "mumbai",
            name = "Mumbai",
            officialName = "Bombay",
            tagline = "City of Dreams",
            state = "Maharashtra",
            country = "India",
            region = "Konkan Coast",
            rating = 4.7,
            category = "Metropolis & Seafront",
            description = "Mumbai is India's financial and entertainment capital, famous for Gateway of India, Marine Drive Queen's Necklace, Bollywood studios, and street food.",
            estimatedDailyBudget = "₹3,000–₹8,000/day",
            weather = "29°C • Tropical",
            latitude = 19.0760,
            longitude = 72.8777,
            googleSearchQuery = "Mumbai Maharashtra India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1567157577867-05ccb1388e66?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_mumbai_1",
                    name = "Gateway of India",
                    category = "Colonial Monument",
                    rating = 4.7,
                    description = "26-meter Indo-Saracenic basalt arch monument erected in 1924 overlooking the Mumbai harbour, opposite the Taj Mahal Palace Hotel.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1567157577867-05ccb1388e66?q=80&w=1200&auto=format&fit=crop",
                    latitude = 18.9220,
                    longitude = 72.8347,
                    destinationId = "mumbai", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_mumbai_2",
                    name = "Marine Drive",
                    category = "Seafront Promenade",
                    rating = 4.8,
                    description = "3.6-kilometer C-shaped curved promenade along the Arabian Sea coast, known as the 'Queen's Necklace' for its glowing streetlights at night.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 18.9432,
                    longitude = 72.8230,
                    destinationId = "mumbai", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_mumbai_3",
                    name = "Elephanta Caves",
                    category = "UNESCO Rock-Cut Art",
                    rating = 4.6,
                    description = "Island cave temples dating back to the 5th century, featuring the colossal 7-meter high three-headed Trimurti sculpture of Lord Shiva.",
                    ticketPriceStatus = "₹40 entry • Ferry ₹250",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 18.9633,
                    longitude = 72.9315,
                    destinationId = "mumbai", entryFee = 40
                ),
                AttractionInfo(
                    id = "att_mumbai_4",
                    name = "Chhatrapati Shivaji Maharaj Terminus",
                    category = "Victorian Gothic",
                    rating = 4.7,
                    description = "UNESCO World Heritage historic railway terminal designed by F. W. Stevens, blending Victorian Italianate Gothic Revival with traditional Indian palace craft.",
                    ticketPriceStatus = "Free outside view",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 18.9400,
                    longitude = 72.8354,
                    destinationId = "mumbai", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_mumbai_5",
                    name = "Bandra-Worli Sea Link",
                    category = "Modern Landmark",
                    rating = 4.6,
                    description = "Eight-lane cable-stayed bridge spanning Mahim Bay, providing dramatic sweeping views of Mumbai's coastal skyline.",
                    ticketPriceStatus = "Toll road drive",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 19.0330,
                    longitude = 72.8170,
                    destinationId = "mumbai", entryFee = 85
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "CSMT & Mumbai Central",
                airport = "Chhatrapati Shivaji Maharaj Airport (BOM)",
                bus = "MSRTC & Volvo buses",
                road = "Mumbai Suburban Rail & Coastal Road"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Plan local train commutes outside peak rush hours.",
            reviews = listOf()
        ),

        // 15. CHENNAI
        Destination(
            id = "chennai",
            name = "Chennai",
            officialName = "Madras",
            tagline = "Cultural Gateway of South India",
            state = "Tamil Nadu",
            country = "India",
            region = "Coromandel Coast",
            rating = 4.4,
            category = "Culture & Coast",
            description = "Chennai is known for Marina Beach, ancient Dravidian temples in Mylapore, classical Carnatic music, and South Indian filter coffee.",
            estimatedDailyBudget = "₹2,000–₹5,000/day",
            weather = "30°C • Warm",
            latitude = 13.0827,
            longitude = 80.2707,
            googleSearchQuery = "Chennai Tamil Nadu India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_chennai_1",
                    name = "Marina Beach",
                    category = "Urban Beach",
                    rating = 4.5,
                    description = "World's second longest natural urban beach stretching 13 km along the Coromandel coast, featuring memorial statues, lighthouse, and evening street food.",
                    ticketPriceStatus = "Free entry • Lighthouse ₹20",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=1200&auto=format&fit=crop",
                    latitude = 13.0500,
                    longitude = 80.2824,
                    destinationId = "chennai", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_chennai_2",
                    name = "Kapaleeshwarar Temple",
                    category = "Dravidian Temple",
                    rating = 4.8,
                    description = "7th-century Shiva temple in Mylapore boasting a 37-meter rainbow-colored gopuram carved with Puranic sculptures and a sacred temple theppam tank.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 13.0336,
                    longitude = 80.2699,
                    destinationId = "chennai", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_chennai_3",
                    name = "Fort St. George & Museum",
                    category = "Colonial Heritage",
                    rating = 4.4,
                    description = "First English fortress in India founded in 1644 on the coast, housing St. Mary's Church and a museum displaying East India Company artifacts.",
                    ticketPriceStatus = "₹25 entry",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 13.0797,
                    longitude = 80.2874,
                    destinationId = "chennai", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_chennai_4",
                    name = "San Thome Cathedral Basilica",
                    category = "Neo-Gothic Basilica",
                    rating = 4.6,
                    description = "Historic Catholic minor basilica built by Portuguese explorers in the 16th century over the tomb of Saint Thomas the Apostle.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 13.0333,
                    longitude = 80.2783,
                    destinationId = "chennai", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_chennai_5",
                    name = "Government Museum Chennai",
                    category = "Art & History",
                    rating = 4.4,
                    description = "India's second oldest museum complex in Egmore, home to world-renowned Chola bronzes, Roman antiquities, and National Art Gallery.",
                    ticketPriceStatus = "₹20 entry",
                    imageUrl = "https://images.unsplash.com/photo-1589182373726-e4f658ab50f0?q=80&w=600&auto=format&fit=crop",
                    latitude = 13.0694,
                    longitude = 80.2564,
                    destinationId = "chennai", entryFee = 20
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Chennai Central (MAS) & Egmore",
                airport = "Chennai International Airport (MAA)",
                bus = "CMBT Bus Station Koyambedu",
                road = "Metro & Suburban Train"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Stay hydrated when visiting coastal temples during daytime.",
            reviews = listOf()
        ),

        // 16. HYDERABAD
        Destination(
            id = "hyderabad",
            name = "Hyderabad",
            officialName = "City of Pearls",
            tagline = "City of Pearls & Biryani",
            state = "Telangana",
            country = "India",
            region = "Deccan",
            rating = 4.6,
            category = "Heritage & IT Hub",
            description = "Hyderabad is famous for Charminar, Golconda Fort, world-renowned Hyderabadi Dum Biryani, pearl markets, and HITEC City technology center.",
            estimatedDailyBudget = "₹2,000–₹5,000/day",
            weather = "27°C • Clear",
            latitude = 17.3850,
            longitude = 78.4867,
            googleSearchQuery = "Hyderabad Telangana India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1572445271230-a78b5944a659?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_hyd_1",
                    name = "Charminar",
                    category = "Historic Landmark",
                    rating = 4.7,
                    description = "Iconic 1591 monument with four 56-meter granite minarets commissioned by Muhammad Quli Qutb Shah, surrounded by the bustling Laad Bazaar.",
                    ticketPriceStatus = "₹25 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1572445271230-a78b5944a659?q=80&w=1200&auto=format&fit=crop",
                    latitude = 17.3616,
                    longitude = 78.4747,
                    destinationId = "hyderabad", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_hyd_2",
                    name = "Golconda Fort",
                    category = "Acoustic Citadel",
                    rating = 4.8,
                    description = "Medieval hill fortress renowned for its ingenious acoustic architecture where a handclap at the entrance echoes at the hilltop pavilion.",
                    ticketPriceStatus = "₹25 entry • Sound & Light show extra",
                    imageUrl = "https://images.unsplash.com/photo-1524492412937-b28074a5d7da?w=800&q=80",
                    latitude = 17.3833,
                    longitude = 78.4011,
                    destinationId = "hyderabad", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_hyd_3",
                    name = "Ramoji Film City",
                    category = "Entertainment Studio",
                    rating = 4.6,
                    description = "World's largest film studio complex certified by Guinness World Records, spanning 1,666 acres with movie sets, stunt shows, and adventure rides.",
                    ticketPriceStatus = "₹1,350 adult day package",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 17.2543,
                    longitude = 78.6808,
                    destinationId = "hyderabad", entryFee = 1350
                ),
                AttractionInfo(
                    id = "att_hyd_4",
                    name = "Hussain Sagar Lake & Buddha Statue",
                    category = "Monolith Landmark",
                    rating = 4.5,
                    description = "Heart-shaped artificial lake built in 1563 featuring the world's tallest monolithic granite statue of Gautama Buddha standing on Gibraltar Rock.",
                    ticketPriceStatus = "Boat ride ₹100",
                    imageUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600&auto=format&fit=crop",
                    latitude = 17.4239,
                    longitude = 78.4738,
                    destinationId = "hyderabad", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_hyd_5",
                    name = "Salar Jung Museum",
                    category = "Art Museum",
                    rating = 4.7,
                    description = "Prestigious museum on the Musi river housing the private collection of Nawab Mir Yousuf Ali Khan, including the Veiled Rebecca and musical clock.",
                    ticketPriceStatus = "₹50 entry",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 17.3713,
                    longitude = 78.4803,
                    destinationId = "hyderabad", entryFee = 50
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Secunderabad (SC) & Hyderabad Deccan (HYB)",
                airport = "Rajiv Gandhi International Airport (HYD)",
                bus = "TSRTC buses",
                road = "Hyderabad Metro Rail"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Explore Old City bazaars near Charminar with a local guide.",
            reviews = listOf()
        ),

        // 17. BENGALURU
        Destination(
            id = "bengaluru",
            name = "Bengaluru",
            officialName = "Bangalore",
            tagline = "Garden City & Silicon Valley of India",
            state = "Karnataka",
            country = "India",
            region = "Deccan Plateau",
            rating = 4.5,
            category = "Metropolis & Parks",
            description = "Bengaluru is famed for pleasant climate, Cubbon Park, Lalbagh Botanical Garden, historic palaces, craft breweries, and tech innovation.",
            estimatedDailyBudget = "₹2,500–₹6,000/day",
            weather = "23°C • Moderate & Pleasant",
            latitude = 12.9716,
            longitude = 77.5946,
            googleSearchQuery = "Bengaluru Karnataka India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1596176530529-78163a4f7af2?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_blr_1",
                    name = "Lalbagh Botanical Garden",
                    category = "Botanical Heritage",
                    rating = 4.7,
                    description = "240-acre botanical garden commissioned by Hyder Ali in 1760, famous for its historic London Crystal Palace-inspired glass house and rare flora.",
                    ticketPriceStatus = "₹25 entry",
                    imageUrl = "https://images.unsplash.com/photo-1585320806297-9794b3e4eeae?q=80&w=600&auto=format&fit=crop",
                    latitude = 12.9507,
                    longitude = 77.5848,
                    destinationId = "bengaluru", entryFee = 25
                ),
                AttractionInfo(
                    id = "att_blr_2",
                    name = "Bangalore Palace",
                    category = "Tudor Architecture",
                    rating = 4.5,
                    description = "19th-century royal palace built by Chamaraja Wadiyar, inspired by England's Windsor Castle, featuring fortified towers and woodcarvings.",
                    ticketPriceStatus = "₹250 entry (Indian)",
                    imageUrl = "https://images.unsplash.com/photo-1596176530529-78163a4f7af2?q=80&w=1200&auto=format&fit=crop",
                    latitude = 12.9988,
                    longitude = 77.5921,
                    destinationId = "bengaluru", entryFee = 250
                ),
                AttractionInfo(
                    id = "att_blr_3",
                    name = "Cubbon Park",
                    category = "Urban Green Lung",
                    rating = 4.6,
                    description = "300-acre historic park in the heart of Bangalore featuring bamboo groves, colonial statues, the State Central Library, and shaded running paths.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?q=80&w=600&auto=format&fit=crop",
                    latitude = 12.9763,
                    longitude = 77.5929,
                    destinationId = "bengaluru", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_blr_4",
                    name = "Bannerghatta Biological Park",
                    category = "Wildlife & Safari",
                    rating = 4.5,
                    description = "Comprehensive biological park on Bangalore's outskirts featuring grand tiger and lion safaris, India's first butterfly conservatory, and zoo.",
                    ticketPriceStatus = "₹350 safari + zoo package",
                    imageUrl = "https://images.unsplash.com/photo-1557050543-4d5f4e07ef46?w=800&q=80",
                    latitude = 12.8009,
                    longitude = 77.5777,
                    destinationId = "bengaluru", entryFee = 350
                ),
                AttractionInfo(
                    id = "att_blr_5",
                    name = "Tipu Sultan's Summer Palace",
                    category = "Indo-Islamic Palace",
                    rating = 4.4,
                    description = "Two-story teakwood summer palace completed in 1791, adorned with carved pillars, ornate arches, and a museum detailing the Anglo-Mysore wars.",
                    ticketPriceStatus = "₹20 entry",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 12.9593,
                    longitude = 77.5737,
                    destinationId = "bengaluru", entryFee = 20
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "KSR Bengaluru (SBC) & Yesvantpur",
                airport = "Kempegowda International Airport (BLR)",
                bus = "BMTC Vayu Vajra airport buses",
                road = "Namma Metro network"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Account for peak hour traffic when heading to the airport.",
            reviews = listOf()
        ),

        // 18. KOCHI
        Destination(
            id = "kochi",
            name = "Kochi",
            officialName = "Cochin",
            tagline = "Queen of the Arabian Sea",
            state = "Kerala",
            country = "India",
            region = "Malabar Coast",
            rating = 4.6,
            category = "Coastal Port & Heritage",
            description = "Kochi is a historic port city celebrated for Chinese fishing nets, Fort Kochi heritage, Mattancherry Spice Market, and Water Metro boats.",
            estimatedDailyBudget = "₹2,000–₹5,000/day",
            weather = "28°C • Coastal Breeze",
            latitude = 9.9312,
            longitude = 76.2673,
            googleSearchQuery = "Kochi Kerala India",
            fallbackImageUrl = "https://images.unsplash.com/photo-1602216056096-3b40cc0c9944?q=80&w=1200&auto=format&fit=crop",
            popularAttractions = listOf(
                AttractionInfo(
                    id = "att_kochi_1",
                    name = "Chinese Fishing Nets",
                    category = "Maritime Heritage",
                    rating = 4.6,
                    description = "Iconic cantilevered shore-operated fishing nets lining the Fort Kochi harbour mouth, introduced by Chinese explorer Zheng He in the 14th century.",
                    ticketPriceStatus = "Free viewing along promenade",
                    imageUrl = "https://images.unsplash.com/photo-1602216056096-3b40cc0c9944?q=80&w=1200&auto=format&fit=crop",
                    latitude = 9.9674,
                    longitude = 76.2427,
                    destinationId = "kochi", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_kochi_2",
                    name = "Mattancherry Palace (Dutch Palace)",
                    category = "Palace Museum",
                    rating = 4.5,
                    description = "Portuguese-built palace gifted to the Raja of Kochi in 1555, renowned for world-class Ramayana mural paintings and royal coronation exhibits.",
                    ticketPriceStatus = "₹5 entry",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.9583,
                    longitude = 76.2592,
                    destinationId = "kochi", entryFee = 5
                ),
                AttractionInfo(
                    id = "att_kochi_3",
                    name = "Paradesi Synagogue & Jew Town",
                    category = "Historic Quarter",
                    rating = 4.6,
                    description = "Commonwealth's oldest active synagogue built in 1568, featuring 18th-century hand-painted blue Cantonese porcelain tiles and Belgian glass chandeliers.",
                    ticketPriceStatus = "₹10 entry",
                    imageUrl = "https://images.unsplash.com/photo-1544735716-392fe2489ffa?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.9575,
                    longitude = 76.2594,
                    destinationId = "kochi", entryFee = 10
                ),
                AttractionInfo(
                    id = "att_kochi_4",
                    name = "Marine Drive Kochi",
                    category = "Waterfront Promenade",
                    rating = 4.5,
                    description = "Scenic pedestrian walkway facing Kochi backwaters, famous for Rainbow Bridge, Chinese Net Bridge, and sunset harbour cruise boat rides.",
                    ticketPriceStatus = "Free walk • Harbour cruise ₹150",
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600&auto=format&fit=crop",
                    latitude = 9.9798,
                    longitude = 76.2758,
                    destinationId = "kochi", entryFee = 0
                ),
                AttractionInfo(
                    id = "att_kochi_5",
                    name = "Cherai Beach",
                    category = "Beach & Backwaters",
                    rating = 4.6,
                    description = "Pristine 10-kilometer swimming beach on Vypin Island where the calm backwaters meet the Arabian Sea, known for regular dolphin sightings.",
                    ticketPriceStatus = "Free entry",
                    imageUrl = "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?q=80&w=600&auto=format&fit=crop",
                    latitude = 10.1416,
                    longitude = 76.1783,
                    destinationId = "kochi", entryFee = 0
                )
            ),
            hotels = listOf(),
            transportInfo = TransportInfo(
                railway = "Ernakulam Junction (ERS) & Town (ERN)",
                airport = "Cochin International Airport (COK)",
                bus = "KSRTC buses",
                road = "Kochi Metro & Kochi Water Metro"
            ),
            localTransport = listOf(),
            bestTime = listOf(),
            thingsToDo = listOf(),
            localFood = listOf(),
            safetyInformation = "Take the scenic Water Metro boat ride connecting islands.",
            reviews = listOf()
        )
    )
}
