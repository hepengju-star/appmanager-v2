package com.dsh.appmanager.v2.pages

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.dsh.appmanager.v2.data.WeatherCache
import com.dsh.appmanager.v2.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun WeatherPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefs = context.getSharedPreferences("weather", Context.MODE_PRIVATE)
    var host by remember { mutableStateOf(prefs.getString("api_host", "") ?: "") }
    var key by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var cityId by remember { mutableStateOf(prefs.getString("city_id", "101271001") ?: "101271001") }
    var cityName by remember { mutableStateOf(prefs.getString("city_name", "泸州") ?: "泸州") }

    val savedCities = remember {
        mutableStateListOf<String>().also { list ->
            val saved = prefs.getString("saved_cities", "") ?: ""
            if (saved.isNotBlank()) list.addAll(saved.split(","))
        }
    }

    var showSettings by remember { mutableStateOf(host.isBlank() || key.isBlank()) }

    // Location state
    val locationPerm = rememberPermissionState(Manifest.permission.ACCESS_COARSE_LOCATION)

    // Weather data state
    var weatherData by remember { mutableStateOf<Map<String, Any>?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isOffline by remember { mutableStateOf(false) }
    var lastUpdateTime by remember { mutableStateOf("") }

    // City search
    var searchCity by remember { mutableStateOf("") }
    var searchCities by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    fun loadWeather(forceRefresh: Boolean = false) {
        if (host.isBlank() || key.isBlank()) {
            showSettings = true
            return
        }
        scope.launch {
            isLoading = true
            errorMsg = null
            isOffline = false

            withContext(Dispatchers.IO) {
                if (!forceRefresh) {
                    val cached = WeatherCache.get(context, cityId)
                    if (cached != null) {
                        val map = try { Gson().fromJson(cached, Map::class.java) as Map<String, Any> } catch (_: Exception) { null }
                        if (map != null) {
                            weatherData = map
                            lastUpdateTime = formatLastUpdate(WeatherCache.getTimestamp(context, cityId))
                            isLoading = false
                            return@withContext
                        }
                    }
                }

                // Check network
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                val activeNetwork = cm.activeNetworkInfo
                if (activeNetwork == null || !activeNetwork.isConnected) {
                    val cached = WeatherCache.get(context, cityId)
                    if (cached != null) {
                        val map = try { Gson().fromJson(cached, Map::class.java) as Map<String, Any> } catch (_: Exception) { null }
                        withContext(Dispatchers.Main) {
                            weatherData = map
                            isOffline = true
                            lastUpdateTime = formatLastUpdate(WeatherCache.getTimestamp(context, cityId))
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            errorMsg = "无网络，也没有缓存数据，联网后点刷新"
                        }
                    }
                    isLoading = false
                    return@withContext
                }

                // Fetch all endpoints in parallel
                try {
                    val nowPath = "/v7/weather/now?location=$cityId&key=$key"
                    val dailyPath = "/v7/weather/7d?location=$cityId&key=$key"
                    val hourlyPath = "/v7/weather/24h?location=$cityId&key=$key"
                    val airPath = "/v7/air/now?location=$cityId&key=$key"
                    val warningPath = "/v7/warning/now?location=$cityId&key=$key"
                    val indicesPath = "/v7/indices/1d?type=1,2,3,5,9&location=$cityId&key=$key"

                    val nowResp = WeatherCache.fetch(context, host, key, nowPath)
                    val dailyResp = WeatherCache.fetch(context, host, key, dailyPath)
                    val hourlyResp = WeatherCache.fetch(context, host, key, hourlyPath)
                    val airResp = WeatherCache.fetch(context, host, key, airPath)
                    val warningResp = WeatherCache.fetch(context, host, key, warningPath)
                    val indicesResp = WeatherCache.fetch(context, host, key, indicesPath)

                    val data = mutableMapOf<String, Any>()
                    var hasData = false

                    if (nowResp != null) { data["now"] = JsonParser.parseString(nowResp); hasData = true }
                    if (dailyResp != null) { data["daily"] = JsonParser.parseString(dailyResp); hasData = true }
                    if (hourlyResp != null) { data["hourly"] = JsonParser.parseString(hourlyResp); hasData = true }
                    if (airResp != null) { data["air"] = JsonParser.parseString(airResp); hasData = true }
                    if (warningResp != null) { data["warning"] = JsonParser.parseString(warningResp); hasData = true }
                    if (indicesResp != null) { data["indices"] = JsonParser.parseString(indicesResp); hasData = true }

                    if (hasData) {
                        val jsonStr = Gson().toJson(data)
                        WeatherCache.put(context, cityId, cityName, jsonStr)
                        withContext(Dispatchers.Main) {
                            weatherData = data
                            lastUpdateTime = formatLastUpdate(System.currentTimeMillis())
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            errorMsg = "所有接口请求失败，请检查 Host 和 Key"
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        errorMsg = "请求失败: ${e.message}"
                    }
                }
            }
            isLoading = false
        }
    }

    // Load weather on init
    LaunchedEffect(Unit) {
        if (host.isNotBlank() && key.isNotBlank()) loadWeather()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Settings prompt if Host/Key empty
        if (host.isBlank() || key.isBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("还没填和风天气的 Host 和 Key", style = MaterialTheme.typography.bodyLarge)
                        Text("填好保存后就能看天气", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it },
                            label = { Text("API Host") },
                            placeholder = { Text("xxxx.qweatherapi.com") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it },
                            label = { Text("API Key") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                prefs.edit().putString("api_host", host).putString("api_key", key).apply()
                                showSettings = false
                                loadWeather(forceRefresh = true)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WeatherBlue)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("保存并测试")
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // City + location row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(cityName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = {
                        if (!locationPerm.status.isGranted) {
                            locationPerm.launchPermissionRequest()
                        } else {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    try {
                                        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                                        var location = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                        if (location == null) location = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                        if (location != null) {
                                            val geoPath = "/geo/v2/city/lookup?location=${location.longitude},${location.latitude}&key=$key"
                                            val resp = WeatherCache.fetch(context, host, key, geoPath)
                                            if (resp != null) {
                                                val json = JsonParser.parseString(resp).asJsonObject
                                                val arr = json.getAsJsonArray("location")
                                                if (arr != null && arr.size() > 0) {
                                                    val city = arr[0].asJsonObject
                                                    val newId = city.get("id").asString
                                                    val newName = city.get("name").asString
                                                    withContext(Dispatchers.Main) {
                                                        cityId = newId
                                                        cityName = newName
                                                        prefs.edit().putString("city_id", newId).putString("city_name", newName).apply()
                                                        addSavedCity(savedCities, prefs, newName)
                                                        loadWeather(forceRefresh = true)
                                                    }
                                                }
                                            }
                                        }
                                    } catch (_: Exception) {}
                                }
                            }
                        }
                    }) {
                        Icon(Icons.Default.MyLocation, contentDescription = "定位", tint = WeatherBlue)
                    }
                    IconButton(onClick = { loadWeather(forceRefresh = true) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = WeatherBlue)
                    }
                }
            }
        }

        // Saved city chips
        if (savedCities.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedCities.toList().forEach { city ->
                        FilterChip(
                            selected = city == cityName,
                            onClick = {
                                cityName = city
                                scope.launch { withContext(Dispatchers.IO) {
                                    val geoPath = "/geo/v2/city/lookup?location=$city&key=$key"
                                    val resp = WeatherCache.fetch(context, host, key, geoPath)
                                    if (resp != null) {
                                        val json = JsonParser.parseString(resp).asJsonObject
                                        val arr = json.getAsJsonArray("location")
                                        if (arr != null && arr.size() > 0) {
                                            val newId = arr[0].asJsonObject.get("id").asString
                                            withContext(Dispatchers.Main) {
                                                cityId = newId
                                                prefs.edit().putString("city_id", newId).putString("city_name", city).apply()
                                                loadWeather(forceRefresh = true)
                                            }
                                        }
                                    }
                                }}
                            },
                            label = { Text(city) }
                        )
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchCity,
                onValueChange = {
                    searchCity = it
                    if (it.length >= 2) {
                        scope.launch(Dispatchers.IO) {
                            val geoPath = "/geo/v2/city/lookup?location=$it&key=$key"
                            val resp = WeatherCache.fetch(context, host, key, geoPath)
                            if (resp != null) {
                                val json = JsonParser.parseString(resp).asJsonObject
                                val arr = json.getAsJsonArray("location")
                                if (arr != null) {
                                    val results = arr.map { elem ->
                                        val obj = elem.asJsonObject
                                        Pair(obj.get("id").asString, obj.get("name").asString)
                                    }
                                    withContext(Dispatchers.Main) { searchCities = results }
                                }
                            }
                        }
                    } else {
                        searchCities = emptyList()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索城市（如 达州）") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            if (searchCities.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column {
                        searchCities.forEach { (id, name) ->
                            Text(
                                text = name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        cityId = id
                                        cityName = name
                                        prefs.edit().putString("city_id", id).putString("city_name", name).apply()
                                        addSavedCity(savedCities, prefs, name)
                                        searchCity = ""
                                        searchCities = emptyList()
                                        loadWeather(forceRefresh = true)
                                    }
                                    .padding(12.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }

        // Offline / error banner
        if (isOffline) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StatusOrange.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "离线，显示上次更新于 $lastUpdateTime 的数据",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusOrange
                    )
                }
            }
        }
        if (errorMsg != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StatusRed.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        errorMsg!!,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRed
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = WeatherBlue)
                }
            }
            return@LazyColumn
        }

        val data = weatherData ?: run {
            if (!isLoading && errorMsg == null) {
                item { Box(modifier = Modifier.padding(16.dp)) { Text("暂无天气数据", color = TextSecondary) } }
            }
            return@LazyColumn
        }

        // Current weather
        val now = data["now"]?.let { it as? com.google.gson.JsonObject }
        if (now != null) {
            item {
                val nowObj = now.getAsJsonObject("now") ?: now
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val temp: String
                        val feelsLike: String
                        val text: String
                        val windDir: String
                        val windSpeed: String
                        val humidity: String
                        try {
                            temp = nowObj.get("temp")?.asString ?: "--"
                            feelsLike = nowObj.get("feelsLike")?.asString ?: "--"
                            text = nowObj.get("text")?.asString ?: ""
                            windDir = nowObj.get("windDir")?.asString ?: "--"
                            windSpeed = nowObj.get("windSpeed")?.asString ?: "--"
                            humidity = nowObj.get("humidity")?.asString ?: "--"
                        } catch (_: Exception) {
                            temp = "--"
                            feelsLike = "--"
                            text = ""
                            windDir = "--"
                            windSpeed = "--"
                            humidity = "--"
                        }
                        Text("$temp°", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(text, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        Text("体感 ${feelsLike}°", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("$windDir $windSpeed", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("湿度 $humidity%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        if (lastUpdateTime.isNotBlank()) {
                            Text("更新于 $lastUpdateTime", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Daily forecast - high/low for today
        val daily = data["daily"]?.let { it as? com.google.gson.JsonObject }
        if (daily != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("7 天预报", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val dailyItems = mutableListOf<WeatherDailyItem>()
                        try {
                            daily.getAsJsonArray("daily")?.forEach { day ->
                                val obj = day.asJsonObject
                                dailyItems.add(WeatherDailyItem(
                                    date = obj.get("fxDate")?.asString?.substring(5) ?: "--",
                                    textDay = obj.get("textDay")?.asString ?: "--",
                                    tempMax = obj.get("tempMax")?.asString ?: "--",
                                    tempMin = obj.get("tempMin")?.asString ?: "--"
                                ))
                            }
                        } catch (_: Exception) {}
                        dailyItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.date, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(50.dp))
                                Text(item.textDay, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("${item.tempMin}° ~ ${item.tempMax}°", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Hourly forecast
        val hourly = data["hourly"]?.let { it as? com.google.gson.JsonObject }
        if (hourly != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("24 小时预报", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val hourlyItems = mutableListOf<WeatherHourlyItem>()
                            try {
                                hourly.getAsJsonArray("hourly")?.forEach { h ->
                                    val obj = h.asJsonObject
                                    hourlyItems.add(WeatherHourlyItem(
                                        time = obj.get("fxTime")?.asString?.takeLast(11)?.dropLast(3) ?: "--",
                                        temp = obj.get("temp")?.asString ?: "--"
                                    ))
                                }
                            } catch (_: Exception) {}
                            hourlyItems.forEach { item ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(item.time, style = MaterialTheme.typography.labelSmall)
                                    Text("${item.temp}°", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        if (hourly.getAsJsonArray("hourly").isJsonNull) {
                            Text("暂无小时预报数据", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Details grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("详细信息", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    val nowObj = (data["now"] as? com.google.gson.JsonObject)?.getAsJsonObject("now") ?: (data["now"] as? com.google.gson.JsonObject)
                    val air = data["air"]?.let { it as? com.google.gson.JsonObject }
                    val airNow = air?.getAsJsonObject("now")

                    val details = mutableListOf<Pair<String, String>>()
                    try {
                        nowObj?.let {
                            details.add("湿度" to (it.get("humidity")?.asString?.let { "$it%" } ?: "—"))
                            details.add("风速" to (it.get("windSpeed")?.asString?.let { "$it km/h" } ?: "—"))
                            details.add("风向" to (it.get("windDir")?.asString ?: "—"))
                            details.add("气压" to (it.get("pressure")?.asString?.let { "${it}hPa" } ?: "—"))
                            details.add("能见度" to (it.get("vis")?.asString?.let { "${it}km" } ?: "—"))
                        }
                        airNow?.let {
                            details.add("AQI" to (it.get("aqi")?.asString ?: "—"))
                            details.add("PM2.5" to (it.get("pm2p5")?.asString ?: "—"))
                            details.add("PM10" to (it.get("pm10")?.asString ?: "—"))
                        }
                    } catch (_: Exception) {}

                    Column {
                        details.chunked(2).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                row.forEach { (label, value) ->
                                    Column(modifier = Modifier.weight(1f).padding(4.dp)) {
                                        Text(label, style = MaterialTheme.typography.bodySmall)
                                        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    }
                                }
                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        if (details.isEmpty()) {
                            Text("暂无详细信息", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Life indices
        val indices = data["indices"]?.let { it as? com.google.gson.JsonObject }
        if (indices != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("生活指数", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val typeNames = mapOf("1" to "运动", "2" to "洗车", "3" to "穿衣", "5" to "紫外线", "9" to "晾晒")
                        val lifeItems = mutableListOf<WeatherLifeItem>()
                        try {
                            indices.getAsJsonArray("daily")?.forEach { idx ->
                                val obj = idx.asJsonObject
                                val type = obj.get("type")?.asString ?: ""
                                lifeItems.add(WeatherLifeItem(
                                    name = typeNames[type] ?: type,
                                    category = obj.get("category")?.asString ?: "--",
                                    advice = obj.get("text")?.asString ?: ""
                                ))
                            }
                        } catch (_: Exception) {}
                        if (lifeItems.isEmpty()) {
                            Text("暂无生活指数", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        } else {
                            lifeItems.forEach { item ->
                                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Row {
                                        Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(item.category, style = MaterialTheme.typography.bodySmall, color = WeatherBlue)
                                    }
                                    if (item.advice.isNotBlank()) {
                                        Text(item.advice, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settings
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text("和风天气设置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("API Host") },
                placeholder = { Text("xxxx.qweatherapi.com") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    prefs.edit().putString("api_host", host).putString("api_key", key).apply()
                    loadWeather(forceRefresh = true)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WeatherBlue)
            ) {
                Text("保存并测试")
            }
        }
    }
}

private data class WeatherDailyItem(
    val date: String,
    val textDay: String,
    val tempMax: String,
    val tempMin: String
)

private data class WeatherHourlyItem(
    val time: String,
    val temp: String
)

private data class WeatherLifeItem(
    val name: String,
    val category: String,
    val advice: String
)

private fun addSavedCity(list: MutableList<String>, prefs: android.content.SharedPreferences, city: String) {
    if (city in list) return
    list.add(0, city)
    if (list.size > 5) list.removeAt(list.size - 1)
    prefs.edit().putString("saved_cities", list.joinToString(",")).apply()
}

private fun formatLastUpdate(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.CHINA)
    return sdf.format(java.util.Date(timestamp))
}