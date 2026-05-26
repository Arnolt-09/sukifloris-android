package com.smk.sukifloris.model

import com.google.firebase.firestore.DocumentId

data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val price: Long = 0,
    val description: String = "",
    val imageUrl: String = "",
    val category: String = "",
    val stock: Int = 0
)
