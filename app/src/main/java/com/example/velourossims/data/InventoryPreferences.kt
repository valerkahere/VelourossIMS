package com.example.velourossims.data

import android.content.Context
import android.content.SharedPreferences

internal class InventoryPreferences(private val preferences: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("inventory", Context.MODE_PRIVATE))

    fun readSort() = preferences.getString("sort", null)

    fun saveSort(value: String) {
        preferences.edit().putString("sort", value).apply()
    }

    fun readTheme() = preferences.getString("theme", null)

    fun saveTheme(value: String) {
        preferences.edit().putString("theme", value).apply()
    }
}
