
package `in`.hotelaries.menuassistant

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class MenuEntry(
    val name: String,
    val price: String
)

class MainActivity : ComponentActivity() {

    private var voiceCallback: ((String) -> Unit)? = null

    private val speechLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val spoken = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()

                if (!spoken.isNullOrBlank()) {
                    voiceCallback?.invoke(spoken)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                MenuAssistant(
                    startVoice = { callback ->
                        voiceCallback = callback

                        try {
                            val intent = Intent(
                                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                            ).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE,
                                    "hi-IN"
                                )
                                putExtra(
                                    RecognizerIntent.EXTRA_PROMPT,
                                    "Dish ka naam boliye"
                                )
                            }

                            speechLauncher.launch(intent)
                        } catch (_: Exception) {
                            callback("Voice service available nahi hai")
                        }
                    }
                )
            }
        }
    }
}

private val darkGreen = Color(0xFF174D38)
private val cream = Color(0xFFF7F4E9)
private val gold = Color(0xFFC49A45)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuAssistant(
    startVoice: ((String) -> Unit) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val prefs = remember {
        context.getSharedPreferences("hotel_menu_data", 0)
    }

    val hotels = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getString("hotels", null)

            if (saved == null) {
                add("Hotel Aries Pushkar")
                add("Hotel Mayur Palace Pushkar")
            } else {
                val array = JSONArray(saved)
                for (i in 0 until array.length()) {
                    add(array.getString(i))
                }
            }
        }
    }

    var selectedHotel by remember {
        mutableStateOf(
            prefs.getString("selected_hotel", "Hotel Aries Pushkar")
                ?: "Hotel Aries Pushkar"
        )
    }

    val menuItems = remember {
        mutableStateListOf<MenuEntry>().apply {
            val array = JSONArray(
                prefs.getString("menu_$selectedHotel", "[]") ?: "[]"
            )

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    MenuEntry(
                        obj.optString("name"),
                        obj.optString("price")
                    )
                )
            }
        }
    }

    var searchText by remember { mutableStateOf("") }
    var resultText by remember {
        mutableStateOf("Namaste! Dish ka naam boliye.")
    }
    var selectedItem by remember { mutableStateOf<MenuEntry?>(null) }

    var menuOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var addItemOpen by remember { mutableStateOf(false) }
    var manageMenuOpen by remember { mutableStateOf(false) }
    var addHotelOpen by remember { mutableStateOf(false) }
    var editHotelOpen by remember { mutableStateOf(false) }

    var newItemName by remember { mutableStateOf("") }
    var newItemPrice by remember { mutableStateOf("") }
    var newHotelName by remember { mutableStateOf("") }
    var editedHotelName by remember { mutableStateOf(selectedHotel) }

    fun saveMenu() {
        val array = JSONArray()

        menuItems.forEach { item ->
            val obj = JSONObject()
            obj.put("name", item.name)
            obj.put("price", item.price)
            array.put(obj)
        }

        prefs.edit()
            .putString("menu_$selectedHotel", array.toString())
            .apply()
    }

    fun saveHotels() {
        val array = JSONArray()
        hotels.forEach { array.put(it) }

        prefs.edit()
            .putString("hotels", array.toString())
            .apply()
    }

    fun loadHotelMenu(hotel: String) {
        selectedHotel = hotel

        prefs.edit()
            .putString("selected_hotel", hotel)
            .apply()

        menuItems.clear()

        val array = JSONArray(
            prefs.getString("menu_$hotel", "[]") ?: "[]"
        )

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            menuItems.add(
                MenuEntry(
                    obj.optString("name"),
                    obj.optString("price")
                )
            )
        }

        selectedItem = null
        searchText = ""
        resultText = "Selected: $hotel"
    }

    fun findItem(query: String) {
        searchText = query

        val cleanedQuery = query.trim()

        val found = menuItems.firstOrNull {
            it.name.contains(cleanedQuery, ignoreCase = true) ||
                cleanedQuery.contains(it.name, ignoreCase = true)
        }

        if (found != null) {
            selectedItem = found
            resultText = "${found.name} ka price ₹${found.price} hai."
        } else {
            selectedItem = null
            resultText = "Menu mein '$cleanedQuery' nahi mila."
        }
    }

    Scaffold(
        containerColor = cream,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Hotel Aries Menu Assistant",
                            color = darkGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )

                        Text(
                            selectedHotel,
                            color = darkGreen,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    Box {
                        TextButton(
                            onClick = { menuOpen = true }
                        ) {
                            Text(
                                "⋮",
                                fontSize = 28.sp,
                                color = darkGreen
                            )
                        }

                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                onClick = {
                                    menuOpen = false
                                    settingsOpen = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Add Menu Item") },
                                onClick = {
                                    menuOpen = false
                                    addItemOpen = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Manage Menu Items") },
                                onClick = {
                                    menuOpen = false
                                    manageMenuOpen = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cream
                )
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(Modifier.height(18.dp))

            Text(
                "MENU PRICE",
                color = darkGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = selectedItem?.let { "₹${it.price}" } ?: "₹ --",
                color = darkGreen,
                fontSize = 50.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(18.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(108.dp)
                            .background(
                                Color(0xFFECE8D9),
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🍛", fontSize = 52.sp)
                    }

                    Spacer(Modifier.width(16.dp))

                    Column {
                        Text(
                            selectedItem?.name ?: "Dish Name",
                            color = darkGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )

                        Text(
                            if (selectedItem == null)
                                "Dish yahan dikhegi"
                            else
                                "Hotel Menu Item",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                resultText,
                color = darkGreen,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    startVoice { spoken ->
                        findItem(spoken)
                    }
                },
                modifier = Modifier.size(112.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = darkGreen
                )
            ) {
                Text("🎙", fontSize = 46.sp)
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "Tap microphone and speak",
                color = darkGreen,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Type dish name to search") },
                singleLine = true
            )

            Button(
                onClick = { findItem(searchText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = darkGreen
                )
            ) {
                Text("Search Price")
            }
        }
    }

    // SETTINGS DIALOG

    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            title = { Text("Settings") },
            text = {
                Column {
                    Text(
                        "Hotel Management",
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            editedHotelName = selectedHotel
                            settingsOpen = false
                            editHotelOpen = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Edit Hotel Name")
                    }

                    OutlinedButton(
                        onClick = {
                            newHotelName = ""
                            settingsOpen = false
                            addHotelOpen = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Hotel")
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Switch Hotel",
                        fontWeight = FontWeight.Bold
                    )

                    hotels.forEach { hotel ->
                        TextButton(
                            onClick = {
                                loadHotelMenu(hotel)
                                settingsOpen = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (hotel == selectedHotel)
                                    "✓ $hotel"
                                else
                                    hotel
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { settingsOpen = false }
                ) {
                    Text("Close")
                }
            }
        )
    }

    // ADD HOTEL DIALOG

    if (addHotelOpen) {
        AlertDialog(
            onDismissRequest = { addHotelOpen = false },
            title = { Text("Add Hotel") },
            text = {
                OutlinedTextField(
                    value = newHotelName,
                    onValueChange = { newHotelName = it },
                    label = { Text("Hotel Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val hotel = newHotelName.trim()

                        if (hotel.isNotBlank() && !hotels.contains(hotel)) {
                            hotels.add(hotel)
                            saveHotels()
                        }

                        newHotelName = ""
                        addHotelOpen = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { addHotelOpen = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // EDIT HOTEL DIALOG

    if (editHotelOpen) {
        AlertDialog(
            onDismissRequest = { editHotelOpen = false },
            title = { Text("Edit Hotel Name") },
            text = {
                OutlinedTextField(
                    value = editedHotelName,
                    onValueChange = { editedHotelName = it },
                    label = { Text("Hotel Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val oldName = selectedHotel
                        val newName = editedHotelName.trim()

                        if (newName.isNotBlank() && newName != oldName) {
                            val index = hotels.indexOf(oldName)

                            if (index >= 0 && !hotels.contains(newName)) {
                                hotels[index] = newName

                                val oldMenu = prefs.getString(
                                    "menu_$oldName",
                                    "[]"
                                ) ?: "[]"

                                prefs.edit()
                                    .putString("menu_$newName", oldMenu)
                                    .remove("menu_$oldName")
                                    .putString("selected_hotel", newName)
                                    .apply()

                                selectedHotel = newName
                                saveHotels()
                            }
                        }

                        editHotelOpen = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editHotelOpen = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // MANAGE MENU ITEMS DIALOG

    if (manageMenuOpen) {
        AlertDialog(
            onDismissRequest = {
                manageMenuOpen = false
            },
            title = {
                Text("Manage Menu Items")
            },
            text = {
                if (menuItems.isEmpty()) {
                    Text("Abhi koi menu item add nahi hai.")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 400.dp)
                    ) {
                        items(menuItems.toList()) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        item.name,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("₹${item.price}")
                                }

                                TextButton(
                                    onClick = {
                                        menuItems.remove(item)
                                        saveMenu()

                                        if (selectedItem == item) {
                                            selectedItem = null
                                            resultText = "Item deleted."
                                        }
                                    }
                                ) {
                                    Text(
                                        "Delete",
                                        color = Color.Red
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        manageMenuOpen = false
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}
     
