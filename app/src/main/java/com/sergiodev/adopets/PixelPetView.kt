package com.sergiodev.adopets
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
class PixelPetView(context: Context) : View(context) {
 var petType="cat"; set(value){field=value;invalidate()}
 var speed=1; set(value){field=value.coerceIn(0,2);invalidate()}
 var mood="idle"; set(value){field=value;invalidate()}
 var facing=1f; set(value){field=if(value<0f)-1f else 1f;invalidate()}
 var depth=1f; set(value){field=value.coerceIn(.78f,1.12f);invalidate()}
 private val paint=Paint().apply{isAntiAlias=false;isFilterBitmap=false}
 private val images=HashMap<String,Bitmap>(); private var frame=0
 private fun image(n:String)=images.getOrPut(n){context.assets.open("pets/$n").use{BitmapFactory.decodeStream(it)}?:error("Falta pets/$n")}
 private fun cell(b:Bitmap,i:Int,count:Int):Rect{val cw=b.width/count;val x=i.coerceIn(0,count-1)*cw;return Rect(x,0,if(i==count-1)b.width else x+cw,b.height)}
 private fun draw(c:Canvas,b:Bitmap,r:Rect,u:Float){val z=min(18f*u/r.width(),16f*u/r.height());val w=r.width()*z;val h=r.height()*z;c.drawBitmap(b,r,RectF((18f*u-w)/2,(18f*u-h)/2+.5f*u,(18f*u+w)/2,(18f*u+h)/2+.5f*u),paint)}
 private fun one(c:Canvas,n:String,u:Float){val b=image(n);draw(c,b,Rect(0,0,b.width,b.height),u)}
 private fun seq(c:Canvas,n:String,count:Int,div:Int,u:Float,rev:Boolean=false){val b=image(n);var i=(frame/div)%count;if(rev)i=count-1-i;draw(c,b,cell(b,i,count),u)}
 override fun onDraw(c:Canvas){super.onDraw(c);frame++;val u=(width.coerceAtMost(height)/20f).coerceAtLeast(1f);val bob=when(mood){"sleep"->sin(frame/17f)*.1f*u;"jump","play"->abs(sin(frame/3f))*.8f*u;"fly"->sin(frame/2.2f)*.65f*u;"walk"->abs(sin(frame/3f))*.18f*u;"run"->abs(sin(frame/2f))*.35f*u;else->sin(frame/11f)*.06f*u};c.save();c.scale(facing*depth,depth,width/2f,height/2f);c.translate((width-18f*u)/2,(height-18f*u)/2+bob);when(petType){"dog"->dog(c,u);"dragon"->dragon(c,u);else->cat(c,u)};c.restore();postInvalidateDelayed(when(speed){0->90L;2->30L;else->48L})}
 private fun cat(c:Canvas,u:Float){when(mood){"sleep"->one(c,"cat/gato-acostado-ojos-cerrados.png",u);"jump","play"->seq(c,"cat/gato-saltando-y-callendo.png",2,7,u);"walk","run","groom"->seq(c,"cat/gato-cansandose-y-acostandose.png",2,if(mood=="run")4 else 8,u);"rest"->one(c,"cat/acostado-modo-relajarse-en-espera.png",u);else->if((frame/42)%2==0)one(c,"cat/gato-parado-mirando-alfrente-1.png",u)else one(c,"cat/gato-parado-mirando-alfrente-2.png",u)}}
 private fun dog(c:Canvas,u:Float){when(mood){"sleep","rest"->one(c,"dog/perro1-quieto-sentado-tradicional.png",u);"jump","play","run"->seq(c,"dog/perro1-corriendo-lateral.png",4,if(mood=="run")4 else 7,u);"walk","fly"->seq(c,"dog/perro1-vista-trasera-caminando.png",4,7,u);"groom"->seq(c,"dog/perro1-frontal-sentado.png",3,12,u);else->if((frame/55)%2==0)one(c,"dog/perro1-quieto-sentado.png",u)else seq(c,"dog/perro1-frontal-sentado.png",3,18,u)}}
 private fun dragon(c:Canvas,u:Float){when(mood){"fly","run","walk","play"->seq(c,"dragon/dragon-lateral-derecha.png",4,if(mood=="fly")4 else 7,u);"sleep","rest"->seq(c,"dragon/dragon-espalda-animaciones.png",3,24,u);"jump","land"->seq(c,"dragon/dragon-frontal-animaciones.png",3,8,u,mood=="land");"groom"->seq(c,"dragon/dragon-lateral-izquierda.png",4,12,u);else->seq(c,"dragon/dragon-frontal-animaciones.png",3,20,u)}}
}