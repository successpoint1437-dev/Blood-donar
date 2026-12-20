package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.BloodCompatibility
import com.example.core.LocationHelper
import com.example.data.DonorListing
import com.example.data.HospitalLocation
import com.example.ui.components.BloodGroupBadge
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.CrimsonPrimary
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

private enum class MapFilter(val label: String) {
    ALL("All"), DONORS("Donors"), HOSPITALS("Hospitals")
}

@Composable
fun NearbyMapScreen(
    donors: List<DonorListing>,
    hospitals: List<HospitalLocation>,
    userLocation: Pair<Double, Double>,
    onLocationUpdated: (Double, Double) -> Unit,
    onSelectDonor: (DonorListing) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var filter by remember { mutableStateOf(MapFilter.ALL) }
    var areaQuery by remember { mutableStateOf("") }
    var selectedDonor by remember { mutableStateOf<DonorListing?>(null) }
    var selectedHospital by remember { mutableStateOf<HospitalLocation?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val loc = LocationHelper.getApproximateLocationOrDefault(context)
                onLocationUpdated(loc.first, loc.second)
            }
        }
    }

    remember(context) {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    val filteredDonors = remember(donors, areaQuery, filter) {
        if (filter == MapFilter.HOSPITALS) emptyList()
        else donors.filter {
            areaQuery.isBlank() || it.area.contains(areaQuery, ignoreCase = true) ||
                it.city.contains(areaQuery, ignoreCase = true) ||
                it.bloodGroup.contains(areaQuery, ignoreCase = true)
        }
    }
    val filteredHospitals = remember(hospitals, areaQuery, filter) {
        if (filter == MapFilter.DONORS) emptyList()
        else hospitals.filter {
            areaQuery.isBlank() || it.area.contains(areaQuery, ignoreCase = true) ||
                it.name.contains(areaQuery, ignoreCase = true)
        }
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    DisposableEffect(Unit) {
        onDispose { mapViewRef?.onDetach() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize().testTag("osm_map_view"),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(12.8)
                    controller.setCenter(GeoPoint(userLocation.first, userLocation.second))
                    mapViewRef = this
                }
            },
            update = { mapView ->
                mapView.overlays.clear()

                // User approximate marker
                val meMarker = Marker(mapView).apply {
                    position = GeoPoint(userLocation.first, userLocation.second)
                    title = "Your Approximate Area"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                mapView.overlays.add(meMarker)

                // Hospital markers
                filteredHospitals.forEach { hosp ->
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(hosp.latitude, hosp.longitude)
                        title = hosp.name
                        snippet = "Blood Bank • Helpline: ${hosp.helpline}"
                        icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)?.mutate()?.apply {
                            setTint(android.graphics.Color.parseColor("#1D4ED8"))
                        }
                        setOnMarkerClickListener { _, _ ->
                            selectedHospital = hosp
                            selectedDonor = null
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                // Privacy-safe donor area markers
                filteredDonors.forEach { donor ->
                    val km = BloodCompatibility.distanceKm(
                        userLocation.first, userLocation.second, donor.latitude, donor.longitude
                    )
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(donor.latitude, donor.longitude)
                        title = "${donor.fullName} (${donor.bloodGroup})"
                        snippet = "${donor.area} • ${BloodCompatibility.formatDistance(km)}"
                        icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_compass)?.mutate()?.apply {
                            setTint(
                                if (donor.available) android.graphics.Color.parseColor("#D62828")
                                else android.graphics.Color.parseColor("#6B7280")
                            )
                        }
                        setOnMarkerClickListener { _, _ ->
                            selectedDonor = donor
                            selectedHospital = null
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                mapView.invalidate()
            }
        )

        // Search & Filter Overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = areaQuery,
                onValueChange = { areaQuery = it },
                placeholder = { Text("Filter city, area, hospital, or blood group") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("map_search_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MapFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        )
                    )
                }
            }
            Surface(color = Color.White.copy(alpha = 0.92f), shape = RoundedCornerShape(10.dp)) {
                Text(
                    text = "OpenStreetMap • ${filteredDonors.size} donor area pin(s), ${filteredHospitals.size} hospital(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Recenter / Coarse Location FAB
        FloatingActionButton(
            onClick = {
                if (LocationHelper.hasCoarseLocationPermission(context)) {
                    scope.launch {
                        val loc = LocationHelper.getApproximateLocationOrDefault(context)
                        onLocationUpdated(loc.first, loc.second)
                        mapViewRef?.controller?.animateTo(GeoPoint(loc.first, loc.second))
                    }
                } else {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            containerColor = Color.White,
            contentColor = CrimsonPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = if (selectedDonor != null || selectedHospital != null) 168.dp else 20.dp)
                .testTag("map_recenter_fab")
        ) {
            Icon(Icons.Filled.MyLocation, contentDescription = "Use approximate location")
        }

        // Selected Pin Detail Bottom Card
        if (selectedDonor != null) {
            val donor = selectedDonor!!
            val dist = BloodCompatibility.formatDistance(
                BloodCompatibility.distanceKm(userLocation.first, userLocation.second, donor.latitude, donor.longitude)
            )
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BloodGroupBadge(bloodGroup = donor.bloodGroup, size = 48.dp, inverted = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(donor.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("${donor.area} • $dist (approximate)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (donor.available) "Available to donate" else "Currently unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (donor.available) AvailableGreen else Color.Gray
                            )
                        }
                    }
                    Button(
                        onClick = { onSelectDonor(donor) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View Donor Profile")
                    }
                }
            }
        } else if (selectedHospital != null) {
            val hosp = selectedHospital!!
            val dist = BloodCompatibility.formatDistance(
                BloodCompatibility.distanceKm(userLocation.first, userLocation.second, hosp.latitude, hosp.longitude)
            )
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).background(ClinicalBlue.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = ClinicalBlue)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hosp.name, style = MaterialTheme.typography.titleMedium)
                        Text("${hosp.area} • $dist", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Helpline: ${hosp.helpline}", style = MaterialTheme.typography.labelMedium, color = ClinicalBlue)
                    }
                }
            }
        }
    }
}
