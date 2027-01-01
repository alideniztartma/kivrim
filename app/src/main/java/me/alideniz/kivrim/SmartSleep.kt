package me.alideniz.kivrim

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.PowerManager
import kotlinx.coroutines.sync.Mutex

/** One resident model across the UI and routine worker; no concurrent native loads. */
internal class ModelGate {
    private val engine=Mutex()
    private val foreground=mutableSetOf<Any>()
    @Synchronized fun visible(owner:Any,value:Boolean) {
        if(value) foreground.add(owner) else foreground.remove(owner)
    }
    @Synchronized fun hasVisibleUi()=foreground.isNotEmpty()
    suspend fun claimUi(owner:Any) { if(!engine.holdsLock(owner)) engine.lock(owner) }
    fun tryBackground(owner:Any):Boolean {
        if(hasVisibleUi() || !engine.tryLock(owner)) return false
        if(hasVisibleUi()) {engine.unlock(owner);return false}
        return true
    }
    fun release(owner:Any) { if(engine.holdsLock(owner)) engine.unlock(owner) }
}
internal val modelGate=ModelGate()

internal const val WARM_MILLIS=120_000L
internal fun sleepDelay(pressure:Boolean,powerSaving:Boolean,lowBattery:Boolean,lowMemory:Boolean):Long=
    if(pressure || powerSaving || lowBattery || lowMemory) 0L else WARM_MILLIS

internal data class DeviceRest(val powerSaving:Boolean,val lowBattery:Boolean,val lowMemory:Boolean) {
    val needed get()=powerSaving || lowBattery || lowMemory
}
internal fun Context.deviceRest():DeviceRest {
    val power=getSystemService(PowerManager::class.java)
    val battery=getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    val memory=ActivityManager.MemoryInfo()
    val manager=getSystemService(ActivityManager::class.java)
    manager?.getMemoryInfo(memory)
    return DeviceRest(power?.isPowerSaveMode==true,battery in 0..20,memory.lowMemory)
}

internal fun Context.shouldRestModel()=deviceRest().needed
