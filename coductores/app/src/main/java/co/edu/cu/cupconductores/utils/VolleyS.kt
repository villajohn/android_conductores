package co.edu.cu.cupconductores.utils

import android.content.Context
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.Volley

class VolleyS private constructor(context: Context) {

    private val requestQueue: RequestQueue = Volley.newRequestQueue(context)

    fun <T> addToRequestQueue(req: Request<T>) {
        requestQueue.add(req)
    }

    companion object {
        private var mVolleyS: VolleyS? = null

        fun getInstance(context: Context): VolleyS {
            if (mVolleyS == null) {
                mVolleyS = VolleyS(context)
            }
            return mVolleyS as VolleyS
        }
    }
}