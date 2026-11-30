package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ai.GroundingSource
import com.example.ui.components.openSafeExternalUri
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

enum class CampusCategory(val label: String) {
    ALL("All Locations"),
    CAMPUSES("Bayaan Campuses"),
    HISTORIC_HUBS("Historic Hubs"),
    LIBRARIES("Scholars Libraries")
}

data class CampusLocation(
    val id: String,
    val name: String,
    val cityCountry: String,
    val category: CampusCategory,
    val divisionFocus: String,
    val description: String,
    val latitude: Double,
    val longitude: Double
)

object BayaanCampusCatalog {
    val locations = listOf(
        CampusLocation(
            id = "bayaan_na",
            name = "Bayaan Academy Flagship Hub",
            cityCountry = "Dallas-Fort Worth, Texas, USA",
            category = CampusCategory.CAMPUSES,
            divisionFocus = "ES • MS • HS",
            description = "Live BA class North America STEM, Coding Bot Lab & Quran Hifz virtual hub.",
            latitude = 32.8998,
            longitude = -97.0403
        ),
        CampusLocation(
            id = "madinah_hub",
            name = "Masjid An-Nabawi & Madinah Study Hub",
            cityCountry = "Madinah, Saudi Arabia",
            category = CampusCategory.HISTORIC_HUBS,
            divisionFocus = "Tajweed & Seerah",
            description = "Field trip pin for Seerah milestones, Masjid An-Nabawi architecture & Hifz circles.",
            latitude = 24.4672,
            longitude = 39.6111
        ),
        CampusLocation(
            id = "makkah_hub",
            name = "Makkah Al-Mukarramah Heritage Site",
            cityCountry = "Makkah, Saudi Arabia",
            category = CampusCategory.HISTORIC_HUBS,
            divisionFocus = "Islamic History",
            description = "Virtual field-study pin exploring early revelation history and Qiblah geography.",
            latitude = 21.4225,
            longitude = 39.8262
        ),
        CampusLocation(
            id = "qarawiyyin",
            name = "Al-Qarawiyyin Historic Library",
            cityCountry = "Fez, Morocco",
            category = CampusCategory.LIBRARIES,
            divisionFocus = "HS Research",
            description = "Founded in 859 CE by Fatima al-Fihri — historic beacon of science, astronomy & Islamic scholarship.",
            latitude = 34.0649,
            longitude = -4.9733
        ),
        CampusLocation(
            id = "cordoba_hub",
            name = "Cordoba Scholars Heritage Center",
            cityCountry = "Cordoba, Spain",
            category = CampusCategory.HISTORIC_HUBS,
            divisionFocus = "MS • HS STEM",
            description = "Golden Age Andalusian optics, mathematics, and manuscript preservation landmark.",
            latitude = 37.8789,
            longitude = -4.7794
        ),
        CampusLocation(
            id = "al_azhar",
            name = "Al-Azhar Classical Manuscript Archive",
            cityCountry = "Cairo, Egypt",
            category = CampusCategory.LIBRARIES,
            divisionFocus = "Arabic & Ulum",
            description = "Over a millennium of Arabic grammar, Tafsir, and classical calligraphy collections.",
            latitude = 30.0457,
            longitude = 31.2627
        )
    )

    fun filterBy(category: CampusCategory): List<CampusLocation> {
        return if (category == CampusCategory.ALL) locations else locations.filter { it.category == category }
    }

    fun isMapsApiKeyConfigured(rawKey: String = BuildConfig.MAPS_API_KEY): Boolean {
        val clean = rawKey.trim()
        return clean.isNotEmpty() && clean != "MY_MAPS_API_KEY"
    }

    fun buildGoogleMapsSearchUri(location: CampusLocation): String {
        val q = Uri.encode("${location.name}, ${location.cityCountry}")
        return "https://www.google.com/maps/search/?api=1&query=$q"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BayaanMapsScreen(
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf(CampusCategory.ALL) }
    val visibleLocations = remember(selectedCategory) { BayaanCampusCatalog.filterBy(selectedCategory) }
    var selectedLocation by remember { mutableStateOf(BayaanCampusCatalog.locations.first()) }
    var mapType by remember { mutableStateOf(MapType.NORMAL) }

    val hasMapsKey = remember { BayaanCampusCatalog.isMapsApiKeyConfigured() }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(selectedLocation.latitude, selectedLocation.longitude),
            12f
        )
    }

    LaunchedEffect(selectedLocation.id) {
        if (hasMapsKey) {
            try {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(selectedLocation.latitude, selectedLocation.longitude),
                        13f
                    ),
                    durationMs = 700
                )
            } catch (_: Exception) {
            }
        }
    }

    // Inline Gemini Maps-grounded field guide state
    var mapAiQuery by remember { mutableStateOf("") }
    var mapAiReply by remember { mutableStateOf<String?>(null) }
    var mapAiSources by remember { mutableStateOf<List<GroundingSource>>(emptyList()) }
    var mapAiLoading by remember { mutableStateOf(false) }
    var mapAiError by remember { mutableStateOf<String?>(null) }

    fun askGeminiAboutPlace(customPrompt: String? = null) {
        val q = (customPrompt ?: mapAiQuery).trim()
        if (q.isEmpty() || mapAiLoading) return
        mapAiLoading = true
        mapAiError = null
        scope.launch {
            try {
                val aiModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = "gemini-3.8-flash",
                    tools = listOf(Tool.googleMaps(), Tool.googleSearch()),
                    systemInstruction = content {
                        text("You are Bayaan Academy Geography & History Guide. Help students learn about historic Islamic centers, libraries, and campuses accurately using Google Maps and Google Search grounding.")
                    }
                )
                val fullPrompt = "Focused location: ${selectedLocation.name} (${selectedLocation.cityCountry}, lat=${selectedLocation.latitude}, lng=${selectedLocation.longitude}). Student question: $q"
                val response = withTimeout(45_000L) {
                    aiModel.generateContent(fullPrompt)
                }
                val text = response.text.orEmpty().trim()
                if (text.isEmpty()) throw IllegalStateException("No summary returned.")
                val sources = mutableListOf<GroundingSource>()
                response.candidates.firstOrNull()?.groundingMetadata?.groundingChunks?.forEach { chunk ->
                    chunk.maps?.let { maps ->
                        val uri = maps.uri.orEmpty()
                        if (uri.isNotBlank()) {
                            sources.add(GroundingSource(title = maps.title ?: "Google Maps", uri = uri, isMaps = true))
                        }
                    }
                    chunk.web?.let { web ->
                        val uri = web.uri.orEmpty()
                        if (uri.isNotBlank()) {
                            sources.add(GroundingSource(title = web.title ?: uri, uri = uri, isMaps = false))
                        }
                    }
                }
                mapAiReply = text
                mapAiSources = sources.distinctBy { it.uri }
                if (customPrompt == null) mapAiQuery = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mapAiError = e.localizedMessage ?: "Failed to fetch Maps AI insights."
            } finally {
                mapAiLoading = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp).testTag("maps_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Classroom")
                    }
                },
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Map, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Campus & World Map",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Bayaan Academy Hubs • Google Maps Explorer",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600
                        )
                    }
                },
                actions = {
                    if (hasMapsKey) {
                        IconButton(
                            onClick = {
                                mapType = when (mapType) {
                                    MapType.NORMAL -> MapType.SATELLITE
                                    MapType.SATELLITE -> MapType.TERRAIN
                                    else -> MapType.NORMAL
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("maps_layer_toggle_button")
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = "Switch Map Layer")
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CampusCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                val nextList = BayaanCampusCatalog.filterBy(cat)
                                if (nextList.isNotEmpty() && selectedLocation !in nextList) {
                                    selectedLocation = nextList.first()
                                }
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldDeep
                            ),
                            modifier = Modifier.testTag("maps_filter_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                if (hasMapsKey) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .testTag("google_map_canvas_card")
                    ) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            properties = MapProperties(mapType = mapType),
                            uiSettings = MapUiSettings(zoomControlsEnabled = true, mapToolbarEnabled = true)
                        ) {
                            visibleLocations.forEach { loc ->
                                Marker(
                                    state = MarkerState(position = LatLng(loc.latitude, loc.longitude)),
                                    title = loc.name,
                                    snippet = "${loc.cityCountry} • ${loc.divisionFocus}",
                                    onClick = {
                                        selectedLocation = loc
                                        false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = AmberContainer.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("maps_api_key_notice_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = AmberWarning)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Configure MAPS_API_KEY for Interactive Map Tiles",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                            }
                            Text(
                                text = "Add your Google Maps SDK for Android key as MAPS_API_KEY in the AI Studio Secrets panel to render live pan/zoom Google Map tiles right here. Meanwhile, all campus pins, Google Maps deep-link directions, and Gemini Maps AI queries work immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                    }
                }
            }

            // Selected Campus Spotlight + Gemini Maps Field Guide
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedLocation.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(
                                    text = "${selectedLocation.cityCountry} • ${selectedLocation.divisionFocus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600
                                )
                            }
                        }
                        Text(selectedLocation.description, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    openSafeExternalUri(
                                        uriHandler = uriHandler,
                                        rawUrl = BayaanCampusCatalog.buildGoogleMapsSearchUri(selectedLocation),
                                        onError = { mapAiError = it }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("open_in_google_maps_button")
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Google Maps", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    askGeminiAboutPlace("Share 3 engaging educational facts for Bayaan Academy students about ${selectedLocation.name} and nearby landmarks.")
                                },
                                enabled = !mapAiLoading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ask_maps_ai_spotlight_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Maps AI Brief", maxLines = 1)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = mapAiQuery,
                                onValueChange = { mapAiQuery = it },
                                placeholder = { Text("Ask Gemini + Google Maps about nearby landmarks...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("maps_ai_query_input")
                            )
                            Button(
                                onClick = { askGeminiAboutPlace() },
                                enabled = mapAiQuery.isNotBlank() && !mapAiLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                                modifier = Modifier.height(48.dp).testTag("maps_ai_send_button")
                            ) {
                                if (mapAiLoading) {
                                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask Maps AI")
                                }
                            }
                        }

                        if (mapAiError != null) {
                            Surface(color = RoseContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = mapAiError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoseDanger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (!mapAiReply.isNullOrBlank()) {
                            Surface(
                                color = PureWhite,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = "Gemini Maps Field Guide",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                    Text(mapAiReply.orEmpty(), style = MaterialTheme.typography.bodySmall)
                                    if (mapAiSources.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            mapAiSources.take(4).forEach { src ->
                                                OutlinedButton(
                                                    onClick = {
                                                        openSafeExternalUri(
                                                            uriHandler = uriHandler,
                                                            rawUrl = src.uri,
                                                            onError = { mapAiError = it }
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (src.isMaps) Icons.Rounded.Map else Icons.AutoMirrored.Rounded.OpenInNew,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (src.isMaps) "${src.title} • Google Maps" else src.title,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "EXPLORE CAMPUSES & HERITAGE SITES (${visibleLocations.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Slate600
                )
            }

            items(visibleLocations, key = { it.id }) { loc ->
                val isSelected = loc.id == selectedLocation.id
                Card(
                    onClick = { selectedLocation = loc },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) EmeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maps_location_card_${loc.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            color = if (isSelected) EmeraldPrimary else SkyContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = if (isSelected) PureWhite else SkyInfo
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loc.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "${loc.cityCountry} • ${loc.divisionFocus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600
                            )
                        }
                    }
                }
            }
        }
    }
}
