package me.alideniz.kivrim

data class Performance(val threads:Int=4, val context:Int=4096, val gpu:Boolean=false, val npu:Boolean=false) {
    init {
        require(threads in threadOptions && context in contexts)
    }

    val device get() = when {
        gpu && npu -> "NPU + GPU + CPU"
        npu -> "NPU + CPU"
        gpu -> "GPU + CPU"
        else -> "CPU"
    }
    fun tokenLimit(prompt:Int):Int {
        require(prompt in 1..context-512)
        return minOf(2560,context-prompt)
    }

    // A bad driver must not cause an app restart loop. Opt in again on the next load.
    fun stored()="$threads/$context"

    companion object {
        val threadOptions=listOf(2,4,6,8)
        val contexts=listOf(2048,4096,8192)
        fun restore(text:String?):Performance {
            val fields=text?.split('/') ?: return Performance()
            if(fields.size!=2) return Performance()
            val n=fields[0].toIntOrNull() ?: return Performance()
            val c=fields[1].toIntOrNull() ?: return Performance()
            return if(n in threadOptions && c in contexts) Performance(n,c) else Performance()
        }
    }
}
