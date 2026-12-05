package org.umn.yumi.data.model

/** Satu baris percakapan di layar Voice AI. */
data class PesanChat(
    val id: Long,
    val dariUser: Boolean,
    val teks: String,
    val galat: Boolean = false,
)
