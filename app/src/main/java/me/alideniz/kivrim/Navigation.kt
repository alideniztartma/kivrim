package me.alideniz.kivrim

// This is a destination only. Never retain messages or draft text in saved instance state.
internal data class Destination(val id:String?=null,val temporary:Boolean=false) {
    init { require(id==null || !temporary) }
}

internal fun confirmLeaving(temporary:Boolean, hasTurns:Boolean, draft:String) =
    temporary && (hasTurns || draft.isNotBlank())

internal fun nextDraft(temporary:Boolean,hasTurns:Boolean,draft:String,to:Destination) =
    if(to.temporary && !temporary && !hasTurns) draft else ""
