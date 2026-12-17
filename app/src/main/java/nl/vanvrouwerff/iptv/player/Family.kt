package nl.vanvrouwerff.iptv.player
import android.app.*
import nl.vanvrouwerff.iptv.px
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import nl.vanvrouwerff.iptv.data.Channel
import nl.vanvrouwerff.iptv.data.ContentType
import androidx.media3.common.text.CueGroup
import android.view.*
import android.widget.*
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import org.json.JSONArray

@androidx.media3.common.util.UnstableApi
class Family(val a:Activity):Player.Listener{
 val prefs=a.getSharedPreferences("family",0)
 val ar=false
 fun t(en:String,arabic:String)=if(ar)arabic else en
 val actions=t("Skip|Mute|Hide|Hide + mute|Warn","تخطي|كتم|إخفاء|إخفاء وكتم|تحذير").split("|")
 val cats=t("Nudity|Sex|Intimacy|Dialogue|Violence|Gore|Disturbing|Sexual violence|Profanity|Drugs|Alcohol|Smoking|Horror|Other","عري|جنس|حميمية|حوار|عنف|دماء|مزعج|عنف جنسي|ألفاظ|مخدرات|كحول|تدخين|رعب|أخرى").split("|")
 private val cover = SoftCover(a)
 val privacyLayer: View get() = cover
 private val latch = CoverLatch()
 private val clearance = VisualClearance()
 val isMasked: Boolean get() = latch.hidden
 private lateinit var badgeStyle:(Boolean)->Unit
 var badgeSelected=false
    private set
 val button=Button(a).apply {
    isFocusable=false
    isAllCaps=false;textSize=14f;minHeight=a.px(44);maxWidth=a.resources.displayMetrics.widthPixels/2
    setPadding(a.px(14),0,a.px(14),0);setOnClickListener{menu()}
    fun style(focus:Boolean){
        setTextColor(if(focus)0xff090f1e.toInt() else 0xffddf8ff.toInt())
        background=android.graphics.drawable.GradientDrawable().apply {
            cornerRadius=a.px(18).toFloat()
            setColor(if(focus)0xff70e6d0.toInt() else 0xe617243e.toInt())
        }
    }
    style(false);setOnFocusChangeListener{_,f->style(f || badgeSelected)}
    badgeStyle = ::style
 }
 val bar=object:View(a){
 override fun onDraw(c:android.graphics.Canvas){
 val d=p?.duration?:return
 if(d<=0)return
 val paint=android.graphics.Paint()
 for(s in timeline){
 paint.color=if(s.action==0)0xffffab53.toInt() else 0xff54eac3.toInt()
 val x=(s.start+offset)*width.toFloat()/d
 c.drawRect(x,0f,maxOf(x+4,(s.end+offset)*width.toFloat()/d),height.toFloat(),paint)
 }
 }
 }
 init{
 cover.onFirstDraw = {
    p?.let { q -> scans.drawn(q.currentPosition, q.volume == 0f) }
 }
 a.addContentView(bar,FrameLayout.LayoutParams(-1,7,Gravity.BOTTOM))
 a.addContentView(button,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.END).apply{topMargin=a.px(10);marginEnd=a.px(14)})
 }
 var p:ExoPlayer?=null
 var key=""
 var rows=listOf<Scene>()
 var community=listOf<Scene>()
 var timeline=listOf<Scene>()
 private val levels=FilterKind.values().associateWith { prefs.getInt("filter."+it.name,1) }.toMutableMap()
 private fun level(kind:FilterKind)=levels.getValue(kind)
 private var scans = ScanStats()
 private fun decision(score: FrameScores, future: Boolean): Float {
    val hit = score.hit(::level)
    scans.accept(score, future, android.os.SystemClock.elapsedRealtime(), hit)
    return if (hit == null) 0f else 1f
 }
 private fun allowed(scene:Scene)=sceneKind(scene.category)?.let { level(it)>0 } ?: true
 fun rebuild(){timeline=withCommunity(rows,community.filter(::allowed));bar.invalidate()}
 private fun categories(resume:Boolean){
    nl.vanvrouwerff.iptv.showCategories(a){
        for(k in FilterKind.values())levels[k]=prefs.getInt("filter."+k.name,1)
        resetSamples();rebuild();tick()
        if(resume)p?.play()
    }
 }
 var volume:Float?=null
 var enabled=prefs.getBoolean("enabled",true)
 private val ahead=LookAhead()
 private var reader:LocalScreen?=null
 private var source=""
 private var lastAhead=0L
 private fun stopAhead(){
    reader?.close();reader=null;ahead.clear();lastAhead=0
 }
 private var visual:LocalScreen?=null
 private var video:()->View?={null}
 private var vod=false
 private var status=""
 private var hold=0L
 private var cueUntil=0L
 private var nextSample=0L
 private var nextAhead=0L
 private var generation=0L
 private var rating=""
 private var ratingJob:Job?=null
 private var lookup:Job?=null
 private var autoLookup:()->Unit={}
 private fun resetSamples(){
    latch.clear()
    clearance.reset()
    nextAhead=0
    ahead.clear();lastAhead=0;status="";generation++;hold=0;cueUntil=0;nextSample=0
 }
 override fun onCues(cueGroup:CueGroup){
    cueUntil=if(enabled && level(FilterKind.LANGUAGE)>0 && vod && cueGroup.cues.any { flagged(it.text?.toString().orEmpty()) })
        (p?.currentPosition ?: 0L)+4500 else 0L
    tick()
 }
 private fun sample(q:ExoPlayer,now:Long){
    if(!vod || !enabled || !q.isPlaying || q.isCurrentMediaItemLive)return
    val current=generation
    val pos=q.currentPosition
    val target = if (now>=nextAhead && reader?.inFlight!=true && prefs.getBoolean("ahead",true) && source.isNotBlank() && q.isCurrentMediaItemSeekable)
        ahead.target(pos, q.bufferedPosition, q.duration, now) else null
    if (target != null) {
        // Faster previews when the decoder can keep up. Never queue concurrent reads.
        nextAhead = now + if (ahead.lead >= 5000 && level(FilterKind.FIGHT) > 0) 400 else 650
        val scanner=reader ?: LocalScreen(a.applicationContext).also { reader=it }
        scanner.ahead(source,target) { score ->
            if (current == generation && enabled && p === q) {
                val at = q.currentPosition
                if (score == null) {
                    scans.unavailable()
                    ahead.failed(android.os.SystemClock.elapsedRealtime())
                    reader?.close()
                    reader=null
                    lastAhead=0
                    status="Current scan · Retrying ahead"
                } else {
                    ahead.record(target, at, decision(score, true))
                    lastAhead=target
                    status=if (ahead.lead > 0) "Ahead +"+(ahead.lead/100)/10.0+"s" else "Late sample"
                    if (ahead.blocked(at)) tick()
                }
            }
        }
    }
    if (now < nextSample) return
    nextSample=now+650
    if (lastAhead != 0L && lastAhead <= pos) status="Scanning"
    // The earlier sample may have been the last one before an extraction outage.
    // While hidden, inspect the underlying surface even if this position was predicted.
    if (!latch.hidden && ahead.alreadyScanned(pos)) return
    val screen=visual ?: LocalScreen(a.applicationContext).also { visual=it }
    screen.sample(video()){ score, reason ->
        if(current==generation && enabled){
            if(lastAhead<=q.currentPosition+500)status=if(score==null)"Retrying capture" else "Scanning"
            if(score==null) scans.unavailable(reason)
            val result = score?.let { decision(it, false) }
            if (result != null) clearance.sampled(pos, result > 0f)
            hold=visualHold(result,q.currentPosition,hold)
            if (hold > q.currentPosition) tick()
        }
    }
 }
 var mark=-1L
 var offset=0L
 var pad=0L
 var last=-1L
 var seeking=false
 var revealAt=0L
 var count=0
 var active=false
 private var lastNotice=""
 private var visibleUntil=0L
 var controlsHint=false
 fun focusBadge(){
    reveal()
    badgeSelected=true
    badgeStyle(true)
    button.text="OK   ·   Family menu"
 }
 fun releaseBadge(){
    controlsHint=false
    badgeSelected=false
    badgeStyle(false)
    reveal()
 }
 fun reveal(){ visibleUntil=android.os.SystemClock.elapsedRealtime()+4000;button.visibility=View.VISIBLE }
 val loop=object:Runnable{override fun run(){tick();if(p!=null)button.postDelayed(this,90)}}
 fun stop(){
 stopAhead();ratingJob?.cancel();rating="";lookup?.cancel();autoLookup={};resetSamples();visual?.close();visual=null;video={null};status=""
 seeking=false;revealAt=0;button.removeCallbacks(loop);p?.removeListener(this);restore();p=null
 }
 fun bind(player:ExoPlayer,url:String,item:Channel,seriesName:String?,surface:()->View?){
 val title=item.name
 val movie=item.type==ContentType.MOVIE
 stop();releaseBadge();scans=ScanStats();reveal();p=player;key=movieKey(url)
 community=if(movie && !prefs.getBoolean(communityKey(url,title)+"off",false))runCatching{decode(prefs.getString(communityKey(url,title),"[]")!!)}.getOrDefault(emptyList()) else emptyList()
 source=if(url.startsWith("content://") || (url.startsWith("http") &&
    android.net.Uri.parse(url).path?.substringAfterLast('.')?.lowercase() in listOf("mp4","mkv","mov","m4v","webm")))url else ""
 video=surface
 vod=item.type!=ContentType.TV
 val planKey=communityKey(url,title)
 autoLookup={
    if(vod && rating.isBlank()){
        ratingJob=(a as PlayerActivity).lifecycleScope.launch {
            val value=withContext(Dispatchers.IO){
                familyRatings.lookup(!movie,if(movie)title else seriesName ?: title)
            }
            if(value!=null && enabled && isActive){
                rating=value
                Toast.makeText(a,value+" • General rating only",Toast.LENGTH_LONG).show()
            }
        }
    }
    if(movie && community.isEmpty() && !prefs.getBoolean(planKey+"off",false)){
        lookup=(a as PlayerActivity).lifecycleScope.launch {
            val plan=try { withContext(Dispatchers.IO){ providerPlan(item.id,title,url) } }
                catch(e:CancellationException){throw e}
                catch(_:Exception){null}
            if(plan!=null && isActive && enabled && p===player){
                community=plan.rows
                if(!prefs.contains("pad"))pad=350
                rebuild();tick()
            }
        }
    }
 }
 if(enabled)autoLookup()
 mark=-1;last=-1;count=0;active=false
 offset=prefs.getLong(key+"o",0);pad=prefs.getLong("pad",0)
 rows=decode(prefs.getString(key,if(url=="asset:///lab.mp4") """[[5000,10000,0,"Demo",3,40000],[14000,19000,3,"Demo",3,40000],[24000,28000,1,"Demo",3,40000]]""" else "[]")!!)
 if(url=="asset:///lab.mp4" && !prefs.contains(key))save(rows)
 if(community.isNotEmpty() && !prefs.contains("pad"))pad=350
 rebuild();player.addListener(this);button.post(loop)
 }
 fun decode(raw:String):List<Scene>{
 val arr=JSONArray(raw);require(arr.length()<=2000)
 return List(arr.length()){i->val r=arr.getJSONArray(i)
 Scene(r.getLong(0),r.getLong(1),r.getInt(2),r.getString(3),r.getInt(4),r.getLong(5)).also{
 require(it.start in 0..86400000L && it.end in 0..86400000L && it.action in 0..4 && it.category.length<=60 && it.duration in 0..86400000L && it.severity in 1..5)
 }}
 }
 fun save(list:List<Scene>){
 rows=list.sortedBy{it.start}
 prefs.edit().putString(key,JSONArray(rows.map{listOf(it.start,it.end,it.action,it.category,it.severity,it.duration)}).toString()).apply()
 rebuild();last=-1;tick()
 }
 fun restore(){volume?.let{p?.volume=it};volume=null;latch.clear();cover.reset()}
 override fun onEvents(player:Player,events:Player.Events){tick();bar.invalidate()}
 override fun onPositionDiscontinuity(oldPosition:Player.PositionInfo,newPosition:Player.PositionInfo,reason:Int){
 resetSamples()
 if(reason==Player.DISCONTINUITY_REASON_SEEK && newPosition.positionMs<last && oldPosition.positionMs>=last)last=-1
 tick()
 }
 fun tick(){
 val q=p?:return
 val pos=q.currentPosition
 val now=android.os.SystemClock.elapsedRealtime()
 if(!q.playWhenReady)visibleUntil=now+4000
 button.visibility=if(badgeSelected || now<visibleUntil || !q.playWhenReady)View.VISIBLE else View.GONE
 if(!enabled || q.playbackState==Player.STATE_ENDED || q.playbackState==Player.STATE_IDLE)seeking=false
 if(seeking){
    if(q.playbackState!=Player.STATE_READY)revealAt=0
    else if(revealAt==0L)revealAt=now+250
    else if(now>=revealAt)seeking=false
 }
 // Allow two controller ticks for the opaque layer to reach the display.
 val lead = (180 * q.playbackParameters.speed).toLong().coerceIn(90, 450)
 val e=if(enabled)evaluate(if(q.isCurrentMediaItemLive)rows else timeline,pos,q.duration,offset,pad,q.isCurrentMediaItemSeekable && !q.isCurrentMediaItemLive,lead) else Effect()
 sample(q,now)
 val predicted=enabled && ahead.blocked(pos)
 val block=enabled && clearance.protect(pos, pos<hold || predicted)
 val speech=enabled && pos<cueUntil
 val jump=e.seek>pos && last!=e.seek
 if(jump){seeking=true;revealAt=0}
 val hit=e.mute||e.cover||e.seek>pos
 if(hit&&!active)count++
 active=hit
 val hide = block || seeking || e.cover || e.seek > pos
 val silence = block || seeking || e.mute || e.seek > pos
 if(!enabled || q.playbackState==Player.STATE_ENDED || q.playbackState==Player.STATE_IDLE) latch.clear()
 else latch.update(pos, hide, silence)
 cover.showMask(latch.hidden, if (latch.hidden) video() else null, now)
 if(silence||speech||latch.muted){if(volume==null)volume=q.volume;if(q.volume!=0f)q.volume=0f}
 else{volume?.let{q.volume=it};volume=null}
 scans.cover(predicted,pos,cover.visibility==View.VISIBLE && q.volume==0f)
 if(e.warning.isNotEmpty() && e.warning!=lastNotice && enabled)reveal()
 lastNotice=e.warning
 bar.visibility=button.visibility
 if(button.visibility==View.VISIBLE){
 val summary=when {
    !enabled -> "Filters off"
    block -> "Visual block"
    speech -> "Subtitle mute"
    e.warning.isNotEmpty() -> e.warning
    community.isNotEmpty() && q.duration>0 && kotlin.math.abs(q.duration-community.first().duration)>2000 -> "Version mismatch"
    timeline.isEmpty() -> "No timestamps"
    else -> "Partial · $count/${timeline.size}"
 }
 val label=if(badgeSelected)"OK   ·   Family menu" else if((controlsHint || vod) && !button.isInTouchMode)"↑ Family  ·  $summary" else "Family  ·  $summary"
 if(button.text.toString()!=label)button.text=label
 }
 if(jump){last=e.seek;q.seekTo(last)}
 }
 fun menu(){
 val q=p?:return
 val now=q.currentPosition
 val resume=q.playWhenReady
 q.pause()
 val previews=community.filter { it.action==0 && allowed(it) }
 val prefetch=prefs.getBoolean("ahead",true)
 val supported=vod && !q.isCurrentMediaItemLive
 val captured=android.os.SystemClock.elapsedRealtime()
 val summary=scans.summary(enabled,supported,captured)
 val host=a as PlayerActivity
 val output=if(host.compatibilityVideo) "TV mode" else "Standard"
 val report=scans.report(enabled,supported,captured,level(FilterKind.FIGHT),status) +
    (if (supported && enabled && prefetch) "\nLook-ahead · up to 8s · 3s early cover" else "") +
    (if (supported) "\nVideo output · $output" + (if(host.outputChoice==VideoOutput.AUTO) " (Auto)" else " (Saved)") else "")
 val choices=listOf("AI diagnostics   ·   "+summary,if(enabled)t("Disable filters everywhere","تعطيل") else t("Enable filters everywhere","تفعيل"),t("Mark start","تحديد البداية"),t("Mark end & edit","تحديد النهاية وتحرير"),t("Add interval","إضافة فترة"),t("Offset / padding","الإزاحة والهامش"),t("Export JSON","تصدير"),t("Import JSON","استيراد"),if(prefetch)"Disable look-ahead • uses extra data" else "Enable look-ahead • uses extra data")+rows.map{"${stamp(it.start)} – ${stamp(it.end)}  ${it.category} • ${actions[it.action]}"} + previews.map { "Preview skip • ${stamp(it.start)} • ${it.category}" }
 AlertDialog.Builder(a).setTitle((if(enabled && rating.isNotBlank())rating+"\n" else "")+"Family   ·   "+stamp(now).substringBefore(".")+(if(mark>=0)"   Start "+stamp(mark).substringBefore(".") else "")+"\n"+(if(enabled)listOf(status,"Partial coverage").filter{it.isNotBlank()}.joinToString("  ·  ") else "Filtering off")).setItems(choices.toTypedArray()){_,index->
 val i=index-1
 when(i){
 -1 -> AlertDialog.Builder(a)
    .setTitle("AI diagnostics")
    .setMessage(report)
    .apply {
        if (supported && q.currentMediaItem?.localConfiguration?.drmConfiguration == null && q.videoFormat?.drmInitData == null) {
            setNegativeButton("Video output") { _, _ ->
                val modes = VideoOutput.values()
                AlertDialog.Builder(a)
                    .setTitle("Movies and series · This device")
                    .setSingleChoiceItems(modes.map { it.title }.toTypedArray(), host.outputChoice.ordinal) { dialog, index ->
                        dialog.dismiss()
                        val previous = host.compatibilityVideo
                        host.selectOutput(modes[index])
                        if (previous != host.compatibilityVideo) {
                            resetSamples()
                            stopAhead()
                            visual?.close()
                            visual=null
                            scans=ScanStats()
                        }
                        if (resume) q.play()
                    }
                    .setNegativeButton("Cancel") { _, _ -> if (resume) q.play() }
                    .setOnCancelListener { if (resume) q.play() }
                    .show()
            }
        }
    }
    .setPositiveButton("Done") { _, _ -> if(resume)q.play() }
    .setNeutralButton("Filter categories") { _, _ -> categories(resume) }
    .setOnCancelListener { if(resume)q.play() }.show()
 0->{
    enabled=!enabled
    prefs.edit().putBoolean("enabled",enabled).apply()
    resetSamples()
    if(enabled)autoLookup() else {
        stopAhead();ratingJob?.cancel();lookup?.cancel();visual?.close();visual=null;status=""
    }
    tick()
 }
 1->mark=now
 2,3->edit(-1,Scene(if(i==2&&mark>=0)mark else now,if(i==2)now else now+5000,0,cats.last(),3,q.duration.coerceAtLeast(0)))
 4->settings()
 5,6->(a as PlayerActivity).file(i,key)
 7->{
    prefs.edit().putBoolean("ahead",!prefetch).apply()
    resetSamples();stopAhead();status=""
    if(resume)q.play()
 }
 else->if(i-8<rows.size)edit(i-8,rows[i-8]) else {
     val scene=previews[i-8-rows.size]
     if(q.isCurrentMediaItemSeekable && !q.isCurrentMediaItemLive){
         q.seekTo((scene.start+offset-pad-5000).coerceAtLeast(0))
         q.play()
     } else if(resume)q.play()
 }
 }
 if(i in 0..1 && resume)q.play()
 }.setNeutralButton("Filter categories"){_,_->categories(resume)}.setOnCancelListener{if(resume)q.play()}.show()
 }
 fun field(box:LinearLayout,title:String,n:Long):EditText{
 box.addView(TextView(a).apply{text=title})
 return EditText(a).apply{inputType=4098;setText(n.toString());box.addView(this)}
 }
 fun settings(){
 val box=LinearLayout(a).apply{orientation=1;setPadding(a.px(20),8,a.px(20),8)}
 val o=field(box,t("Title offset ±ms","الإزاحة"),offset)
 val b=field(box,t("Global padding ms","الهامش"),pad)
 AlertDialog.Builder(a).setTitle("Timing adjustments").setView(ScrollView(a).apply{addView(box)}).setPositiveButton("OK"){_,_->
 offset=(o.text.toString().toLongOrNull()?:0L).coerceIn(-600000,600000)
 pad=(b.text.toString().toLongOrNull()?:0L).coerceIn(0,5000)
 prefs.edit().putLong(key+"o",offset).putLong("pad",pad).apply();bar.invalidate();tick()
 }.show()
 }
 fun edit(i:Int,s:Scene){
 val box=LinearLayout(a).apply{orientation=1;setPadding(a.px(20),4,a.px(20),4)}
 fun spin(items:List<String>,index:Int)=Spinner(a).apply{adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,items);setSelection(index.coerceAtLeast(0));box.addView(this)}
 box.addView(TextView(a).apply{text="Action, category and severity";setTextColor(0xff70e6d0.toInt())})
 val act=spin(actions,s.action)
 val cat=spin(cats,cats.indexOf(s.category))
 val sev=spin((1..5).map{t("Severity ","الشدة ")+it},s.severity-1)
 val start=field(box,t("Start ms","البداية"),s.start)
 val end=field(box,t("End ms","النهاية"),s.end)
 val dlg=AlertDialog.Builder(a).setTitle(if(i<0)"Add scene" else "Edit scene").setView(ScrollView(a).apply{addView(box)}).setPositiveButton(t("Save","حفظ")){_,_->
 val x=start.text.toString().toLongOrNull()?:-1
 val y=end.text.toString().toLongOrNull()?:-1
 if(x in 0..86400000L && y in (x+1)..86400000L){
 save(rows.filterIndexed{k,_->k!=i}+Scene(x,y,act.selectedItemPosition,cat.selectedItem.toString(),sev.selectedItemPosition+1,p!!.duration.coerceAtLeast(0)));mark=-1
 }else Toast.makeText(a,"Invalid interval",0).show()
 }.setNeutralButton(t("Preview","معاينة")){_,_->p?.seekTo((s.start+offset-pad-2000).coerceAtLeast(0));p?.play()}
 if(i>=0)dlg.setNegativeButton("Delete"){_,_->AlertDialog.Builder(a).setMessage("Delete this scene?").setPositiveButton("Delete"){_,_->save(rows.filterIndexed{k,_->k!=i})}.setNegativeButton("Cancel",null).show()}
 dlg.show()
 }
}
