package com.smk.sukifloris.model

data class Order(
    val orderId: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val city: String = "",
    val postalCode: String = "",
    val paymentMethod: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotal: Long = 0,
    val shippingCost: Long = 0,
    val totalAmount: Long = 0,
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis()
)

data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val price: Long = 0,
    val quantity: Int = 1,
    val imageUrl: String = ""
)
