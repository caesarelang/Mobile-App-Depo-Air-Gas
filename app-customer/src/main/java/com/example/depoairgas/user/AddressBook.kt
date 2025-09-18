package com.example.depoairgas.user

import android.content.Context
import com.example.depoairgas.user.models.AddressEntry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object AddressBook {
    private const val PREFS = "MyAppPrefs"
    private const val KEY_ADDR = "saved_addresses"
    private val gson = Gson()

    fun load(context: Context): MutableList<AddressEntry> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ADDR, null) ?: return mutableListOf()
        return gson.fromJson(json, object : TypeToken<MutableList<AddressEntry>>() {}.type)
    }

    fun save(context: Context, list: List<AddressEntry>) {
        val json = gson.toJson(list)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ADDR, json)
            .apply()
    }
}
