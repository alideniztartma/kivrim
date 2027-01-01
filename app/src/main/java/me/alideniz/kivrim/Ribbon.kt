package me.alideniz.kivrim

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

/** Two fans of contour lines meet under the folded mark. Only layer transforms
 * change during the entrance. Drawing and path allocation stop during chat. */
@Composable
internal fun RibbonField(modifier:Modifier,temporary:Boolean) {
    val entry=remember { Animatable(0f) }
    LaunchedEffect(Unit) { entry.animateTo(1f,tween(750,easing=Glide)) }
    Box(modifier.graphicsLayer {
        alpha=entry.value
        scaleX=0.65f+0.35f*entry.value
        scaleY=0.22f+0.78f*entry.value
    }.drawWithCache {
        val w=size.width
        val h=size.height
        val color=if(temporary) Color(0xFF89BFAE) else Mint
        val wash=Brush.radialGradient(listOf(color.copy(alpha=.12f),Color.Transparent),
            center=Offset(w*.5f,h*.52f),radius=(h*.61f).coerceAtLeast(1f))
        val contours=List(25) { i ->
            val f=i/24f
            Path().apply {
                moveTo(0f,h*(.65f-.22f*f))
                cubicTo(w*.19f,h*(.74f-.92f*f),w*.20f,h*(.02f+1.03f*f),w*.41f,h*(.44f+.21f*f))
                moveTo(w*.59f,h*(.55f-.18f*f))
                cubicTo(w*.78f,h*(1.02f-.99f*f),w*.86f,h*(.15f+.67f*f),w,h*(.37f+.13f*f))
            }
        }
        val ink=Brush.horizontalGradient(0f to Color.Transparent,.15f to color.copy(alpha=.66f),
            .38f to color.copy(alpha=.1f),.5f to Color.Transparent,.62f to color.copy(alpha=.1f),
            .85f to color.copy(alpha=.66f),1f to Color.Transparent)
        val pen=Stroke(width=.74.dp.toPx(),cap=StrokeCap.Round)
        onDrawBehind {
            drawRect(wash)
            contours.forEachIndexed { i,path ->
                if(!temporary || i%3==0) drawPath(path,ink,alpha=.32f+.68f*i/24f,style=pen)
            }
        }
    })
}

@Composable
internal fun CodeGlyph(ink:Color,selected:Boolean) {
    Canvas(Modifier.size(38.dp).background(if(selected) Mint.copy(alpha=.12f) else Color.Transparent,
        RoundedCornerShape(12.dp)).padding(7.dp)) {
        val u=size.minDimension/24f
        val mark=Path().apply {
            moveTo(6*u,7*u); lineTo(1*u,12*u); lineTo(6*u,17*u)
            moveTo(15*u,4*u); lineTo(9*u,20*u)
            moveTo(18*u,7*u); lineTo(23*u,12*u); lineTo(18*u,17*u)
        }
        drawPath(mark,ink,style=Stroke(1.85f*u,cap=StrokeCap.Round,join=StrokeJoin.Round))
    }
}

@Composable
internal fun ModelSources(models:()->Unit,local:()->Unit) {
    Column(Modifier.widthIn(max=300.dp).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        for(download in listOf(true,false)) {
            val ink=if(download) Base else Color.White
            val label=if(download) "Hugging Face’ten indir" else "Telefondan GGUF seç"
            Surface(modifier=Modifier.testTag(if(download) "home-hub" else "home-local"),
                onClick=if(download) models else local,shape=RoundedCornerShape(19.dp),
                color=if(download) Mint else Color(0xFF1B1E1F),contentColor=ink,
                border=if(download) null else BorderStroke(1.dp,Color(0xFF34393A))) {
                Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(horizontal=18.dp,vertical=10.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Canvas(Modifier.size(21.dp)) {
                        val u=size.width/24f
                        val stroke=Stroke(width=u*1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round)
                        val path=Path().apply {
                            if(download) {
                                moveTo(12*u,3*u); lineTo(12*u,15*u)
                                moveTo(7*u,10*u); lineTo(12*u,15*u); lineTo(17*u,10*u)
                                moveTo(3*u,15*u); lineTo(3*u,20*u); lineTo(21*u,20*u); lineTo(21*u,15*u)
                            } else {
                                moveTo(2*u,5*u); lineTo(9*u,5*u); lineTo(12*u,8*u)
                                lineTo(22*u,8*u); lineTo(22*u,20*u); lineTo(2*u,20*u); close()
                                moveTo(2*u,11*u); lineTo(22*u,11*u)
                            }
                        }
                        drawPath(path,ink,style=stroke)
                    }
                    Text(label,Modifier.weight(1f).padding(horizontal=12.dp),fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                    Canvas(Modifier.size(11.dp)) {
                        val u=size.width
                        drawPath(Path().apply { moveTo(u*.25f,0f);lineTo(u*.75f,u*.5f);lineTo(u*.25f,u) },
                            ink,style=Stroke(1.7.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
                    }
                }
            }
        }
    }
}
