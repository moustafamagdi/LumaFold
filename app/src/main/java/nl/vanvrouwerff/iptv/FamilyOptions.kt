package nl.vanvrouwerff.iptv

import android.app.AlertDialog
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.*
import nl.vanvrouwerff.iptv.player.FilterKind

fun Context.px(n:Int)=(resources.displayMetrics.density*n).toInt()
fun Button.styleAction(primary:Boolean=false){
    isAllCaps=false
    textSize=16f
    minHeight=context.px(48)
    setPadding(context.px(16),0,context.px(16),0)
    layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=context.px(7) }
    fun render(focused:Boolean){
        background=GradientDrawable().apply{
            cornerRadius=context.px(13).toFloat()
            setColor(when{focused->0xff70e6d0.toInt(); primary->0xff3363d9.toInt();else->0xff223451.toInt()})
        }
        setTextColor(if(focused)0xff091324.toInt() else -1)
    }
    render(false)
    setOnFocusChangeListener { _,f->render(f) }
}

fun showCategories(context:Context,onDone:()->Unit={}){
    val prefs=context.getSharedPreferences("family",0)
    val kinds=FilterKind.values()
    val modes=listOf("Off","Standard","Sensitive")
    val list=ListView(context).apply { dividerHeight=0;isFocusable=true }
    val adapter=object:BaseAdapter(){
        override fun getCount()=kinds.size
        override fun getItem(position:Int)=kinds[position]
        override fun getItemId(position:Int)=position.toLong()
        override fun getView(position:Int,convertView:View?,parent:ViewGroup):View {
            val k=kinds[position]
            val mode=prefs.getInt("filter."+k.name,1).coerceIn(0,2)
            return LinearLayout(context).apply {
                gravity=android.view.Gravity.CENTER_VERTICAL
                setPadding(context.px(20),context.px(9),context.px(20),context.px(9))
                minimumHeight=context.px(52)
                addView(TextView(context).apply { text=k.label;textSize=16f;setTextColor(-1) },LinearLayout.LayoutParams(0,-2,1f))
                addView(TextView(context).apply {
                    text=modes[mode]
                    textSize=14f
                    setPadding(context.px(10),context.px(5),context.px(10),context.px(5))
                    setTextColor(when(mode){0->0xffc3cee1.toInt();1->0xff70e6d0.toInt();else->0xffffce83.toInt()})
                    background=GradientDrawable().apply{cornerRadius=context.px(9).toFloat();setColor(0xff102039.toInt())}
                })
            }
        }
    }
    list.adapter=adapter
    list.setOnItemClickListener { _,_,i,_->
        val key="filter."+kinds[i].name
        val states=if(i>=FilterKind.LANGUAGE.ordinal)2 else 3
        prefs.edit().putInt(key,(prefs.getInt(key,1)+1)%states).apply()
        adapter.notifyDataSetChanged()
    }
    AlertDialog.Builder(context).setTitle("Select a category to change its level")
        .setView(list).setPositiveButton("Done",null).setOnDismissListener { onDone() }
        .show()
    list.requestFocus()
}
