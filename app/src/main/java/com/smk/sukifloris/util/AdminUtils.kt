package com.smk.sukifloris.util

import com.google.firebase.auth.FirebaseAuth

object AdminUtils {
    /** Email akun admin — hanya akun ini yang bisa akses fitur CRUD produk */
    private val ADMIN_EMAILS = setOf(
        "admin@sukifloris.id",
        "admin@sukifloris.com"
    )

    fun isAdmin(): Boolean {
        val email = FirebaseAuth.getInstance().currentUser?.email ?: return false
        return email.lowercase() in ADMIN_EMAILS
    }
}
