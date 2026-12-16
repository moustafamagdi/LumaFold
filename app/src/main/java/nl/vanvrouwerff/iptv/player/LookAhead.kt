package nl.vanvrouwerff.iptv.player

internal class LookAhead {
    private val hits=mutableListOf<Long>()
    var lead=0L
        private set
    fun record(target:Long,current:Long,score:Float){
        lead=target-current
        if(score>=0.90f && lead > -1500)hits.add(target)
    }
    fun blocked(at:Long):Boolean {
        hits.removeAll { at>=it+1500 }
        return hits.any { at>=it-1000 && at<it+1500 }
    }
    fun clear(){ hits.clear();lead=0 }
}

