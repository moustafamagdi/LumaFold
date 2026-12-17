package nl.vanvrouwerff.iptv.player

import android.content.Context
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.net.Uri
import nl.vanvrouwerff.iptv.data.remote.HttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

// Isolate the extractor from URLs. Range reads are memory-only, bounded and cancellable.
private class Ranges(val url:String):MediaDataSource(){
    private val client=HttpClient.streaming.newBuilder().callTimeout(4,TimeUnit.SECONDS)
        .followRedirects(false).retryOnConnectionFailure(false).build()
    @Volatile private var closed=false
    @Volatile private var call:okhttp3.Call?=null
    private var length=-1L
    private val pages = RangePages()
    private var budget=0
    fun begin(){budget=12}
    override fun getSize()=length
    override fun close(){closed=true;call?.cancel()}
    @Synchronized override fun readAt(pos:Long,out:ByteArray,offset:Int,size:Int):Int {
        if(closed || pos<0 || (length>=0 && pos>=length))return -1
        if(size==0)return 0
        val page = pages.forPosition(pos)
        val bytes = page.bytes
        if (!page.contains(pos)) {
            if(--budget<0)return -1
            page.start = -1
            val start = pos - pos % bytes.size
            val request=Request.Builder().url(url).header("Range","bytes=$start-${start+bytes.size-1}")
                .header("Accept-Encoding","identity").build()
            val next=client.newCall(request)
            call=next
            if(closed)return -1
            try {
                next.execute().use { response ->
                    if(response.code!=206)return -1
                    val range=response.header("Content-Range") ?: return -1
                    if(!range.startsWith("bytes $start-"))return -1
                    val total=range.substringAfter('/').toLongOrNull() ?: return -1
                    if(total<=pos || (length>=0 && length!=total))return -1
                    length=total
                    val stream=response.body?.byteStream() ?: return -1
                    var count=0
                    while(count<bytes.size){
                        val n=stream.read(bytes,count,bytes.size-count)
                        if(n<=0)break
                        count+=n
                    }
                    if(count <= pos-start)return -1
                    page.count=count
                    page.start=start
                }
            }catch(_:Exception){closed=true;return -1}
        }
        val i=(pos-page.start).toInt()
        val n=minOf(size,page.count-i)
        bytes.copyInto(out,offset,i,i+n)
        return n
    }
}

internal class FutureFrames(private val context:Context,private val url:String){
    private val decoder=MediaMetadataRetriever()
    private var ready=false
    private val remote=if(url.startsWith("http"))Ranges(url) else null
    fun frame(ms:Long):android.graphics.Bitmap {
        remote?.begin()
        if(!ready){
            if(remote!=null){
                require(remote.readAt(0,ByteArray(1),0,1)==1)
                decoder.setDataSource(remote)
            }else decoder.setDataSource(context,Uri.parse(url))
            ready=true
        }
        return requireNotNull(decoder.getScaledFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST,224,224))
    }
    fun cancel(){ remote?.close() }
    fun release(){ cancel();runCatching { decoder.release() } }
}
