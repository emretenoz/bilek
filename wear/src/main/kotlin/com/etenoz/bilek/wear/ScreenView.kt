package com.etenoz.bilek.wear

import android.content.Context
import android.graphics.*
import android.view.*
import com.etenoz.bilek.link.Session
import com.etenoz.bilek.protocol.*
import kotlin.math.hypot

data class Picture(val session:Session,val hello:Hello,val frame:Frame,val bitmap:Bitmap,val mode:String)

class ScreenView(context:Context):View(context) {
    var picture:Picture?=null
        set(value) {
            if (field!==value) { field=value; invalidate() }
        }
    var leave:()->Unit={}
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var drawn:Picture?=null
    private var start:Pair<Float,Float>?=null
    private var origin:Picture?=null
    private val slop=ViewConfiguration.get(context).scaledTouchSlop

    private var enlarged=false
    private var cx=.5f
    private var cy=.5f
    private var panX=0f
    private var panY=0f
    private var button=0
    private val dst=RectF()
    private fun viewport(p:Picture)=if (enlarged)
        zoom(width,height,p.frame.width,p.frame.height,cx,cy)
        else fit(width,height,p.frame.width,p.frame.height)
    private fun action(x:Float,y:Float,r:Viewport):Int {
        val (right,bottom)=r.exitCenter(width,height)
        return when {
        hypot(x-(width-right),y-(height-bottom))<width*.096f -> 1
        !enlarged && hypot(x-right,y-bottom)<width*.096f -> 2
        else -> 0
        }
    }

    override fun onDraw(canvas:Canvas) {
        val p=picture ?: return
        val r=viewport(p)
        canvas.drawColor(Color.BLACK)
        dst.set(r.left,r.top,r.left+r.width,r.top+r.height)
        canvas.drawBitmap(p.bitmap,null,dst,paint)
        val (right,bottom)=r.exitCenter(width,height)
        val x=width-right
        val y=height-bottom
        paint.color=Color.argb(215,12,42,46)
        canvas.drawCircle(x,y,width*.082f,paint)
        if (!enlarged) canvas.drawCircle(right,bottom,width*.082f,paint)
        paint.color=Color.rgb(151,232,203)
        paint.textAlign=Paint.Align.CENTER
        paint.textSize=width*.095f
        canvas.drawText(if(enlarged) "−" else "+",x,y+width*.032f,paint)
        if (!enlarged) {
            paint.textSize=width*.048f
            canvas.drawText("Çık",right,bottom+width*.016f,paint)
            paint.textSize=width*.039f
            canvas.drawText(if(p.mode=="Wi-Fi") "Wi-Fi" else "BT",x,(y-width*.105f).coerceAtLeast(width*.04f),paint)
            if (!p.hello.control) canvas.drawText("İzle",x,y+width*.135f,paint)
        }
        if (drawn!==p) {
            drawn=p
            p.session.send(Ack(p.frame.id))
        }
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        val p=drawn ?: return false
        val r=viewport(p)
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                button=action(e.x,e.y,r)
                origin=p
                start=r.point(e.x,e.y)
            }
            MotionEvent.ACTION_CANCEL -> origin=null
            MotionEvent.ACTION_POINTER_DOWN -> {
                origin=null
                panX=(e.getX(0)+e.getX(1))/2
                panY=(e.getY(0)+e.getY(1))/2
            }
            MotionEvent.ACTION_MOVE -> if (enlarged && e.pointerCount==2) {
                val x=(e.getX(0)+e.getX(1))/2
                val y=(e.getY(0)+e.getY(1))/2
                cx=(cx-(x-panX)/r.width).coerceIn(0f,1f)
                cy=(cy-(y-panY)/r.height).coerceIn(0f,1f)
                panX=x
                panY=y
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                val from=origin ?: return true
                origin=null
                if (from.session!==p.session || from.hello!=p.hello) return true
                if (button!=0) {
                    if (button==action(e.x,e.y,r)) {
                        if (button==2) leave()
                        else {
                            enlarged=!enlarged
                            cx=.5f
                            cy=.5f
                            invalidate()
                        }
                    }
                    return true
                }
                val a=start ?: return true
                if (!p.hello.control) return true
                val b=r.point(e.x.coerceIn(r.left,r.left+r.width),e.y.coerceIn(r.top,r.top+r.height)) ?: return true
                val distance=hypot((a.first-b.first)*r.width,(a.second-b.second)*r.height)
                val epoch=p.hello.epoch
                p.session.send(if(distance<slop) Tap(epoch,a.first,a.second)
                    else Swipe(epoch,a.first,a.second,b.first,b.second,(e.eventTime-e.downTime).coerceIn(60,2000).toInt()))
            }
        }
        return true
    }
}
