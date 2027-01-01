package me.alideniz.kivrim

import java.io.File
import kotlinx.coroutines.*

internal data class Sample(val config:Performance,val delayMs:Long,val rate:Double) {
    // Estimate a 64-token reply. The first token is already covered by delayMs.
    val cost get()=delayMs+63000.0/rate
}
internal fun fastest(samples:List<Sample>):Sample? {
    val valid=samples.filter { it.delayMs>=0 && it.rate>0 && it.rate.isFinite() }
    val best=valid.minByOrNull { it.cost } ?: return null
    return valid.firstOrNull { !it.config.npu && !it.config.gpu && it.cost<=best.cost*1.05 } ?: best
}

internal suspend fun measureSpeed(engine:Engine,file:File,base:Performance,format:Template,
                                  gpu:Boolean,npu:Boolean,progress:(String)->Unit):List<Sample> {
    val cpu=base.copy(gpu=false,npu=false)
    val candidates=buildList {
        add(cpu)
        if(gpu) add(cpu.copy(gpu=true))
        if(npu) add(cpu.copy(npu=true))
        if(npu && gpu) add(cpu.copy(gpu=true,npu=true))
    }
    val samples=mutableListOf<Sample>()
    val prompt=listOf("1'den 100'e kadar tüm sayıları virgülle ayırarak sırayla yaz. Tek satır kullan. 1, 2, 3, 4, 5,")
    for((i,option) in candidates.withIndex()) {
        currentCoroutineContext().ensureActive()
        progress("${i+1}/${candidates.size}  ·  ${option.device}")
        try {
            if(engine.load(file,option)!=option) continue
            // Warm up page mappings and kernels, then time two uncached prompts.
            suspend fun run(limit:Int):Stats {
                currentCoroutineContext().ensureActive()
                engine.clearContext()
                return engine.reply(prompt,Thinking.OFF,format,false,"",limit) {}
            }
            run(4)
            val pair=listOf(run(32),run(32))
            if(pair.all { it.count==32 && it.rate.isFinite() && it.rate>0 && it.firstMs>=0 }) {
                samples+=Sample(option,pair.sumOf { it.firstMs }/2,2.0/pair.sumOf { 1.0/it.rate })
            }
        } catch(e:CancellationException) { throw e }
          catch(_:Exception) { /* Skip failed or unsupported combinations. */ }
    }
    return samples
}
