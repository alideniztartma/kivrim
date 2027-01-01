package me.alideniz.kivrim

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

internal val Glide=CubicBezierEasing(0.2f,0.82f,0.22f,1f)

@Composable
internal fun BubbleIcon(tint:Color, modifier:Modifier=Modifier) {
    Canvas(modifier.size(24.dp)) {
        val u=size.minDimension/24
        val line=Stroke(width=1.8f*u,cap=StrokeCap.Round,join=StrokeJoin.Round,
            pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.75f*u,3.45f*u),0.3f*u))
        val bubble=Path().apply {
            moveTo(8.5f*u,20.4f*u)
            lineTo(3.25f*u,21.2f*u)
            lineTo(4.5f*u,16.6f*u)
            cubicTo(1.1f*u,10.8f*u,4.8f*u,2.9f*u,12.1f*u,2.9f*u)
            cubicTo(17.25f*u,2.9f*u,21.1f*u,6.9f*u,21.1f*u,12f*u)
            cubicTo(21.1f*u,18.5f*u,14.65f*u,22.8f*u,8.5f*u,20.4f*u)
        }
        drawPath(bubble,tint,style=line)
    }
}

@Composable
internal fun ChatHeader(
    name:String, stage:Stage, temporary:Boolean, hasMessages:Boolean, gpu:Boolean,
    menu:()->Unit, models:()->Unit, toggle:()->Unit, newChat:()->Unit
) {
    val idle=stage==Stage.EMPTY || stage==Stage.READY
    val showNew=hasMessages && !temporary
    val ink=MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().heightIn(min=62.dp),verticalAlignment=Alignment.CenterVertically) {
        IconButton(onClick=menu,modifier=Modifier.semantics { contentDescription="Menüyü aç" }) {
            Canvas(Modifier.size(23.dp)) {
                for(i in 0..1) drawRoundRect(ink,Offset(0f,size.height*(0.30f+0.36f*i)),
                    Size(size.width*(1f-0.35f*i),2.dp.toPx()),CornerRadius(3f))
            }
        }
        Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
            Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick=models)
                .heightIn(min=48.dp).padding(horizontal=10.dp,vertical=5.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(name,fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1,
                        overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f,fill=false))
                    Spacer(Modifier.width(7.dp))
                    Canvas(Modifier.size(10.dp)) {
                        val h=size.height
                        drawLine(Muted,Offset(0f,h*0.35f),Offset(h/2,h*0.8f),1.6.dp.toPx(),StrokeCap.Round)
                        drawLine(Muted,Offset(h/2,h*0.8f),Offset(h,h*0.35f),1.6.dp.toPx(),StrokeCap.Round)
                    }
                }
                val status=when {
                    stage==Stage.LOADING -> "Hazırlanıyor"
                    temporary && stage==Stage.GENERATING -> "Geçici · Yanıt yazıyor"
                    temporary -> "Geçici sohbet"
                    stage==Stage.GENERATING -> "Yanıt yazıyor"
                    stage==Stage.READY -> if(gpu) "Cihazda · GPU" else "Cihazda"
                    else -> ""
                }
                AnimatedContent(targetState=status,transitionSpec={
                    (fadeIn(tween(150))+slideInVertically(tween(190,easing=Glide)){it/3}) togetherWith
                        fadeOut(tween(100))
                },label="Sohbet durumu") { text ->
                    if(text.isNotEmpty()) Text(text,color=if(temporary) Mint else Muted,
                        maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=12.sp,lineHeight=16.sp)
                }
            }
        }
        AnimatedVisibility(showNew,enter=expandHorizontally(tween(230,easing=Glide))+fadeIn(),
            exit=shrinkHorizontally(tween(180,easing=Glide))+fadeOut()) {
            IconButton(onClick=newChat,enabled=idle,modifier=Modifier.semantics {contentDescription="Yeni sohbet"}) {
                Canvas(Modifier.size(22.dp)) {
                    val s=1.9.dp.toPx()
                    val c=if(idle) ink else Muted.copy(alpha=0.45f)
                    drawLine(c,Offset(center.x,2.dp.toPx()),Offset(center.x,size.height-2.dp.toPx()),s,StrokeCap.Round)
                    drawLine(c,Offset(2.dp.toPx(),center.y),Offset(size.width-2.dp.toPx(),center.y),s,StrokeCap.Round)
                }
            }
        }
        val interaction=remember { MutableInteractionSource() }
        val down by interaction.collectIsPressedAsState()
        val scale=animateFloatAsState(if(down) 0.86f else 1f,spring(0.72f,640f),label="Geçici sohbet düğmesi")
        val accent by animateColorAsState(if(temporary) Mint else ink,tween(160),label="Simge")
        val fill by animateColorAsState(if(temporary) Mint.copy(alpha=0.14f) else Color.Transparent,
            tween(160),label="Etkin durum")
        IconToggleButton(checked=temporary,onCheckedChange={toggle()},enabled=idle,interactionSource=interaction,
            modifier=Modifier.size(48.dp).graphicsLayer {
                scaleX=scale.value; scaleY=scale.value
            }.semantics {
                contentDescription=if(temporary) "Geçici sohbeti kapat" else "Geçici sohbet aç"
                stateDescription=if(temporary) "Açık" else "Kapalı"
            }) {
            Box(Modifier.size(42.dp).background(fill,CircleShape),contentAlignment=Alignment.Center) {
                BubbleIcon(if(idle) accent else accent.copy(alpha=0.48f))
            }
        }
    }
}

@Composable
internal fun ArrowIcon(down:Boolean=false) {
    val color=LocalContentColor.current
    Canvas(Modifier.size(23.dp).graphicsLayer { rotationZ=if(down) 180f else 0f }) {
        val u=size.minDimension/24f
        val line=2.15f*u
        val top=Offset(12f*u,4f*u)
        drawLine(color,top,Offset(12f*u,20f*u),line,StrokeCap.Round)
        drawLine(color,top,Offset(5f*u,11f*u),line,StrokeCap.Round)
        drawLine(color,top,Offset(19f*u,11f*u),line,StrokeCap.Round)
    }
}
