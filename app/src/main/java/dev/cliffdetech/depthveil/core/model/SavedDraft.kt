package dev.cliffdetech.depthveil.core.model

data class SavedDraft(val assetId:String,val width:Int,val height:Int,val crop:CropConfig,
    val clock:ClockStyle,val mask:ByteArray){
    init { require(width in 1..1024 && height in 1..1024 && mask.size==width*height) }
}
data class StorageBreakdown(val sources:Long,val drafts:Long,val presets:Long,val wallpapers:Long)
