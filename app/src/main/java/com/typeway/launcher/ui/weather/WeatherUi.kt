package com.typeway.launcher.ui.weather

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dehaze
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.typeway.launcher.R
import com.typeway.launcher.weather.WeatherCondition
import com.typeway.launcher.weather.WeatherError

/** Localized description string resource for a unified weather condition. */
fun WeatherCondition.descriptionRes(): Int = when (this) {
    WeatherCondition.CLEAR -> R.string.weather_condition_clear
    WeatherCondition.PARTLY_CLOUDY -> R.string.weather_condition_partly_cloudy
    WeatherCondition.CLOUDY -> R.string.weather_condition_cloudy
    WeatherCondition.FOG -> R.string.weather_condition_fog
    WeatherCondition.DRIZZLE -> R.string.weather_condition_drizzle
    WeatherCondition.RAIN -> R.string.weather_condition_rain
    WeatherCondition.HEAVY_RAIN -> R.string.weather_condition_heavy_rain
    WeatherCondition.SLEET -> R.string.weather_condition_sleet
    WeatherCondition.SNOW -> R.string.weather_condition_snow
    WeatherCondition.THUNDERSTORM -> R.string.weather_condition_thunderstorm
    WeatherCondition.WINDY -> R.string.weather_condition_windy
    WeatherCondition.UNKNOWN -> R.string.weather_condition_unknown
}

/** Crisp Material icon for a unified weather condition. */
fun WeatherCondition.icon(isDay: Boolean): ImageVector = when (this) {
    WeatherCondition.CLEAR -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightlightRound
    WeatherCondition.PARTLY_CLOUDY -> Icons.Filled.WbCloudy
    WeatherCondition.CLOUDY -> Icons.Filled.Cloud
    WeatherCondition.FOG -> Icons.Filled.Dehaze
    WeatherCondition.DRIZZLE -> Icons.Filled.Grain
    WeatherCondition.RAIN -> Icons.Filled.Umbrella
    WeatherCondition.HEAVY_RAIN -> Icons.Filled.WaterDrop
    WeatherCondition.SLEET -> Icons.Filled.Grain
    WeatherCondition.SNOW -> Icons.Filled.AcUnit
    WeatherCondition.THUNDERSTORM -> Icons.Filled.Thunderstorm
    WeatherCondition.WINDY -> Icons.Filled.Air
    WeatherCondition.UNKNOWN -> Icons.Filled.CloudQueue
}

fun WeatherError.messageRes(): Int = when (this) {
    WeatherError.NOT_CONFIGURED -> R.string.weather_error_not_configured
    WeatherError.PERMISSION_REQUIRED -> R.string.weather_error_permission_required
    WeatherError.LOCATION_UNAVAILABLE -> R.string.weather_error_location_unavailable
    WeatherError.OFFLINE -> R.string.weather_error_offline
    WeatherError.PROVIDER_ERROR -> R.string.weather_error_provider
}
