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

    override fun onDraw(canvas:Canvas) {
        val p=picture ?: return
        val r=fit(width,height,p.frame.width,p.frame.height)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(p.bitmap,null,RectF(r.left,r.top,r.left+r.width,r.top+r.height),paint)
        paint.color=Color.rgb(151,232,203)
        paint.textAlign=Paint.Align.CENTER
        paint.textSize=width*.044f
        val (x,y)=r.exitCenter(width,height)
        canvas.drawText(if(p.mode=="Wi-Fi") "Wi-Fi" else "BT",width-x,height-y,paint)
        if(!p.hello.control) canvas.drawText("İzle",width-x,height-y+width*.052f,paint)
        paint.textSize=width*.06f
        canvas.drawText("Çık",x,y+width*.02f,paint)
        if (drawn!==p) {
            drawn=p
            p.session.send(Ack(p.frame.id))
        }
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        val p=drawn ?: return false
        val r=fit(width,height,p.frame.width,p.frame.height)
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                origin=p
                start=r.point(e.x,e.y)
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> origin=null
            MotionEvent.ACTION_UP -> {
                val from=origin ?: return true
                origin=null
                if (from.session!==p.session || from.hello!=p.hello) return true
                val a=start
                if (a==null) {
                    val (x,y)=r.exitCenter(width,height)
                    if (hypot(e.x-x,e.y-y)<width*.12f) leave()
                    return true
                }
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
