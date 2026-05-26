package com.smk.sukifloris.model

data class CartItem(
    val id: String = "",
    val productId: String = "",
    val name: String = "",
    val price: Long = 0,
    val imageUrl: String = "",
    val quantity: Int = 1
) {
    val totalPrice: Long get() = price * quantity
}
