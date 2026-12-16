import nl.vanvrouwerff.iptv.player.*
import org.junit.Assert.*
import org.junit.Test

class CategoryPolicyTest {
    @Test fun independentVisualSettings(){
        FrameScores.promptKinds.forEachIndexed { i,kind ->
            val values=FloatArray(6)
            values[i]=.08f
            val frame=FrameScores(0f,null,values)
            assertEquals(kind,frame.hit { 1 })
            assertNull(frame.hit { if(it==kind)0 else 1 })
            values[i]=if(kind==FilterKind.KILL).06f else .02f
            assertNull(frame.hit { 1 })
            assertEquals(kind,frame.hit { 2 })
        }
    }
    @Test fun overlappingDetections(){
        val score=FrameScores(.95f,floatArrayOf(.99f,.8f,.98f,.1f),null)
        assertEquals(FilterKind.EXPLICIT,score.hit { 1 })
        assertEquals(FilterKind.GORE,score.hit { if(it==FilterKind.EXPLICIT)0 else 1 })
        assertEquals(FilterKind.PARTIAL,score.hit { if(it==FilterKind.PARTIAL)1 else 0 })
        assertNull(score.hit { 0 })
    }
    @Test fun injuryIsNotEvidenceOfKilling(){
        val frame=FrameScores(0f,null,floatArrayOf(0f,.08f,0f,.09f,.1f,0f))
        assertNull(frame.hit { if(it==FilterKind.KILL)1 else 0 })
    }
    @Test fun mapping(){
        assertEquals(FilterKind.EXPLICIT,sceneKind("VideoSkip • nudity"))
        assertEquals(FilterKind.FIGHT,sceneKind("VideoSkip • violence"))
        assertEquals(FilterKind.LANGUAGE,sceneKind("VideoSkip • language"))
    }
}

