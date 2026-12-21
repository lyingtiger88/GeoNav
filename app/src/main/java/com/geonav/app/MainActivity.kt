package com.geonav.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val Bg=Color(0xFF081426); private val Card=Color(0xFF111F34); private val Card2=Color(0xFF192A42)
private val Cyan=Color(0xFF00D9F5); private val Mint=Color(0xFF62D8C7); private val Muted=Color(0xFF9BAEC5); private val Txt=Color(0xFFF3F7FC)
class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{GeoNav()}} }
private enum class Tab(val label:String){ MAP("نقشه"), WEATHER("آب‌وهوا"), TRIP("برنامه سفر"), LIST("چک‌لیست") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun GeoNav(){
 var tab by rememberSaveable{mutableStateOf(Tab.MAP)}
 CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl){
  MaterialTheme(colorScheme=darkColorScheme(primary=Cyan,secondary=Mint,background=Bg,surface=Card,onBackground=Txt,onSurface=Txt)){
   Scaffold(containerColor=Bg,topBar={TopAppBar(title={Column{Text("GeoNav",fontWeight=FontWeight.ExtraBold,fontSize=21.sp);Text(tab.label,color=Muted,fontSize=11.sp)}},actions={IconButton(onClick={tab=Tab.WEATHER}){Icon(Icons.Filled.NotificationsNone,null,tint=Txt)}},colors=TopAppBarDefaults.topAppBarColors(containerColor=Bg))},
    bottomBar={NavigationBar(containerColor=Card){Tab.values().forEach{t->NavigationBarItem(selected=tab==t,onClick={tab=t},icon={Icon(when(t){Tab.MAP->Icons.Filled.Explore;Tab.WEATHER->Icons.Filled.Cloud;Tab.TRIP->Icons.Filled.Route;Tab.LIST->Icons.Filled.Checklist},null)},label={Text(t.label,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Cyan,selectedTextColor=Cyan,indicatorColor=Color(0xFF15384A),unselectedIconColor=Muted,unselectedTextColor=Muted))}}}
   ){p->Box(Modifier.fillMaxSize().padding(p)){when(tab){Tab.MAP->MapPage({tab=Tab.WEATHER},{tab=Tab.TRIP});Tab.WEATHER->WeatherPage();Tab.TRIP->TripPage();Tab.LIST->ChecklistPage()}}}
  }
 }
}

@Composable private fun MapPage(weather:()->Unit,trip:()->Unit){
 Column(Modifier.fillMaxSize().padding(horizontal=15.dp)){
  Surface(color=Card2,shape=RoundedCornerShape(17.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Filled.Search,null,tint=Cyan);Spacer(Modifier.width(10.dp));Text("جستجوی مکان یا آدرس",color=Muted,fontSize=13.sp)}}
  Spacer(Modifier.height(12.dp))
  Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp))){
   CityMap()
   Column(Modifier.align(Alignment.TopStart).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){MapPill(Icons.Filled.Layers,"لایه‌ها");MapPill(Icons.Filled.Terrain,"نمای سه‌بعدی")}
   Column(Modifier.align(Alignment.BottomEnd).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){MapButton(Icons.Filled.Add);MapButton(Icons.Filled.Remove);MapButton(Icons.Filled.MyLocation,true)}
   Surface(color=Color(0xEE102238),shape=RoundedCornerShape(16.dp),modifier=Modifier.align(Alignment.BottomStart).padding(12.dp).width(185.dp)){
    Column(Modifier.padding(12.dp)){Text("● موقعیت فعلی",color=Mint,fontSize=11.sp,fontWeight=FontWeight.Bold);Text("موقعیت‌یابی آماده است",color=Txt,fontSize=13.sp,fontWeight=FontWeight.SemiBold);Text("برای شروع، مقصد را انتخاب کنید",color=Muted,fontSize=10.sp)}
   }
  }
  Spacer(Modifier.height(12.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Tile(Icons.Filled.Route,"مسیریابی","انتخاب مقصد",Modifier.weight(1f),trip);Tile(Icons.Filled.Cloud,"آب‌وهوای مسیر","شرایط منطقه",Modifier.weight(1f),weather)}
  Spacer(Modifier.height(12.dp))
 }
}
@Composable private fun CityMap(){
 Canvas(Modifier.fillMaxSize().background(Color(0xFF15263A))){
  val w=size.width;val h=size.height;val block=Color(0xFF20364A);val road=Color(0xFF53677A)
  drawRect(Color(0xFF15263A))
  for(i in 0..5){val x=i*w/5f-25f;drawRoundRect(block,Offset(x,25f),Size(w/8,h*.25f),CornerRadius(18f));drawRoundRect(block,Offset(x+20,h*.61f),Size(w/9,h*.22f),CornerRadius(16f))}
  drawRoundRect(Color(0xFF24483F),Offset(w*.08f,h*.34f),Size(w*.25f,h*.18f),CornerRadius(28f))
  drawRoundRect(Color(0xFF24483F),Offset(w*.68f,h*.12f),Size(w*.23f,h*.19f),CornerRadius(24f))
  listOf(Path().apply{moveTo(0f,h*.28f);lineTo(w,h*.48f)},Path().apply{moveTo(w*.42f,0f);lineTo(w*.55f,h)},Path().apply{moveTo(0f,h*.76f);lineTo(w,h*.64f)},Path().apply{moveTo(w*.78f,0f);lineTo(w*.68f,h)}).forEach{drawPath(it,road,style=Stroke(17f,cap=StrokeCap.Round))}
  val route=Path().apply{moveTo(w*.18f,h*.78f);cubicTo(w*.32f,h*.70f,w*.26f,h*.54f,w*.48f,h*.50f);cubicTo(w*.65f,h*.47f,w*.59f,h*.29f,w*.82f,h*.22f)}
  drawPath(route,Cyan.copy(alpha=.2f),style=Stroke(17f,cap=StrokeCap.Round));drawPath(route,Cyan,style=Stroke(5f,cap=StrokeCap.Round))
  drawCircle(Cyan,8f,Offset(w*.18f,h*.78f));drawCircle(Color(0xFFFFB454),13f,Offset(w*.82f,h*.22f));drawCircle(Color.White,5f,Offset(w*.82f,h*.22f));drawCircle(Mint,8f,Offset(w*.50f,h*.48f))
 }
}
@Composable private fun MapPill(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String){Surface(color=Color(0xE8172A40),shape=RoundedCornerShape(13.dp)){Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=Cyan,modifier=Modifier.size(16.dp));Spacer(Modifier.width(6.dp));Text(label,color=Txt,fontSize=11.sp)}}}
@Composable private fun MapButton(icon:androidx.compose.ui.graphics.vector.ImageVector,active:Boolean=false){Surface(color=if(active)Color(0xFF0D5362)else Color(0xE8172A40),shape=CircleShape){Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Icon(icon,null,tint=if(active)Cyan else Txt)}}}
@Composable private fun Tile(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,sub:String,mod:Modifier,click:()->Unit){Surface(color=Card,shape=RoundedCornerShape(17.dp),modifier=mod.clickable{click()}){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(38.dp).background(Color(0xFF15384A),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Icon(icon,null,tint=Cyan)};Spacer(Modifier.width(8.dp));Column{Text(title,color=Txt,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(sub,color=Muted,fontSize=10.sp)}}}}

@Composable private fun WeatherPage(){
 LazyColumn(Modifier.fillMaxSize().padding(15.dp),verticalArrangement=Arrangement.spacedBy(13.dp),contentPadding=PaddingValues(bottom=20.dp)){
  item{Header("آب‌وهوای منطقه","گزارش موقعیت فعلی");Surface(color=Card,shape=RoundedCornerShape(23.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(19.dp)){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text("تهران، ایران",color=Txt,fontWeight=FontWeight.Bold,fontSize=17.sp);Text("دادهٔ نمایشی رابط کاربری",color=Muted,fontSize=10.sp)};Icon(Icons.Filled.WbCloudy,null,tint=Color(0xFFFFB454),modifier=Modifier.size(48.dp))}
   Row(verticalAlignment=Alignment.Bottom){Text("۲۴°",color=Txt,fontSize=54.sp,fontWeight=FontWeight.Light);Column(Modifier.padding(start=12.dp,bottom=8.dp)){Text("نیمه‌ابری",color=Txt);Text("احساس واقعی: ۲۶°",color=Muted,fontSize=11.sp)}}
   HorizontalDivider(color=Color(0xFF2A3B50));Spacer(Modifier.height(14.dp))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Metric(Icons.Filled.WaterDrop,"رطوبت","۴۸٪");Metric(Icons.Filled.Air,"باد","۱۲ km/h");Metric(Icons.Filled.Visibility,"دید","۱۰ km");Metric(Icons.Filled.Umbrella,"بارش","۱۰٪")}
  }}}
  item{Header("پیش‌بینی ساعتی","۲۴ ساعت آینده")}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("اکنون" to "۲۴°","۱۸:۰۰" to "۲۲°","۱۹:۰۰" to "۲۰°","۲۰:۰۰" to "۱۹°").forEachIndexed{i,v->Surface(color=if(i==0)Color(0xFF164255)else Card,shape=RoundedCornerShape(15.dp),modifier=Modifier.weight(1f)){Column(Modifier.padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(v.first,color=Muted,fontSize=10.sp);Icon(if(i<2)Icons.Filled.WbCloudy else Icons.Filled.NightsStay,null,tint=Color(0xFFFFB454),modifier=Modifier.padding(7.dp));Text(v.second,color=Txt,fontWeight=FontWeight.Bold)}}}}}
  item{Note("وضعیت داده‌ها","این صفحه فعلاً از دادهٔ نمونه استفاده می‌کند؛ اتصال سرویس هواشناسی هنوز انجام نشده است.")}
 }
}
@Composable private fun Metric(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String,value:String){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(icon,null,tint=Cyan,modifier=Modifier.size(19.dp));Text(value,color=Txt,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(label,color=Muted,fontSize=10.sp)}}

@Composable private fun TripPage(){
 var from by rememberSaveable{mutableStateOf("موقعیت فعلی")};var to by rememberSaveable{mutableStateOf("")};var date by rememberSaveable{mutableStateOf("۱۴۰۵/۱۰/۰۱")};var mode by rememberSaveable{mutableStateOf("خودرو")}
 LazyColumn(Modifier.fillMaxSize().padding(15.dp),verticalArrangement=Arrangement.spacedBy(13.dp),contentPadding=PaddingValues(bottom=22.dp)){
  item{Header("برنامه‌ریز سفر","مسیر و زمان‌بندی را مشخص کنید")}
  item{Surface(color=Card,shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   GeoField("مبدأ",from,{from=it},Icons.Filled.MyLocation);GeoField("مقصد",to,{to=it},Icons.Filled.Place);GeoField("تاریخ حرکت",date,{date=it},Icons.Filled.CalendarMonth)
   Text("وسیلهٔ سفر",color=Muted,fontSize=12.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("خودرو","پیاده","دوچرخه").forEach{FilterChip(selected=mode==it,onClick={mode=it},label={Text(it,fontSize=11.sp)},leadingIcon={Icon(when(it){"خودرو"->Icons.Filled.DirectionsCar;"پیاده"->Icons.Filled.DirectionsWalk;else->Icons.Filled.PedalBike},null,Modifier.size(16.dp))})}}
   Button(onClick={},modifier=Modifier.fillMaxWidth().height(49.dp),colors=ButtonDefaults.buttonColors(containerColor=Cyan,contentColor=Bg),shape=RoundedCornerShape(14.dp)){Icon(Icons.Filled.Route,null);Spacer(Modifier.width(8.dp));Text("ساخت برنامه سفر",fontWeight=FontWeight.Bold)}
  }}}
  item{Note("پیش‌نمایش سفر","پس از اتصال سرویس‌های نقشه و مسیریابی، مسیر جایگزین، توقف‌های میانی و زمان رسیدن در این بخش نمایش داده می‌شوند.")}
 }
}
@Composable private fun GeoField(label:String,value:String,onChange:(String)->Unit,icon:androidx.compose.ui.graphics.vector.ImageVector){Column{Text(label,color=Muted,fontSize=11.sp);OutlinedTextField(value=value,onValueChange=onChange,modifier=Modifier.fillMaxWidth(),singleLine=true,leadingIcon={Icon(icon,null,tint=Cyan)},placeholder={if(label=="مقصد")Text("نام شهر یا مکان را وارد کنید",fontSize=11.sp)},shape=RoundedCornerShape(13.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Cyan,unfocusedBorderColor=Color(0xFF34465D),focusedTextColor=Txt,unfocusedTextColor=Txt,focusedContainerColor=Card2,unfocusedContainerColor=Card2))}}

@Composable private fun ChecklistPage(){
 val tasks= remember{mutableStateListOf("بررسی وضعیت آب‌وهوا","لباس مناسب دما و بارندگی","شارژ تلفن و پاوربانک","مدارک شناسایی و مدارک خودرو","داروها و وسایل شخصی","آب و خوراکی مسیر","بررسی سوخت و وضعیت خودرو")}
 val done= remember{mutableStateListOf<Int>()};var newTask by rememberSaveable{mutableStateOf("")}
 LazyColumn(Modifier.fillMaxSize().padding(15.dp),verticalArrangement=Arrangement.spacedBy(11.dp),contentPadding=PaddingValues(bottom=22.dp)){
  item{Header("آماده‌سازی سفر","چک‌لیست قابل ویرایش");Surface(color=Card,shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(16.dp)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("پیشرفت آماده‌سازی",color=Txt,fontWeight=FontWeight.Bold);Text("${done.size} از ${tasks.size}",color=Cyan,fontWeight=FontWeight.Bold)};Spacer(Modifier.height(10.dp));LinearProgressIndicator(progress={if(tasks.isEmpty())0f else done.size.toFloat()/tasks.size},modifier=Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),color=Cyan,trackColor=Card2)}}}
  itemsIndexed(tasks){i,t->Surface(color=Card,shape=RoundedCornerShape(15.dp)){Row(Modifier.fillMaxWidth().clickable{if(done.contains(i))done.remove(i)else done.add(i)}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Checkbox(checked=done.contains(i),onCheckedChange={if(it)done.add(i)else done.remove(i)},colors=CheckboxDefaults.colors(checkedColor=Cyan,uncheckedColor=Muted,checkmarkColor=Bg));Text(t,color=if(done.contains(i))Muted else Txt,fontSize=13.sp,modifier=Modifier.weight(1f));Icon(if(done.contains(i))Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,null,tint=if(done.contains(i))Mint else Muted)}}}
  item{Surface(color=Card,shape=RoundedCornerShape(17.dp)){Column(Modifier.padding(13.dp)){Text("افزودن مورد جدید",color=Txt,fontWeight=FontWeight.Bold,fontSize=13.sp);Spacer(Modifier.height(8.dp));Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(value=newTask,onValueChange={newTask=it},modifier=Modifier.weight(1f),singleLine=true,placeholder={Text("مثلاً رزرو محل اقامت",fontSize=11.sp)},shape=RoundedCornerShape(12.dp));Spacer(Modifier.width(8.dp));IconButton(onClick={if(newTask.isNotBlank()){tasks.add(newTask.trim());newTask=""}},modifier=Modifier.background(Cyan,RoundedCornerShape(12.dp))){Icon(Icons.Filled.Add,null,tint=Bg)}}}}}
 }
}
@Composable private fun Header(title:String,sub:String){Column(Modifier.padding(top=5.dp,bottom=2.dp)){Text(title,color=Txt,fontSize=19.sp,fontWeight=FontWeight.Bold);Text(sub,color=Muted,fontSize=11.sp)}}
@Composable private fun Note(title:String,body:String){Surface(color=Card,shape=RoundedCornerShape(17.dp)){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.Top){Icon(Icons.Filled.Info,null,tint=Cyan);Spacer(Modifier.width(10.dp));Column{Text(title,color=Txt,fontWeight=FontWeight.SemiBold,fontSize=13.sp);Text(body,color=Muted,fontSize=11.sp,lineHeight=18.sp)}}}}
