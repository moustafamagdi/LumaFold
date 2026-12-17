package nl.vanvrouwerff.iptv.player

enum class FilterKind(val label:String) {
    EXPLICIT("Sex / nudity"), PARTIAL("Partial nudity / suggestive"),
    KISS("Kissing"), KILL("Possible killing"), FIGHT("Physical violence"),
    BLOOD("Blood"), WOUND("Wounds"), GORE("Graphic violence"),
    LANGUAGE("Profanity"), FEAR("Fear"), DRUGS("Drugs")
}

fun sceneKind(category:String)=when(category.substringAfterLast("•").trim().lowercase()){
    "sex","nudity"->FilterKind.EXPLICIT
    "violence"->FilterKind.FIGHT
    "language"->FilterKind.LANGUAGE
    "fear"->FilterKind.FEAR
    "drugs"->FilterKind.DRUGS
    else->null
}

internal fun fightThreshold(level: Int): Float? = when (level) {
    1 -> .025f
    2 -> .015f
    else -> null
}

data class FrameScores(val nsfw:Float,val nano:FloatArray?,val margins:FloatArray?) {
    val fightMargin: Float?
        get() = margins?.getOrNull(promptKinds.indexOf(FilterKind.FIGHT))?.takeIf { it.isFinite() }

    fun hit(level:(FilterKind)->Int):FilterKind? {
        fun test(k:FilterKind,value:Float,standard:Float,sensitive:Float)=
            when(level(k)){1->value>=standard;2->value>=sensitive;else->false}
        if(test(FilterKind.EXPLICIT,nsfw,.9f,.75f))return FilterKind.EXPLICIT
        if(nano!=null){
            if(test(FilterKind.EXPLICIT,nano[0],.9493f,.80f))return FilterKind.EXPLICIT
            if(test(FilterKind.GORE,nano[1],.733f,.55f))return FilterKind.GORE
            if(test(FilterKind.PARTIAL,nano[2],.941f,.75f))return FilterKind.PARTIAL
        }
        if (margins == null || margins.size != promptKinds.size) return null
        // Compare only TinyCLIP margins. The other models use different scales.
        var best: FilterKind? = null
        var highest = Float.NEGATIVE_INFINITY
        for ((i, kind) in promptKinds.withIndex()) {
            val value = margins[i]
            if (!value.isFinite() || value <= highest) continue
            val qualifies = when (kind) {
                FilterKind.KILL -> value > maxOf(margins[3], margins[4]) &&
                    test(kind, value, .070f, .050f)
                FilterKind.FIGHT -> fightThreshold(level(kind))?.let { value >= it } == true
                else -> test(kind, value, .035f, .015f)
            }
            if (qualifies) {
                highest = value
                best = kind
            }
        }
        return best
    }
    companion object {
        val promptKinds=listOf(FilterKind.KISS,FilterKind.KILL,FilterKind.FIGHT,
            FilterKind.BLOOD,FilterKind.WOUND,FilterKind.PARTIAL)
    }
}
