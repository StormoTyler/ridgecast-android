package app.ridgecast.core.location

import app.ridgecast.core.timezone.TimeZoneData
import app.ridgecast.core.timezone.timeZoneAt
import java.time.ZoneId

/** A latitude and longitude in degrees, typed or from GPS. Not yet checked: see [coveredLocation]. */
data class Coordinate(val latitude: Double, val longitude: Double)

/**
 * A coordinate inside NWS coverage, with its time zone.
 *
 * Only [coveredLocation] makes one, so having one means the location passed the check.
 */
class CoveredLocation internal constructor(val coordinate: Coordinate, val zoneId: ZoneId)

/**
 * The location if it is inside NWS coverage, or null to reject it.
 *
 * Coverage is the US time zone boundaries and nothing else, so this needs the loaded data, and
 * without it no location can be accepted. A coordinate with swapped values, a missing minus sign
 * or no such place on Earth is rejected the same way, since it is in no US time zone.
 */
fun coveredLocation(data: TimeZoneData, coordinate: Coordinate): CoveredLocation? =
    timeZoneAt(data, coordinate.latitude, coordinate.longitude)?.let { CoveredLocation(coordinate, it) }
