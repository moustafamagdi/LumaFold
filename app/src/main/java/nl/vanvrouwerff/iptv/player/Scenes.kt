package nl.vanvrouwerff.iptv.player
data class Scene(val start:Long,val end:Long,val action:Int,val category:String,val severity:Int,val duration:Long)
data class Effect(val mute:Boolean=false,val cover:Boolean=false,val seek:Long=0,val warning:String="")
fun evaluate(rows:List<Scene>,pos:Long,duration:Long,offset:Long,pad:Long,seekable:Boolean,coverLead:Long=0):Effect{
 var result=Effect()
 var target=0L
 for(s in rows.sortedBy{it.start}){
 val a=s.start+offset-pad
 val b=s.end+offset+pad
 if(pos<a-3000 || pos>= (if(s.end<=s.start)a+3000 else b))continue
 val early = pos < a && s.action in 0..3 && s.action != 1 && a-pos <= coverLead
 if(s.start<0 || s.end<=s.start || s.duration<=0 || duration<=0 || kotlin.math.abs(duration-s.duration)>2000 || b-a>180000 || b>duration+pad || s.action>=4 || (pos<a && !early)){
 result=result.copy(warning=s.category+" • "+s.severity)
 continue
 }
 if(s.action==0 && seekable && !early)target=maxOf(target,b)
 else result=result.copy(mute=result.mute||s.action!=2,cover=result.cover||s.action!=1)
 }
 if(target>0){
 for(s in rows.sortedBy{it.start}){
 val b=s.end+offset+pad
 if(s.action==0 && s.end-s.start+2*pad<=180000 && s.start>=0 && s.end>s.start && s.start+offset-pad<=target && b>target && b-pos<=180000 && b<=duration+pad && s.duration>0 && kotlin.math.abs(duration-s.duration)<=2000)target=b
 }
 }
 return result.copy(seek=minOf(target,duration.coerceAtLeast(0)))
}

