package nl.vanvrouwerff.iptv
import android.app.*
import android.os.Bundle
import android.content.Intent
import android.widget.*
import nl.vanvrouwerff.iptv.player.PlayerActivity
import nl.vanvrouwerff.iptv.data.m3u.M3uParser

class Entry: androidx.activity.ComponentActivity(){
 val ar get()=false
 fun t(a:String,b:String)=if(ar)b else a
 lateinit var box:LinearLayout
 fun row(label:String, action:()->Unit){
 box.addView(Button(this).apply{text=label;isAllCaps=false;textSize=18f;setOnClickListener{action()}})
 }
 override fun onCreate(state:Bundle?){
 super.onCreate(state)
 box=LinearLayout(this).apply{orientation=1;setPadding(64,36,64,36);setBackgroundColor(0xff101a30.toInt())}
 setContentView(ScrollView(this).apply{addView(box);setBackgroundColor(0xff101a30.toInt())})
 box.addView(TextView(this).apply{text="LumaFold   /   "+t("Family cinema","سينما العائلة");textSize=27f;setTextColor(0xff54eac3.toInt())})
 box.addView(TextView(this).apply{text=t("Partial coverage only. Open Family during playback to mark scenes.","التغطية جزئية. افتح العائلة أثناء العرض لتحديد المشاهد.");textSize=17f;setPadding(0,12,0,18)})
 row("IPTV Library   •   Xtream / M3U"){startActivity(Intent(this,MainActivity::class.java))}
 row("Family Report   •   Try API"){showFamilyReport(this,demo=true)}
 row("Edit subscription"){startActivity(Intent(this,MainActivity::class.java).putExtra("edit_provider",true))}
 row(t("Scene lab   •   Synthetic video","تجربة المشاهد")){play("asset:///lab.mp4","Lab")}
 row(t("Open video","فتح فيديو")){pick(1)}
 row(t("Local M3U playlist","قائمة محلية")){pick(2)}
 row(t("HTTPS stream","رابط البث")){val e=EditText(this);AlertDialog.Builder(this).setView(e).setPositiveButton("OK"){_,_->play(e.text.toString(),"Stream")}.show()}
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



