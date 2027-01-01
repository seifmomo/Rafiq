package com.rafiq.app.util

import org.osmdroid.tileprovider.tilesource.XYTileSource

/**
 * Identifying User-Agent sent with map tile requests. OpenStreetMap's tile usage
 * policy requires a real, app-identifying agent and forbids generic defaults.
 */
const val MAP_USER_AGENT = "RAFIQ-Android/1.0 (https://github.com/seifmomo/Rafiq)"

/** Attribution required by both OpenStreetMap (data) and CARTO (tiles). */
const val MAP_ATTRIBUTION = "© OpenStreetMap contributors © CARTO"

/**
 * Carto Voyager basemap (OpenStreetMap data served from a CDN). Used instead of
 * tile.openstreetmap.org because OSM's volunteer-run tile server enforces a
 * strict usage policy on third-party apps.
 */
val CARTO_VOYAGER = XYTileSource(
    "CartoVoyager", 0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://d.basemaps.cartocdn.com/rastertiles/voyager/"
    ),
    MAP_ATTRIBUTION
)
