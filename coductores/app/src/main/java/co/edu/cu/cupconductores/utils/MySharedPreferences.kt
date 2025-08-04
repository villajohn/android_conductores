package co.edu.cu.cupconductores.utils

import android.content.Context
import org.json.JSONException

class MySharedPreferences {

    companion object {
        fun getToken(context: Context): String {
            val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
            return preferences.getString("token", "") ?: ""
        }

        fun saveToken(token: String, context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.putString("token", token)
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

        fun getUser(context: Context): String {
            val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
            return preferences.getString("user", "") ?: ""
        }

        fun removeUser(context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.remove("user")
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

        fun saveUser(user: String, context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.putString("user", user)
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

        fun isLogged(context: Context): Boolean {
            val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
            return preferences.getBoolean("logged", false)
        }

        fun setLogged(context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.putBoolean("logged", true)
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

        fun removeLogged(context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.remove("logged")
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

        fun isTracking(context: Context): Boolean {
            val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
            return preferences.getBoolean("tracking", false)
        }

        fun setTracking(context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.putBoolean("tracking", true)
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

        fun removeTracking(context: Context) {
            try {
                val preferences = context.getSharedPreferences("UserInfo", Context.MODE_PRIVATE)
                val editor = preferences.edit()
                editor.remove("tracking")
                editor.apply()
            } catch (ignored: JSONException) {

            }
        }

    }

}
