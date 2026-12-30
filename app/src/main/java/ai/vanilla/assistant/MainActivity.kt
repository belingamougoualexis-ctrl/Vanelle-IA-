package ai.vanilla.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val bg=Color(0xFF080D18); private val panel=Color(0xFF111B2B); private val cyan=Color(0xFF5DE1F2)
class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{VanillaApp()}} }
@Composable private fun VanillaApp(){ var listening by remember{mutableStateOf(false)};var prompt by remember{mutableStateOf("")};MaterialTheme(colorScheme=darkColorScheme(primary=cyan,background=bg,surface=panel)){Surface(Modifier.fillMaxSize(),color=bg){Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101E33),bg))).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("VANILLA",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp);Text("PERSONAL AI / SMART GLASSES",color=cyan,fontSize=10.sp)};Text("● READY",color=Color(0xFF7EF0B3),fontSize=11.sp)};Spacer(Modifier.height(45.dp));Box(Modifier.size(185.dp).background(Color(0xFF142C40),CircleShape),contentAlignment=Alignment.Center){Box(Modifier.size(140.dp).background(Color(0xFF1D4559),CircleShape),contentAlignment=Alignment.Center){Text("V",color=cyan,fontSize=72.sp,fontWeight=FontWeight.Light)}};Spacer(Modifier.height(24.dp));Text(if(listening)"I'M LISTENING" else "YOUR ASSISTANT IS READY",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold);Text("Voice • Vision • Translation • Knowledge",color=Color(0xFF8DA5BD),fontSize=12.sp);Spacer(Modifier.height(26.dp));Button(onClick={listening=!listening},colors=ButtonDefaults.buttonColors(containerColor=cyan),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth().height(56.dp)){Text(if(listening)"STOP LISTENING" else "START VOICE SESSION",color=bg,fontWeight=FontWeight.Bold)};Spacer(Modifier.height(18.dp));OutlinedTextField(value=prompt,onValueChange={prompt=it},modifier=Modifier.fillMaxWidth(),placeholder={Text("Ask Vanilla anything…")},singleLine=true,shape=RoundedCornerShape(16.dp));Spacer(Modifier.height(16.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Tile("◉","VISION","Camera AI",Modifier.weight(1f));Tile("↔","TRANSLATE","Languages",Modifier.weight(1f));Tile("⌁","VOICE","Hands-free",Modifier.weight(1f))};Spacer(Modifier.weight(1f));Text("LOCAL-FIRST • PRIVACY BY DESIGN",color=Color(0xFF526B84),fontSize=10.sp);Text("Foundation 0.1.0 — AI engines not connected",color=Color(0xFF526B84),fontSize=10.sp)}}}}
@Composable private fun Tile(icon:String,title:String,subtitle:String,modifier:Modifier=Modifier){Column(modifier.background(panel,RoundedCornerShape(14.dp)).padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(icon,color=cyan,fontSize=22.sp);Text(title,color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(subtitle,color=Color(0xFF8198B0),fontSize=9.sp)}}