package com.smk.sukifloris.model

object CartManager {
    private val items = mutableListOf<CartItem>()
    private val listeners = mutableListOf<() -> Unit>()

    fun addItem(product: Product) {
        val idx = items.indexOfFirst { it.productId == product.id }
        if (idx >= 0) {
            items[idx] = items[idx].copy(quantity = items[idx].quantity + 1)
        } else {
            items.add(
                CartItem(
                    id        = System.currentTimeMillis().toString(),
                    productId = product.id,
                    name      = product.name,
                    price     = product.price,
                    imageUrl  = product.imageUrl
                )
            )
        }
        notifyListeners()
    }

    fun removeItem(cartItem: CartItem) {
        items.removeAll { it.id == cartItem.id }
        notifyListeners()
    }

    fun incrementItem(cartItem: CartItem) {
        val idx = items.indexOfFirst { it.id == cartItem.id }
        if (idx >= 0) items[idx] = items[idx].copy(quantity = items[idx].quantity + 1)
        notifyListeners()
    }

    fun decrementItem(cartItem: CartItem) {
        val idx = items.indexOfFirst { it.id == cartItem.id }
        if (idx >= 0) {
            if (items[idx].quantity > 1) {
                items[idx] = items[idx].copy(quantity = items[idx].quantity - 1)
            } else {
                items.removeAt(idx)
            }
        }
        notifyListeners()
    }

    fun getItems(): List<CartItem> = items.toList()

    fun getTotalPrice(): Long = items.sumOf { it.totalPrice }

    fun getTotalCount(): Int = items.sumOf { it.quantity }

    fun clear() {
        items.clear()
        notifyListeners()
    }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        listeners.forEach { it.invoke() }
    }
}
