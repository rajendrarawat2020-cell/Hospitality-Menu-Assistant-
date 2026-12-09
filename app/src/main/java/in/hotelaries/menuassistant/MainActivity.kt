package `in`.hotelaries.menuassistant
import android.app.Activity
import android.content.Intent
import android.provider.OpenableColumns
import java.util.zip.ZipInputStream
import android.icu.text.Transliterator
import android.graphics.Paint
import android.graphics.BitmapFactory
import android.net.Uri
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Dish(val name:String,val price:String,val category:String)
data class Change(val name:String,val old:String,val new:String,val date:String)

private val DEFAULT_ARIES_MENU_JSON = """{"Paneer Vegetables":{"Matar Paneer":200,"Paneer Butter Masala":200,"Palak Paneer":200,"Kadai Paneer":250,"Shahi Paneer":250,"Paneer Korma":290},"Aloo Vegetables":{"Jeera Aloo":130,"Aloo Matar":140,"Dum Aloo":180,"Aloo Chhola":180,"Aloo Gobhi":140,"Aloo Began":200},"Hot & Cold Drinks":{"Masala Tea":30,"Mint Tea":30,"Black Tea":30,"Lemon Tea":30,"Ginger Lemon Honey Tea":40,"Hot Milk":40,"Hot Chocolate":60,"Cold Coffee":80,"Milk Coffee":40,"Black Coffee":40,"Espresso Coffee":100,"Cappuccino Coffee":100,"Coffee Latte":100,"Cock / Sprite / Soda / Fanta":60,"Mineral Water":30,"Lemon Water":40,"Butter Milk":40},"Shake & Lassi":{"Plain Lassi":80,"Mango / Banana Lassi":150,"All Shake":150},"Breakfast":{"Continental Breakfast":200,"Spanish Breakfast":200,"Indian Breakfast":250,"Special Breakfast":250,"Poha":80,"Aloo Paratha":80,"Upma":100,"Chhola Bhatura":180,"Paneer Paratha":200,"Cheese Paratha":120,"Puri Bhaji":160,"Bread Pakora":90,"Veg. Cutlet":150,"Cheese Cutlet":200,"Samosa":80,"Butter Tikiya":70},"Soup":{"Tomato Soup":150,"Veg. Soup":150,"Mushroom Soup":180,"Creamy Veg. Soup":180,"Hot & Sour Soup":180,"Manchow Soup":200,"Minestrone Soup":200},"Porridge & Pancake":{"Plain Porridge":150,"Banana Porridge":180,"Mixed Fruit Porridge":200,"Chocolate Porridge":200,"Plain Pancake":120,"Lemon Pancake":140,"Banana Honey Pancake":180,"Chocolate Pancake":200,"Nutella Pancake":250,"Muesli with Fruit Curd & Honey":250,"Cornflakes with Fruit Milk":280,"Cornflakes with Fruit & Curd":200},"Snacks":{"Vegetable Pakoda":150,"Onion & Mushroom Pakoda":200,"Finger chips":150,"French Fry":150,"Paneer Pakoda":180,"Spinach Pakora":160,"Plain Mashed Potato":150,"Peanut Masala":140,"Honey Chilli Potato":200,"Mix Namkin Chaat":160},"Pizza":{"Classic Cheese Pizza":500,"Cheese & Garlic Pizza":500,"Margherita Pizza - Cheese & Tomato":500,"Onion Capsicum Pizza":500,"Vegetable Pizza":500,"Al Fanghi Pizza":500},"Chinese Food":{"Veg Chowmein":150,"Veg Fried Rice":140,"Mushroom Fried Rice":180,"Chilli Paneer":200,"Veg Manchurian":200,"Maggi":150},"Pasta":{"Cheese Tomato Sauce Pasta":200,"Vegetable Pasta":200,"Pasta with Mushroom":250,"White Veg. Pasta":200,"White Pasta":200,"Red Pasta":200},"Desserts":{"Rice Pudding":160,"Chocolate Ball":120,"Banana Filter":120,"Gulab Jamun":160,"Chocolate chapati":80,"Nutella Naan":150,"Fruit Custard":150,"Malpua (2 pcs)":160,"Chocolate Ice Cream":120,"Vanilla Ice Cream":120},"Salad":{"Green Salad":80,"Russian Salad":180,"Israeli Salad":180,"Greek Salad":180},"Curd & Papad":{"Plain Curd":80,"Veg. Raita":100,"Bundi Raita":100,"Roasted Papad":30,"Fried Papad":50,"Masala Papad":80,"Pineapple Raita":140},"Rice":{"Plain Rice":90,"Jeera Rice":100,"Veg. Pulao":150,"Veg. Biryani":180,"Curd Fried Rice":140},"Indian Bread":{"Plain Chapati":15,"Puri":15,"Butter Chapati":20,"Missi Chapati":80,"Plain Naan":70,"Butter Naan":80,"Garlic Naan":80,"Stuff Naan":100,"Cheese Naan":120,"Plain Paratha":50},"Indian Food":{"Dal Fried":130,"Dal Tadka":150,"Dal Makhani":250,"Dal Khichadi":150,"Mix Veg. Curry":150,"Gatta Curry":180,"Sev Tomato":180,"Chana Masala":200,"Bhindi Masala":200,"Stuff Tomato":200,"Stuff Capsicum":200,"Mushroom Matar":250,"Kashmiri Veg.":250,"Malai Kofta":290,"Veg. Kofta":250,"Shahi Kofta":290,"Kaju Curry":300,"Navratan Korma":250,"Bhaji":160}}"""

class MainActivity:ComponentActivity(){
 private var voice:((String)->Unit)?=null
 private val speech=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==RESULT_OK)r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let{voice?.invoke(it)}}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{
  MaterialTheme { Assistant(
   speak={cb->voice=cb;try{speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"en-IN");putExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED",true);putExtra("android.speech.extra.LANGUAGE_SWITCHING_ALLOWED",true);putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5);putExtra(RecognizerIntent.EXTRA_PROMPT,"Speak in Hindi or English / Hindi ya English mein dish ka naam boliye")})}catch(e:Exception){cb("Voice service unavailable")}},
   read={u->
    try {
     val display=contentResolver.query(u,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use { cur -> if(cur.moveToFirst()) cur.getString(0) else "" }.orEmpty()
     val ext=display.substringAfterLast('.', "").lowercase(Locale.ROOT)
     val raw=contentResolver.openInputStream(u) ?: throw Exception("File open nahi hua")
     when(ext) {
      "pdf" -> { com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(this); raw.use { stream -> val doc=com.tom_roush.pdfbox.pdmodel.PDDocument.load(stream); try { com.tom_roush.pdfbox.text.PDFTextStripper().getText(doc) } finally { doc.close() } } }
      "csv" -> raw.bufferedReader().use { it.readText().replace(",", "\t") }
      "docx", "xlsx" -> {
       val entries=mutableMapOf<String,String>()
       raw.use { input -> ZipInputStream(input).use { zip -> var entry=zip.nextEntry; while(entry!=null) { if(entry.name=="word/document.xml" || entry.name=="xl/sharedStrings.xml" || entry.name=="xl/worksheets/sheet1.xml") entries[entry.name]=zip.readBytes().toString(Charsets.UTF_8); zip.closeEntry(); entry=zip.nextEntry } } }
       val clean:(String)->String={ value -> value.replace(Regex("<[^>]+>"),"").replace("&amp;","&").replace("&lt;","<").replace("&gt;",">").replace("&quot;","\\\"").replace("&apos;","'") }
       if(ext=="docx") {
        val xml=entries["word/document.xml"] ?: throw Exception("DOCX document.xml missing")
        Regex("<w:p[ >].*?</w:p>",setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml).joinToString("\n") { para -> Regex("<w:t[^>]*>(.*?)</w:t>",setOf(RegexOption.DOT_MATCHES_ALL)).findAll(para.value).joinToString("") { clean(it.groupValues[1]) } }
       } else {
        val shared=entries["xl/sharedStrings.xml"]?.let { xml -> Regex("<si[ >].*?</si>",setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml).map { si -> Regex("<t[^>]*>(.*?)</t>",setOf(RegexOption.DOT_MATCHES_ALL)).findAll(si.value).joinToString("") { clean(it.groupValues[1]) } }.toList() }.orEmpty()
        val sheet=entries["xl/worksheets/sheet1.xml"] ?: throw Exception("Excel sheet missing")
        Regex("<row[ >].*?</row>",setOf(RegexOption.DOT_MATCHES_ALL)).findAll(sheet).joinToString("\n") { row -> Regex("<c([^>]*)>(.*?)</c>",setOf(RegexOption.DOT_MATCHES_ALL)).findAll(row.value).joinToString("\t") { cell -> val attrs=cell.groupValues[1]; val value=Regex("<v>(.*?)</v>",setOf(RegexOption.DOT_MATCHES_ALL)).find(cell.groupValues[2])?.groupValues?.get(1).orEmpty(); if(attrs.contains("t=" + '"' + "s" + '"')) shared.getOrNull(value.toIntOrNull() ?: -1).orEmpty() else if(attrs.contains("t=" + '"' + "inlineStr" + '"')) clean(cell.groupValues[2]) else value } }
       }
      }
      else -> throw Exception("PDF, XLSX, DOCX ya CSV file select karein")
     }
    } catch(e:Exception) { "IMPORT_ERROR: "+e.message }
   },
   pdf={u,t,lines->try{val d=PdfDocument();val perPage=36;val total=maxOf(1,(lines.size+perPage-1)/perPage);for(pageNo in 0 until total){val p=d.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo+1).create());val paint=Paint().apply{textSize=18f;isFakeBoldText=true};p.canvas.drawText(t,36f,45f,paint);paint.textSize=10f;p.canvas.drawText("Menu • Page "+(pageNo+1)+" / "+total,450f,45f,paint);paint.textSize=12f;paint.isFakeBoldText=false;var y=82f;lines.drop(pageNo*perPage).take(perPage).forEach{p.canvas.drawText(it.take(85),36f,y,paint);y+=19f};d.finishPage(p)};contentResolver.openOutputStream(u)?.use{d.writeTo(it)};d.close();"PDF saved"}catch(e:Exception){"PDF error: "+e.message}}
  ) }
 }}
}

@Composable
private fun DishPhoto(uri:String?,modifier:Modifier=Modifier){
 val ctx=androidx.compose.ui.platform.LocalContext.current
 val bitmap=remember(uri){if(uri.isNullOrBlank())null else runCatching{ctx.contentResolver.openInputStream(Uri.parse(uri))?.use{BitmapFactory.decodeStream(it)?.asImageBitmap()}}.getOrNull()}
 if(bitmap!=null) Image(bitmap=bitmap,contentDescription="Dish photo",modifier=modifier,contentScale=ContentScale.Crop)
}

private val green=Color(0xFF174D38)
private val ivory=Color(0xFFF7F4E9)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Assistant(speak:((String)->Unit)->Unit,read:(android.net.Uri)->String,pdf:(android.net.Uri,String,List<String>)->String){
 val ctx=androidx.compose.ui.platform.LocalContext.current
 val pref=remember{ctx.getSharedPreferences("hotel_menu_data",0)}
 // One-time import of the user's 150-item Hotel Aries menu. Existing entries and prices are preserved.
 remember{
  if(!pref.getBoolean("aries_menu_seeded_v1",false)){
   try{
    val menuObject=JSONObject(DEFAULT_ARIES_MENU_JSON)
    val existing=JSONArray(pref.getString("menu_Hotel Aries Pushkar","[]")?:"[]")
    val names=mutableSetOf<String>()
    for(i in 0 until existing.length())names.add(existing.getJSONObject(i).optString("name").trim().lowercase(Locale.ROOT))
    val categoryNames=mutableListOf<String>()
    val keys=menuObject.keys()
    while(keys.hasNext()){
     val category=keys.next();categoryNames.add(category)
     val items=menuObject.getJSONObject(category);val itemKeys=items.keys()
     while(itemKeys.hasNext()){
      val itemName=itemKeys.next()
      if(names.add(itemName.trim().lowercase(Locale.ROOT)))existing.put(JSONObject().put("name",itemName).put("price",items.getInt(itemName).toString()).put("category",category))
     }
    }
    val oldCats=JSONArray(pref.getString("cats_Hotel Aries Pushkar","[]")?:"[]")
    for(i in 0 until oldCats.length()){val old=oldCats.optString(i);if(old.isNotBlank()&&!categoryNames.contains(old))categoryNames.add(old)}
    val catsJson=JSONArray();categoryNames.forEach{catsJson.put(it)}
    pref.edit().putString("menu_Hotel Aries Pushkar",existing.toString()).putString("cats_Hotel Aries Pushkar",catsJson.toString()).putBoolean("aries_menu_seeded_v1",true).apply()
   }catch(e:Exception){android.util.Log.e("MenuAssistant","Initial menu import failed",e)}
  }
  true
 }
 val hotels=remember{mutableStateListOf<String>().apply{try{val a=JSONArray(pref.getString("hotels",null)?: """["Hotel Aries Pushkar","Hotel Mayur Palace Pushkar"]""");for(i in 0 until a.length())add(a.getString(i))}catch(e:Exception){add("Hotel Aries Pushkar")}}}
 var hotel by remember{mutableStateOf(pref.getString("selected_hotel","Hotel Aries Pushkar")?:"Hotel Aries Pushkar")}
 fun load(h:String):List<Dish>{val l=mutableListOf<Dish>();try{val a=JSONArray(pref.getString("menu_"+h,"[]")?:"[]");for(i in 0 until a.length()){val o=a.getJSONObject(i);l.add(Dish(o.optString("name"),o.optString("price"),o.optString("category","Uncategorized")))}}catch(e:Exception){};return l}
 val dishes=remember{mutableStateListOf<Dish>().apply{addAll(load(hotel))}}
 val cats=remember{mutableStateListOf<String>().apply{try{val a=JSONArray(pref.getString("cats_"+hotel,null)?: """["Breakfast","Main Course","Snacks","Beverages","Desserts","Uncategorized"]""");for(i in 0 until a.length())add(a.getString(i))}catch(e:Exception){add("Uncategorized")}}}
 val changes=remember{mutableStateListOf<Change>().apply{try{val a=JSONArray(pref.getString("history_"+hotel,"[]")?:"[]");for(i in 0 until a.length()){val o=a.getJSONObject(i);add(Change(o.optString("name"),o.optString("old"),o.optString("new"),o.optString("date")))}}catch(e:Exception){}}}
 fun save(){val a=JSONArray();dishes.forEach{a.put(JSONObject().put("name",it.name).put("price",it.price).put("category",it.category))};pref.edit().putString("menu_"+hotel,a.toString()).apply()}
 fun saveCats(){val a=JSONArray();cats.forEach{a.put(it)};pref.edit().putString("cats_"+hotel,a.toString()).apply()}
 fun saveHistory(){val a=JSONArray();changes.forEach{a.put(JSONObject().put("name",it.name).put("old",it.old).put("new",it.new).put("date",it.date))};pref.edit().putString("history_"+hotel,a.toString()).apply()}
 var page by remember{mutableStateOf("Home / Dashboard")}
 val pageStack=remember{mutableStateListOf<String>()}
 fun navigate(to:String){if(to!=page){pageStack.add(page);page=to}}
 var menuOpen by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}
 var output by remember{mutableStateOf("Namaste! Dish ka naam boliye.")}
 var found by remember{mutableStateOf<Dish?>(null)}
 var dialog by remember{mutableStateOf("")}
 var edit by remember{mutableStateOf<Dish?>(null)}
 var n by remember{mutableStateOf("")};var p by remember{mutableStateOf("")};var c by remember{mutableStateOf("Uncategorized")}
 var newCat by remember{mutableStateOf("")};var categoryEdit by remember{mutableStateOf<String?>(null)};var categoryName by remember{mutableStateOf("")};var newHotel by remember{mutableStateOf("")};var rename by remember{mutableStateOf(hotel)}
  var photoUri by remember{mutableStateOf<String?>(null)}
  fun photoKey(h:String,item:String)="dish_photo_"+h+"_"+item.trim().lowercase(Locale.ROOT)
  val photoPicker=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null){runCatching{ctx.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)};photoUri=u.toString()}}
 var notice by remember{mutableStateOf("")}
 fun search(s:String){
  val term=s.trim()
  query=term
  if(term.isBlank()){found=null;output="Pehle dish ka naam boliye ya type kijiye.";return}
  fun key(v:String):String{
   val latin=runCatching{Transliterator.getInstance("Devanagari-Latin; Latin-ASCII").transliterate(v)}.getOrDefault(v)
   return latin.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"),"")
  }
  fun distance(a:String,b:String):Int{
   if(a.isEmpty())return b.length
   if(b.isEmpty())return a.length
   var prev=IntArray(b.length+1){it}
   for(i in a.indices){val cur=IntArray(b.length+1);cur[0]=i+1;for(j in b.indices)cur[j+1]=minOf(cur[j]+1,prev[j+1]+1,prev[j]+if(a[i]==b[j])0 else 1);prev=cur}
   return prev[b.length]
  }
  val spoken=key(term)
  val match=dishes.map{dish->
   val saved=key(dish.name)
   val score=when{
    saved==spoken->1.0
    saved.contains(spoken)||spoken.contains(saved)->0.96
    else->1.0-distance(saved,spoken).toDouble()/maxOf(saved.length,spoken.length,1)
   }
   dish to score
  }.maxByOrNull{it.second}
  found=match?.takeIf{it.second>=0.72}?.first
  if(found!=null){output=found!!.name+" ka price ₹"+found!!.price+" hai."}
  else{n=term;p="";c=if(cats.contains("Uncategorized"))"Uncategorized" else cats.firstOrNull()?:"Uncategorized";output="'"+term+"' menu mein nahi mila. Naam check karke price daal kar add kar sakte hain.";dialog="notFound"}
 }
 fun switch(h:String){hotel=h;pref.edit().putString("selected_hotel",h).apply();dishes.clear();dishes.addAll(load(h));cats.clear();try{val a=JSONArray(pref.getString("cats_"+h,null)?: """["Breakfast","Main Course","Snacks","Beverages","Desserts","Uncategorized"]""");for(i in 0 until a.length())cats.add(a.getString(i))}catch(e:Exception){};changes.clear();try{val a=JSONArray(pref.getString("history_"+h,"[]")?:"[]");for(i in 0 until a.length()){val o=a.getJSONObject(i);changes.add(Change(o.optString("name"),o.optString("old"),o.optString("new"),o.optString("date")))}}catch(e:Exception){};found=null;pageStack.clear();page="Home / Dashboard";output="Selected: "+h}
 val importDoc=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null){val txt=read(u);if(txt.startsWith("PDF_ERROR:")||txt.startsWith("IMPORT_ERROR:"))notice=txt else{var added=0;var updated=0;txt.lines().forEach{line->val cols=line.split("\\t").map{it.trim()};var nm="";var price="";var category="Uncategorized";if(cols.size>=3&&cols.last().matches(Regex("[0-9]{1,6}"))){if(cols[0].lowercase(Locale.ROOT) !in listOf("category","item","name","dish","price")){category=cols[0].ifBlank{"Uncategorized"};nm=cols[1];price=cols[2]}};if(nm.isBlank()){val m=Regex("^(.{2,}?)\\s+(?:₹|Rs\\.?\\s*)?([0-9]{1,6})$").find(line.trim());if(m!=null){nm=m.groupValues[1].trim();price=m.groupValues[2]}};if(nm.isNotBlank()&&price.matches(Regex("[0-9]{1,6}"))){if(!cats.contains(category))cats.add(category);val idx=dishes.indexOfFirst{it.name.equals(nm,true)};if(idx<0){dishes.add(Dish(nm,price,category));added++}else if(dishes[idx].price!=price){val old=dishes[idx];changes.add(Change(old.name,old.price,price,SimpleDateFormat("dd MMM yyyy HH:mm",Locale.getDefault()).format(Date())));dishes[idx]=old.copy(price=price,category=category);updated++}}};save();saveCats();saveHistory();notice=added.toString()+" new items added, "+updated.toString()+" prices updated. Please review."};dialog="import"}}
 val exportDoc=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){u->if(u!=null){output=pdf(u,hotel,dishes.map{it.category+" | "+it.name+" | Rs. "+it.price});runCatching{val share=Intent(Intent.ACTION_SEND).apply{type="application/pdf";putExtra(Intent.EXTRA_STREAM,u);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)};ctx.startActivity(Intent.createChooser(share,"Share Menu PDF"))}.onFailure{output="PDF saved. Share manually from Files."}}}
 val backupDoc=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){u->if(u!=null)runCatching{val root=JSONObject().put("menu",JSONArray().also{a->dishes.forEach{a.put(JSONObject().put("name",it.name).put("price",it.price).put("category",it.category))}}).put("categories",JSONArray().also{a->cats.forEach{a.put(it)}});ctx.contentResolver.openOutputStream(u)?.use{it.write(root.toString(2).toByteArray())};output="Backup saved"}.onFailure{output="Backup error: "+it.message}}
 val restoreDoc=androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null)runCatching{val root=JSONObject(ctx.contentResolver.openInputStream(u)!!.bufferedReader().readText());dishes.clear();val a=root.getJSONArray("menu");for(i in 0 until a.length()){val o=a.getJSONObject(i);dishes.add(Dish(o.getString("name"),o.getString("price"),o.optString("category","Uncategorized")))};cats.clear();val b=root.optJSONArray("categories")?:JSONArray();for(i in 0 until b.length())cats.add(b.getString(i));save();saveCats();output="Backup restored"}.onFailure{output="Restore error: "+it.message}}
 BackHandler(enabled=true){if(dialog.isNotEmpty()){dialog=""}else if(pageStack.isNotEmpty()){page=pageStack.removeAt(pageStack.lastIndex)}else{(ctx as? Activity)?.finish()}}
 Scaffold(containerColor=ivory,topBar={TopAppBar(title={Column{Text("Menu Assistant",fontWeight=FontWeight.Bold,color=green,fontSize=18.sp);Text(hotel,fontSize=12.sp,color=green)}},navigationIcon={},actions={Box{IconButton(onClick={menuOpen=true}){Icon(Icons.Default.MoreVert,"More options",tint=green)};DropdownMenu(expanded=menuOpen,onDismissRequest={menuOpen=false}){listOf("Home / Dashboard","Manage Menu Items","Manage Categories","Import PDF","Export Menu PDF","Rate History","Backup & Restore","Switch Hotel").forEach{label->DropdownMenuItem(text={Text(label)},onClick={menuOpen=false;navigate(label);if(label=="Import PDF")importDoc.launch(arrayOf("application/pdf","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","application/vnd.openxmlformats-officedocument.wordprocessingml.document","text/csv"));if(label=="Export Menu PDF")exportDoc.launch(hotel+"-Menu.pdf")})}}}},colors=TopAppBarDefaults.topAppBarColors(containerColor=ivory))}){pad->
 when(page){
 "Home / Dashboard"->Column(Modifier.fillMaxSize().padding(pad).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("MENU PRICE",color=green,fontWeight=FontWeight.Bold);Text(found?.let{"₹"+it.price}?:"₹ --",fontSize=50.sp,fontWeight=FontWeight.ExtraBold,color=green);Card(Modifier.fillMaxWidth().height(120.dp)){Row(Modifier.fillMaxSize().padding(14.dp),verticalAlignment=Alignment.CenterVertically){DishPhoto(found?.let{pref.getString(photoKey(hotel,it.name),null)},Modifier.size(82.dp));Spacer(Modifier.width(16.dp));Column{Text(found?.name?:"Dish Name",fontWeight=FontWeight.Bold,fontSize=20.sp,color=green);Text(found?.category?:"Dish yahan dikhegi")}}};Spacer(Modifier.height(14.dp));Text(output,color=green);Button(onClick={speak{search(it)}},modifier=Modifier.size(106.dp),shape=CircleShape,colors=ButtonDefaults.buttonColors(containerColor=green)){Text("🎙",fontSize=44.sp)};Text("Tap microphone and speak",color=green);OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text("Type dish name")});Button(onClick={search(query)},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=green)){Text("Search Price")}}
 "Manage Menu Items"->Column(Modifier.fillMaxSize().padding(pad).padding(12.dp)){Button(onClick={edit=null;n="";p="";c=cats.firstOrNull()?:"Uncategorized";photoUri=null;dialog="dish"},colors=ButtonDefaults.buttonColors(containerColor=green)){Text("Add Menu Item")};LazyColumn{items(dishes.toList()){d->Row(Modifier.fillMaxWidth().padding(6.dp),verticalAlignment=Alignment.CenterVertically){DishPhoto(pref.getString(photoKey(hotel,d.name),null),Modifier.size(58.dp));Column(Modifier.weight(1f).padding(start=8.dp)){Text(d.name,fontWeight=FontWeight.Bold,color=green);Text(d.category+" • ₹"+d.price)};TextButton(onClick={edit=d;n=d.name;p=d.price;c=d.category;photoUri=pref.getString(photoKey(hotel,d.name),null);dialog="dish"}){Text("Edit")};TextButton(onClick={dishes.remove(d);pref.edit().remove(photoKey(hotel,d.name)).apply();save()}){Text("Delete",color=Color.Red)}}}}}
 "Manage Categories"->Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(newCat,{newCat=it},modifier=Modifier.weight(1f),label={Text("Category name")});Button(onClick={if(newCat.isNotBlank()&&!cats.contains(newCat.trim())){cats.add(newCat.trim());saveCats()};newCat=""}){Text("Add")}};cats.forEach{cat->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(cat,Modifier.weight(1f));TextButton(onClick={categoryEdit=cat;categoryName=cat;dialog="editCategory"}){Text("Edit")};TextButton(onClick={if(dishes.none{it.category==cat}){cats.remove(cat);saveCats()}else output="Category in use; edit its items first."}){Text("Delete")}}}}
 "Rate History"->if(changes.isEmpty()){Box(Modifier.fillMaxSize().padding(pad),contentAlignment=Alignment.Center){Text("Abhi tak koi rate change record nahi hua.",color=green)}}else LazyColumn(Modifier.fillMaxSize().padding(pad).padding(12.dp)){items(changes.reversed()){h->Card(Modifier.fillMaxWidth().padding(vertical=5.dp)){Column(Modifier.padding(12.dp)){Text(h.name,fontWeight=FontWeight.Bold,color=green);Text("₹"+h.old+"  →  ₹"+h.new,color=green);Text(h.date,fontSize=12.sp,color=green)}}}}
 "Backup & Restore"->Column(Modifier.fillMaxSize().padding(pad).padding(18.dp)){Button(onClick={backupDoc.launch(hotel+"-backup.json")},modifier=Modifier.fillMaxWidth()){Text("Create Backup")};OutlinedButton(onClick={restoreDoc.launch(arrayOf("application/json","text/*"))},modifier=Modifier.fillMaxWidth()){Text("Restore Backup")}}
 "Switch Hotel"->Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){hotels.forEach{h->OutlinedButton(onClick={switch(h)},modifier=Modifier.fillMaxWidth()){Text(h)}};Button(onClick={newHotel="";dialog="addHotel"},modifier=Modifier.fillMaxWidth()){Text("Add Hotel")};OutlinedButton(onClick={rename=hotel;dialog="rename"},modifier=Modifier.fillMaxWidth()){Text("Edit Hotel Name")}}
 "Import PDF"->Column(Modifier.padding(pad).padding(16.dp)){Button(onClick={importDoc.launch(arrayOf("application/pdf","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","application/vnd.openxmlformats-officedocument.wordprocessingml.document","text/csv"))}){Text("Choose PDF / Excel / Word")};Text(notice)}
 "Export Menu PDF"->Column(Modifier.padding(pad).padding(16.dp)){Button(onClick={exportDoc.launch(hotel+"-Menu.pdf")}){Text("Export PDF")}}
 }
 }
 if(dialog=="notFound")AlertDialog(onDismissRequest={dialog=""},title={Text("Item Menu Mein Nahi Hai")},text={Column{Text("'"+n+"' menu mein nahi mila. Is item ko add karne ke liye price aur category bhariye.");OutlinedTextField(p,{p=it},label={Text("Price (₹)")});var expandedNew by remember{mutableStateOf(false)};ExposedDropdownMenuBox(expanded=expandedNew,onExpandedChange={expandedNew=it}){OutlinedTextField(c,{c=it},readOnly=true,label={Text("Category")},modifier=Modifier.menuAnchor().fillMaxWidth());ExposedDropdownMenu(expanded=expandedNew,onDismissRequest={expandedNew=false}){cats.forEach{cat->DropdownMenuItem(text={Text(cat)},onClick={c=cat;expandedNew=false})}}}}},confirmButton={TextButton(onClick={val price=p.trim();if(n.isNotBlank()&&price.matches(Regex("[0-9]+"))){val item=Dish(n.trim(),price,c);dishes.add(item);save();found=item;output=item.name+" add ho gaya. Price ₹"+item.price;dialog=""}else output="Kripya valid price bhariye."}){Text("Add Item")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
 if(dialog=="dish")AlertDialog(onDismissRequest={dialog=""},title={Text(if(edit==null)"Add Menu Item" else "Edit Menu Item")},text={Column{OutlinedTextField(n,{n=it},label={Text("Item name")});OutlinedTextField(p,{p=it},label={Text("Price")});DishPhoto(photoUri,Modifier.size(112.dp));Row(verticalAlignment=Alignment.CenterVertically){Button(onClick={photoPicker.launch(arrayOf("image/*"))}){Text(if(photoUri==null)"Select Photo" else "Change Photo")};if(photoUri!=null)TextButton(onClick={photoUri=null}){Text("Remove")}};var expanded by remember{mutableStateOf(false)};ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it}){OutlinedTextField(c,{c=it},readOnly=true,label={Text("Category")},modifier=Modifier.menuAnchor().fillMaxWidth());ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){cats.forEach{cat->DropdownMenuItem(text={Text(cat)},onClick={c=cat;expanded=false})}}}}},confirmButton={TextButton(onClick={val old=edit;val priceOk=p.trim().matches(Regex("[0-9]+"));if(n.isNotBlank()&&priceOk){if(old==null)dishes.add(Dish(n.trim(),p.trim(),c))else{val i=dishes.indexOf(old);if(i>=0)dishes[i]=Dish(n.trim(),p.trim(),c);if(old.name.trim()!=n.trim()){val oldKey=photoKey(hotel,old.name);val newKey=photoKey(hotel,n.trim());val existingPhoto=photoUri?:pref.getString(oldKey,null);if(existingPhoto!=null)pref.edit().putString(newKey,existingPhoto).remove(oldKey).apply()};if(old.price!=p.trim()){changes.add(Change(n.trim(),old.price,p.trim(),SimpleDateFormat("dd MMM yyyy HH:mm",Locale.getDefault()).format(Date())));saveHistory()}};if(photoUri.isNullOrBlank())pref.edit().remove(photoKey(hotel,n.trim())).apply() else pref.edit().putString(photoKey(hotel,n.trim()),photoUri).apply();save();dialog=""}else output="Enter item name and valid whole-number price."}){Text("Save")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
 if(dialog=="editCategory")AlertDialog(onDismissRequest={dialog=""},title={Text("Edit Category")},text={OutlinedTextField(categoryName,{categoryName=it},label={Text("Category name")})},confirmButton={TextButton(onClick={val old=categoryEdit;val fresh=categoryName.trim();if(old!=null&&fresh.isNotBlank()&&(fresh==old||!cats.contains(fresh))){val idx=cats.indexOf(old);if(idx>=0)cats[idx]=fresh;for(i in dishes.indices){val d=dishes[i];if(d.category==old)dishes[i]=d.copy(category=fresh)};saveCats();save()};dialog=""}){Text("Save")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
 if(dialog=="addHotel")AlertDialog(onDismissRequest={dialog=""},title={Text("Add Hotel")},text={OutlinedTextField(newHotel,{newHotel=it},label={Text("Hotel name")})},confirmButton={TextButton(onClick={val h=newHotel.trim();if(h.isNotBlank()&&!hotels.contains(h)){hotels.add(h);val a=JSONArray();hotels.forEach{a.put(it)};pref.edit().putString("hotels",a.toString()).apply();switch(h)};dialog=""}){Text("Save")}})
 if(dialog=="rename")AlertDialog(onDismissRequest={dialog=""},title={Text("Edit Hotel Name")},text={OutlinedTextField(rename,{rename=it})},confirmButton={TextButton(onClick={val h=rename.trim();if(h.isNotBlank()&&h!=hotel&&!hotels.contains(h)){val idx=hotels.indexOf(hotel);if(idx>=0)hotels[idx]=h;pref.edit().putString("menu_"+h,pref.getString("menu_"+hotel,"[]")).putString("cats_"+h,pref.getString("cats_"+hotel,null)).putString("history_"+h,pref.getString("history_"+hotel,"[]")).remove("menu_"+hotel).remove("cats_"+hotel).remove("history_"+hotel).apply();val a=JSONArray();hotels.forEach{a.put(it)};pref.edit().putString("hotels",a.toString()).apply();switch(h)};dialog=""}){Text("Save")}})
 if(dialog=="import")AlertDialog(onDismissRequest={dialog=""},title={Text("PDF Import")},text={Text(notice)},confirmButton={TextButton(onClick={dialog="";page="Manage Menu Items"}){Text("Review Items")}})
}