package me.alideniz.kivrim

enum class Thinking(val title:String,val directive:String) {
    AUTO("Otomatik",""), ON("Düşün","/think"), OFF("Hızlı","/no_think")
}

data class Parsed(val answer:String, val notes:String, val thinking:Boolean)

// Interpret streamed model markup, but preserve fenced code and inline literals.
// The input is the accumulated text, so a tag split across multiple tokens is safe.
fun parseReply(raw:String, streaming:Boolean):Parsed {
    val answer=StringBuilder()
    val notes=StringBuilder()
    var inside=false
    var opened=false
    var ticks=0
    var i=0
    while(i<raw.length) {
        val dst=if(inside) notes else answer
        if(raw[i]=='`') {
            val start=i
            while(i<raw.length && raw[i]=='`') i++
            val n=i-start
            if(ticks==0) ticks=n else if(n==ticks) ticks=0
            dst.append(raw,start,i)
            continue
        }
        if(raw[i]=='<' && (ticks==0 || (inside && ticks<3))) {
            val start="<think>"
            val end="</think>"
            if(!inside && raw.startsWith(start,i,true)) {
                if(notes.isNotEmpty()) notes.append('\n')
                inside=true
                opened=true
                i+=start.length
                ticks=0
                continue
            }
            if(raw.startsWith(end,i,true)) {
                if(!opened) {
                    notes.append(answer)
                    answer.clear()
                }
                opened=true
                inside=false
                ticks=0
                i+=end.length
                continue
            }
            if(streaming && raw.length-i<end.length) {
                val tail=raw.substring(i)
                if(start.startsWith(tail,true) || end.startsWith(tail,true)) break
            }
        }
        dst.append(raw[i++])
    }
    return Parsed(answer.toString().trim('\n','\r'),notes.toString().trim(),inside)
}
