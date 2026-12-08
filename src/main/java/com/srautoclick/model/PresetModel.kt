package com.srautoclick.model

import com.srautoclick.settings.ModeConfigState

data class PresetItem(
    val id: Int,
    val name: String,
    val config: ModeConfigState
)
