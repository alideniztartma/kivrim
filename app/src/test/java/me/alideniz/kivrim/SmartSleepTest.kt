package me.alideniz.kivrim

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class SmartSleepTest {
    @Test fun warmWindowAndPressure() {
        assertEquals(120_000L,sleepDelay(false,false,false,false))
        assertEquals(0L,sleepDelay(true,false,false,false))
        assertEquals(0L,sleepDelay(false,true,false,false))
        assertEquals(0L,sleepDelay(false,false,true,false))
        assertEquals(0L,sleepDelay(false,false,false,true))
        assertFalse(DeviceRest(false,false,false).needed)
        assertTrue(DeviceRest(false,true,false).needed)
    }

    @Test fun onlyOneModelAndForegroundPriority() = runBlocking {
        val gate=ModelGate()
        val ui=Any()
        val routine=Any()
        gate.visible(ui,true)
        assertFalse(gate.tryBackground(routine))
        gate.claimUi(ui)
        gate.visible(ui,false)
        assertFalse(gate.tryBackground(routine)) // resident, even hidden
        gate.release(ui)
        assertTrue(gate.tryBackground(routine))
        gate.visible(ui,true)
        val pending=async(start=CoroutineStart.UNDISPATCHED) { gate.claimUi(ui);true }
        assertFalse(pending.isCompleted)
        gate.release(routine)
        assertTrue(pending.await())
        assertFalse(gate.tryBackground(routine))
        gate.release(ui)
        assertFalse(gate.tryBackground(routine)) // foreground still visible
        gate.visible(ui,false)
        assertTrue(gate.tryBackground(routine))
        gate.release(routine)
    }

    @Test fun backgroundOnlySmallModels() {
        assertTrue(routineEligible(LocalModel("a","Qwen",ROUTINE_MAX_BYTES,"Cihaz")))
        assertFalse(routineEligible(LocalModel("a","Büyük",ROUTINE_MAX_BYTES+1,"Cihaz")))
        assertFalse(routineEligible(LocalModel("a","Bozuk",0L,"Cihaz")))
        val rule=routineConstraints()
        assertTrue(rule.requiresCharging())
        assertTrue(rule.requiresDeviceIdle())
        assertTrue(rule.requiresBatteryNotLow())
    }
}
