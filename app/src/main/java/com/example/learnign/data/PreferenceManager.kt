package com.example.learnign.data

import android.content.Context
import androidx.core.content.edit

class PreferenceManager(context : Context){
    private val sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)

    fun putBoolean(key: String, value: Boolean){
        sharedPreferences.edit { putBoolean(key, value) }
    }

    fun putString(key: String, value: String){
        sharedPreferences.edit { putString(key, value) }
    }

    fun putInt(key: String, value: Int){
        sharedPreferences.edit { putInt(key, value) }
    }

    fun getBoolean(key : String, default: Boolean = false): Boolean{
        return sharedPreferences.getBoolean(key, default)
    }

    fun getString(key: String, default: String? = null): String? {
        return sharedPreferences.getString(key, default)
    }

    fun getInt(key: String, default: Int = 0): Int {
        return sharedPreferences.getInt(key, default)
    }

    fun remove(key: String) {
        sharedPreferences.edit { remove(key) }
    }

    fun clear() {
        sharedPreferences.edit { clear() }
    }
}