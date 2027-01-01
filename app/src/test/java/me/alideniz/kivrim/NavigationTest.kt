package me.alideniz.kivrim

import org.junit.Assert.*
import org.junit.Test

class NavigationTest {
    @Test fun askBeforeDiscardingTemporaryContent() {
        assertTrue(confirmLeaving(true,true,""))
        assertTrue(confirmLeaving(true,false,"metin"))
        assertFalse(confirmLeaving(true,false,""))
        assertFalse(confirmLeaving(false,true,""))
    }
    @Test fun keepDraftOnEntryButNeverCopyBack() {
        assertEquals("a",nextDraft(false,false,"a",Destination(temporary=true)))
        assertEquals("",nextDraft(true,false,"b",Destination()))
        assertEquals("",nextDraft(true,true,"c",Destination(id="saved")))
        assertThrows(IllegalArgumentException::class.java) {Destination("saved",true)}
    }
}
