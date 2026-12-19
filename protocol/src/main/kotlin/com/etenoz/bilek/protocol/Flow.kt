package com.etenoz.bilek.protocol

import kotlin.math.hypot

data class Viewport(val left:Float,val top:Float,val width:Float,val height:Float) {
    fun exitCenter(w:Int,h:Int)=if (width>height) w*.5f to h*.875f else w*.875f to h*.5f
    fun point(x:Float,y:Float):Pair<Float,Float>? {
        val u=(x-left)/width
        val v=(y-top)/height
        return if (u in 0f..1f && v in 0f..1f) u to v else null
    }
}
fun fit(w:Int,h:Int,sourceWidth:Int,sourceHeight:Int):Viewport {
    val scale=minOf(w,h)/hypot(sourceWidth.toFloat(),sourceHeight.toFloat())
    val width=sourceWidth*scale
    val height=sourceHeight*scale
    return Viewport((w-width)/2,(h-height)/2,width,height)
}

fun zoom(w:Int,h:Int,sourceWidth:Int,sourceHeight:Int,cx:Float,cy:Float):Viewport {
    val scale=maxOf(w.toFloat()/sourceWidth,h.toFloat()/sourceHeight)
    val width=sourceWidth*scale
    val height=sourceHeight*scale
    return Viewport(w/2f-width*cx.coerceIn(0f,1f),h/2f-height*cy.coerceIn(0f,1f),width,height)
}

class Flow(private val wifi:Boolean) {
    val edge=if(wifi) 960 else 240
    @Synchronized fun waitMillis(now:Long):Long {
        if (next>now) return next-now
        return if (wifi) 8L else 35L
    }
    private val maxQuality=if(wifi) 75 else 35
    private val interval=if(wifi) 50L else 334L
    private var obsolete:Int?=null
    @Synchronized fun resetGeometry() {
        if (waiting!=null) obsolete=waiting
        waiting=null
        previous=null
        next=0L
    }
    private var waiting:Int?=null
    private var sent=0L
    private var next=0L
    private var stable=0
    private var previous:ByteArray?=null
    @Volatile var quality=maxQuality
        private set

    @Synchronized fun ready(now:Long)=waiting==null && now>=next
    @Synchronized fun expired(now:Long)=waiting!=null && now-sent>6000
    @Synchronized fun offer(id:Int,bytes:ByteArray,now:Long):Boolean {
        if (!ready(now)) return false
        next=now+interval*(1+(maxQuality-quality)/10)
        if (bytes.contentEquals(previous)) return false
        previous=bytes
        waiting=id
        sent=now
        return true
    }
    @Synchronized fun ack(id:Int,now:Long):Boolean {
        if (obsolete==id) { obsolete=null; return true }
        if (waiting!=id) return false
        waiting=null
        val delay=now-sent
        if (delay>interval*2) {
            quality=(quality-10).coerceAtLeast(maxQuality-20)
            stable=0
        } else if (delay<=interval) {
            if (++stable>=5) {
                quality=(quality+5).coerceAtMost(maxQuality)
                stable=0
            }
        } else stable=0
        return true
    }
}
