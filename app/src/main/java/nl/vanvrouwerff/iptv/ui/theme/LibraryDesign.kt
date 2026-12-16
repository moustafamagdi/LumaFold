package nl.vanvrouwerff.iptv.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import nl.vanvrouwerff.iptv.touchAction

val compactScreen:Boolean @Composable get()=LocalConfiguration.current.screenHeightDp<480
val gutter @Composable get()=if(compactScreen)20.dp else 44.dp

@Composable
fun BackChip(action:()->Unit){
    Surface(onClick=action,modifier=Modifier.touchAction(action).size(44.dp),
        shape=ClickableSurfaceDefaults.shape(CircleShape),
        colors=ClickableSurfaceDefaults.colors(containerColor=IptvPalette.SurfaceElevated,
            contentColor=Color.White,focusedContainerColor=IptvPalette.Accent,focusedContentColor=Color.White)){
        Icon(Icons.AutoMirrored.Filled.ArrowBack,"Back",modifier=Modifier.padding(10.dp))
    }
}

@Composable
fun CoverArt(seed:String,modifier:Modifier=Modifier){
    val colors=listOf(0xff3656bd,0xff217584,0xff6c48b6,0xff225891,0xff91465d)
    val tone=Color(colors[Math.floorMod(seed.hashCode(),colors.size)])
    Canvas(modifier){
        val w=size.width
        val h=size.height
        drawRect(Brush.linearGradient(listOf(IptvPalette.BackgroundLift,tone),Offset(0f,h),Offset(w,0f)))
        val center=Offset(w*.79f,h*.45f)
        val r=minOf(w*.19f,h*.44f)
        for(i in 1..6)drawCircle(Color.White.copy(alpha=.095f),r*(.65f+i*.29f),center,style=Stroke(r*.045f))
        val path=Path().apply{
            moveTo(center.x-r*.24f,center.y-r*.45f)
            lineTo(center.x+r*.48f,center.y)
            lineTo(center.x-r*.24f,center.y+r*.45f)
            close()
        }
        drawPath(path,Color.White.copy(alpha=.32f))
    }
}
