import org.junit.Test
import org.junit.Assert.*
import nl.vanvrouwerff.iptv.player.*
class SceneTest {
 val s=Scene(5000,8000,0,"Other",3,40000)
 fun at(x:Long,a:Int=0,d:Long=40000,b:Boolean=true)=evaluate(listOf(s.copy(action=a)),x,d,0,0,b)
 @Test fun boundaries(){assertEquals(0L,at(4999).seek);assertEquals(8000L,at(5000).seek);assertEquals(Effect(),at(8000))}
 @Test fun seekInto(){assertEquals(8000L,at(7000).seek)}
 @Test fun earlyMaskDoesNotSeekEarlyOrChangeWarningOnly() {
    fun lead(action:Int,pos:Long=4820,duration:Long=40000) =
        evaluate(listOf(s.copy(action=action)),pos,duration,0,0,true,180)
    assertFalse(lead(3,4819).cover)
    assertEquals(Effect(true,true),lead(3))
    assertEquals(Effect(false,true),lead(2))
    assertEquals(Effect(true,true),lead(0))
    assertEquals(8000L,lead(0,5000).seek)
    assertFalse(lead(4).cover)
    assertFalse(lead(1).mute)
    assertFalse(lead(3,duration=50000).cover)
 }
 @Test fun actions(){assertTrue(at(6000,1).mute);assertTrue(at(6000,2).cover);assertEquals(Effect(true,true),at(6000,3));assertFalse(at(8000,1).mute)}
 @Test fun fallback(){assertEquals(Effect(true,true),at(6000,b=false));assertEquals(0L,at(6000,d=50000).seek)}
 @Test fun join(){assertEquals(10100L,evaluate(listOf(s,s.copy(start=8000,end=10000)),5000,40000,0,100,true).seek)}
 @Test fun missing(){assertTrue(evaluate(listOf(s.copy(end=0)),5100,40000,0,0,true).warning.isNotEmpty())}
 @Test fun large(){assertEquals(10000,nl.vanvrouwerff.iptv.data.m3u.M3uParser.parse((1..10000).joinToString("\n"){"#EXTINF:-1,Test $it\nhttps://example.invalid/$it"}).size)}
}
