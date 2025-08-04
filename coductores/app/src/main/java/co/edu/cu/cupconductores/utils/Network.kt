package co.edu.cu.cupconductores.utils

import android.content.Context
import android.net.ConnectivityManager

/**
 * Created by Diego on 02/04/2018.
 */
object Network {

    fun isNetworkConnected(context: Context): Boolean {

        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val info = connectivityManager.activeNetworkInfo
        return if (info != null) {
            (info.isConnected && info.isAvailable)
        } else false
    }
}
