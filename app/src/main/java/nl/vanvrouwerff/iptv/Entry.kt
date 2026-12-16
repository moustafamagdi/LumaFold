package nl.vanvrouwerff.iptv
import android.app.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import nl.vanvrouwerff.iptv.data.settings.SourceConfig
import android.os.Bundle
import android.content.Intent
import android.widget.*
import nl.vanvrouwerff.iptv.player.PlayerActivity
import nl.vanvrouwerff.iptv.data.m3u.M3uParser

class Entry: androidx.activity.ComponentActivity(){
 lateinit var box:LinearLayout
 fun row(label:String, action:()->Unit){
    val primary=box.childCount<=2 && !label.startsWith("More")
    val density=resources.displayMetrics.density
    box.addView(Button(this).apply{
        text=label;isAllCaps=false;textSize=16f
        gravity=android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
        setPadding((20*density).toInt(),0,20,0)
        minHeight=(48*density).toInt()
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=(7*density).toInt()}
        fun style(focus:Boolean){
            background=android.graphics.drawable.GradientDrawable().apply{
                cornerRadius=14*density
                setColor(when{focus->0xfffafaff.toInt();primary->0xffff395b.toInt();else->0xff252e43.toInt()})
            }
            setTextColor(if(focus)0xff101627.toInt() else -1)
        }
        style(false)
        setOnFocusChangeListener { _,focused->style(focused) }
        setOnClickListener{action()}
    })
 }
 private var autoOpen=true
 private val accounts by lazy { Subscriptions(this) }
 override fun onCreate(state:Bundle?){
    super.onCreate(state)
    autoOpen=state==null
    box=LinearLayout(this).apply{orientation=1;setPadding(58,34,58,36)}
    setContentView(ScrollView(this).apply{addView(box);setBackgroundColor(0xff101627.toInt())})
 }
 override fun onSaveInstanceState(out:Bundle){out.putBoolean("opened",true);super.onSaveInstanceState(out)}
 override fun onResume(){
    super.onResume()
    lifecycleScope.launch {
        val current=IptvApp.get().settings.sourceConfig.first()
        if(!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))return@launch
        val launch=autoOpen
        autoOpen=false
        if(current!=null && accounts.all().none { it.second==current })runCatching { accounts.save(current) }
        if(launch && current!=null)library() else render(current)
    }
 }
 private fun library()=startActivity(Intent(this,MainActivity::class.java))
 private fun setup(id:String)=startActivity(Intent(this,MainActivity::class.java)
    .putExtra("edit_provider",true).putExtra("subscription",id))
 private fun render(current:SourceConfig?){
    box.removeAllViews()
    fun heading(textValue:String,size:Float=16f){
        box.addView(TextView(this).apply{text=textValue;textSize=size;setTextColor(0xff73e5ce.toInt());setPadding(14,18,0,12)})
    }
    heading("LumaFold    /    Subscriptions",24f)
    if(current!=null){
        heading("Last used   •   "+accounts.label(current))
        row("Open library"){library()}
        row("Edit subscription"){setup("edit")}
    }
    row("＋   Add subscription   ·   Xtream / M3U"){setup("new")}
    val others=accounts.all().filter { it.second!=current }
    if(others.isNotEmpty())heading("Saved subscriptions")
    for((id,source) in others){
        row(accounts.label(source)){
            AlertDialog.Builder(this).setTitle(accounts.label(source))
                .setItems(arrayOf("Open in settings to switch","Forget subscription")){_,i->
                    if(i==0)setup(id) else lifecycleScope.launch {
                        if(IptvApp.get().settings.parentalPin.first().isNotEmpty()){
                            Toast.makeText(this@Entry,"PIN protection is active",Toast.LENGTH_SHORT).show()
                        }else AlertDialog.Builder(this@Entry).setMessage("Forget this saved subscription?")
                            .setPositiveButton("Forget"){_,_->accounts.forget(id);render(current)}
                            .setNegativeButton("Cancel",null).show()
                    }
                }.show()
        }
    }
    row("More tools"){
        AlertDialog.Builder(this).setTitle("Tools").setItems(arrayOf("Local M3U playlist","Open video","HTTPS stream","Family report","Scene lab")){_,i->
            when(i){
                0->pick(2)
                1->pick(1)
                2->{val e=EditText(this);AlertDialog.Builder(this).setView(e).setPositiveButton("Play"){_,_->play(e.text.toString(),"Stream")}.show()}
                3->showFamilyReport(this,demo=true)
                4->play("asset:///lab.mp4","Lab")
            }
        }.show()
    }
 }

 fun pick(i:Int)=startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType(if(i==1)"video/*" else "*/*").addCategory(Intent.CATEGORY_OPENABLE),i)
 override fun onActivityResult(i:Int,r:Int,d:Intent?){
 super.onActivityResult(i,r,d)
 val u=d?.data?:return
 if(u.scheme!="content")return
 if(i==1){play(u.toString(),"Local");return}
 Thread{
 runCatching{
 val items=contentResolver.openInputStream(u)!!.bufferedReader().useLines{M3uParser.parse(it.take(50000)).filter{c->c.streamUrl?.startsWith("https://")==true}}
 runOnUiThread{AlertDialog.Builder(this).setTitle("HTTPS • ${items.size}").setItems(items.map{it.name}.toTypedArray()){_,k->play(items[k].streamUrl!!,items[k].name)}.show()}
 }.onFailure{runOnUiThread{Toast.makeText(this,"Import failed",0).show()}}
 }.start()
 }
 fun play(url:String,name:String){
 if(name=="Stream" && !url.startsWith("https://"))return
 val id="local-"+java.util.UUID.nameUUIDFromBytes(url.toByteArray())
 startActivity(Intent(this,PlayerActivity::class.java).putExtra("channel_id",id).putExtra("adhoc_ids",arrayOf(id)).putExtra("adhoc_urls",arrayOf(url)).putExtra("adhoc_names",arrayOf(name)).putExtra("adhoc_type","MOVIE"))
 }
}




