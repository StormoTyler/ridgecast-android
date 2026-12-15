package com.ridgecast.core

import com.ridgecast.core.location.Coordinate
import com.ridgecast.core.location.coveredLocation
import com.ridgecast.core.timezone.parseTimeZoneData
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

class CoveredLocationTest {

    @TestFactory
    fun `known places are accepted with their zone or rejected`(): List<DynamicTest> {
        val data = parseTimeZoneData(sharedFile("timezones/us-timezones.json").readText())
        return fixtureCases("timezones.json").map { case ->
            DynamicTest.dynamicTest(case.getValue("name").jsonPrimitive.content) {
                val coordinate = Coordinate(
                    latitude = case.getValue("latitude").jsonPrimitive.double,
                    longitude = case.getValue("longitude").jsonPrimitive.double,
                )
                val location = coveredLocation(data, coordinate)
                when (val zone = case.getValue("zone").jsonPrimitive.contentOrNull) {
                    null -> assertNull(location)
                    else -> {
                        assertEquals(zone, location?.zoneId?.id)
                        assertEquals(coordinate, location?.coordinate)
                    }
                }
            }
        }
    }
}
