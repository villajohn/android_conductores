package co.edu.cu.cupconductores.activities

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import co.edu.cu.cupconductores.services.LocationService
import co.edu.cu.cupconductores.utils.BusProvider
import co.edu.cu.cupconductores.utils.MySharedPreferences
import co.edu.cu.cupconductores.utils.Network
import co.edu.cu.cupconductores.BuildConfig
import co.edu.cu.cupconductores.R
import co.edu.cu.cupconductores.utils.Constants
import co.edu.cu.cupconductores.utils.VolleyS
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.Response
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.gson.Gson
import com.squareup.otto.Bus
import com.squareup.otto.Subscribe
import org.json.JSONObject
import java.nio.charset.Charset

class MainActivity : AppCompatActivity() {

    private lateinit var textViewState : TextView
    private lateinit var buttonStart   : Button
    private lateinit var buttonStop    : Button
    private lateinit var textViewLastMessageSent : TextView
    private lateinit var textViewAppVersion : TextView
    private lateinit var progressBar : ProgressBar
    private lateinit var buttonRequestPermission : Button

    private val bus: Bus = BusProvider.getBusInstance()
    private val permissionGPS = 123
    private var started = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        instanceElements()
        setInactive()

        if (MySharedPreferences.isTracking(applicationContext) && MySharedPreferences.isLogged(applicationContext)){
            val service = Intent(this@MainActivity, LocationService::class.java)
            startService(service)
            buttonStart.isEnabled = false
            buttonStart.isEnabled = true
            setActive()
        }

        verifyPermission()
        setListeners()
        LocalBroadcastManager.getInstance(this).registerReceiver(mMessageReceiver, IntentFilter("trigger-location-actions"))
    }

    override fun onResume() {
        super.onResume()
        bus.register(this)
    }

    override fun onPause() {
        super.onPause()
        bus.unregister(this)
    }

    private fun instanceElements() {
        textViewState = findViewById(R.id.state)
        buttonStart   = findViewById(R.id.start)
        buttonStop    = findViewById(R.id.stop)
        textViewAppVersion = findViewById(R.id.textViewVersionMainActivity)
        textViewLastMessageSent = findViewById(R.id.last_message_sent)
        progressBar          = findViewById(R.id.progressBar)
        buttonRequestPermission = findViewById(R.id.btn_ask_permission)

        val user = MySharedPreferences.getUser(applicationContext)
        val appVersion = BuildConfig.VERSION_NAME
        textViewAppVersion.text = "$user - v$appVersion"

        buttonRequestPermission.visibility = View.GONE
        progressBar.visibility = View.GONE
    }

    private fun setInactive(){
        buttonStart.isEnabled = true
        buttonStop.isEnabled = true
        buttonStop.text = getString(R.string.logout)
        textViewState.text = getString(R.string.state).plus(" ${getString(R.string.inactive)}")
    }

    private fun setActive() {
        textViewState.text = getString(R.string.state).plus(" ${getString(R.string.active)}")
    }

    private fun verifyPermission(){
        val locationPermission = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION)
        if (locationPermission != PackageManager.PERMISSION_GRANTED) {
            requestPermission()
        }

        val backgroundPermission = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        if (backgroundPermission != PackageManager.PERMISSION_GRANTED) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                requestBackgroundPermission()
            } else {
                buttonRequestPermission.visibility = View.GONE
                buttonStart.visibility = View.VISIBLE
            }
        }
    }

    private fun requestPermission(){
        requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.CALL_PHONE, Manifest.permission.RECEIVE_WAP_PUSH), permissionGPS)
    }

    private fun requestBackgroundPermission(){
        requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), permissionGPS)
    }

    private fun setListeners(){
        buttonStart.setOnClickListener {
            if (Network.isNetworkConnected(applicationContext)) {
                val locationPermission = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION)
                if (locationPermission != PackageManager.PERMISSION_GRANTED) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        started = true
                        requestPermission()
                    }
                } else {
                    startTracking()
                }
            } else
                Toast.makeText(applicationContext, getString(R.string.network_error), Toast.LENGTH_SHORT).show()
        }
        buttonStop.setOnClickListener {
            stopTracking()
        }

        buttonRequestPermission.setOnClickListener {
            openPermissionsCenter()
        }
    }

    private fun startTracking(){
        val service = Intent(this@MainActivity, LocationService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startService(service)
        } else {
            startService(service)
        }

        MySharedPreferences.setTracking(applicationContext)
        buttonStart.isEnabled = false
        buttonStop.isEnabled = true
        buttonStop.text = getString(R.string.stop_tracking)
        setActive()
    }

    private fun stopTracking(){
        buttonStart.isEnabled = true
        buttonStop.isEnabled = false
        val service = Intent(this@MainActivity, LocationService::class.java)
        stopService(service)
        MySharedPreferences.removeTracking(applicationContext)
        doLogOut()
    }

    private fun notPermissionDialog() {
        val messageError = getString(R.string.permission_error)
        textViewState.text = "Aviso - $messageError".uppercase()
        buttonRequestPermission.visibility = View.VISIBLE
        buttonStart.visibility = View.GONE

        val dialog = AlertDialog.Builder(this)
        dialog.setTitle("Aviso")
            .setMessage(messageError)
            .setPositiveButton(R.string.dismiss) { mDialog, _ -> mDialog.dismiss() }
            .show()
    }

    private fun setHour(info: String){
        textViewLastMessageSent.text = info
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            permissionGPS -> if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                buttonRequestPermission.visibility = View.GONE
                buttonStart.visibility = View.VISIBLE
                Toast.makeText(this, "¡Permiso concedido!", Toast.LENGTH_SHORT).show()
                if (started)
                    startTracking()
            } else {
                notPermissionDialog()
            }
        }
    }

    @Subscribe
    fun setMsg(json: JSONObject) {
        if (json.getString("status") == "1") {
            textViewLastMessageSent.text = json.getString("msg")
            setActive()
            setHour(json.getString("IN5"))
        } else {
            textViewLastMessageSent.text = json.getString("msg")
            setInactive()
            val service = Intent(this@MainActivity, LocationService::class.java)
            stopService(service)
            MySharedPreferences.removeTracking(applicationContext)
        }
    }

    private fun doLogOut() {
        val tokenSession = MySharedPreferences.getToken(applicationContext)
        val params = "{\"token\":\"$tokenSession\"}"

        val queue = Volley.newRequestQueue(this, UnsafeHurlStack())
        val json = JSONObject(params)
        val url = "${Constants.urlLogOut()}?token=$tokenSession"
        val request = object : JsonObjectRequest(
            Request.Method.POST,
            url,
            json,
            Response.Listener<JSONObject> {
                    response ->
                progressBar.visibility = View.GONE

                if (response.getString("status") == "Session Terminated") {
                    MySharedPreferences.removeUser(applicationContext)
                    MySharedPreferences.removeLogged(applicationContext)
                    MySharedPreferences.removeTracking(applicationContext)
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                    setInactive()
                } else {
                    Toast.makeText(
                        applicationContext,
                        response.getString("Message"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            Response.ErrorListener{ error ->
                Log.d("Drivers", "Error Volley: " + error.message)
                progressBar.visibility = View.GONE
            }) {
            override fun getHeaders(): MutableMap<String, String> {
                val headers = HashMap<String, String>()
                headers["Authorization"] = MySharedPreferences.getToken(applicationContext)
                return headers
            }

            override fun getBodyContentType(): String {
                return "text/plain; charset=utf-8"
            }

            override fun getBody(): ByteArray {
                return params.toByteArray(Charset.forName("utf-8"))
            }

        } //.setRetryPolicy(DefaultRetryPolicy(6000, 5, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT))
//        VolleyS.getInstance(this).addToRequestQueue(request)
        queue.add(request)
    }

    private fun openPermissionsCenter() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        val uri = Uri.fromParts("package", packageName, null)
        intent.data = uri
        startActivity(intent)
    }

    private val mMessageReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Get extra data included in the Intent
            when (intent.getStringExtra("message")) {
                "service-response"   -> {
                    val contentResponse = intent.getStringExtra("response") ?: ""
                    val jsonObject    = JSONObject(contentResponse)
                    setMsg(jsonObject)
                }
                else -> print("")
            }
        }
    }

}
