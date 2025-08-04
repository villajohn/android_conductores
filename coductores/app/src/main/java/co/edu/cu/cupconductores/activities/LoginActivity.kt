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
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import co.edu.cu.cupconductores.utils.Constants
import co.edu.cu.cupconductores.utils.MySharedPreferences
import co.edu.cu.cupconductores.utils.VolleyS
import co.edu.cu.cupconductores.BuildConfig
import co.edu.cu.cupconductores.R
import co.edu.cu.cupconductores.utils.SingleActionFragment
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.Response
import com.android.volley.toolbox.HurlStack
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class LoginActivity : AppCompatActivity() {

    private lateinit var loginButton : Button
    private lateinit var editTextCode : EditText
    private  lateinit var editTextPassword : EditText
    private lateinit var  textViewVersion  : TextView
    private lateinit var progressBar : ProgressBar
    private lateinit var buttonRequestPermission : Button
    private val permissionGPS = 123

    private lateinit var singleActionFragment : SingleActionFragment

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        LocalBroadcastManager.getInstance(this).registerReceiver(mHomeActivityObserver, IntentFilter("trigger-home-actions"))
        instanceElements()
        setListeners()
        waitAppFineLocationResponse()
    }

    private fun instanceElements() {
        loginButton          = findViewById(R.id.login)
        editTextCode         = findViewById(R.id.code)
        editTextPassword     = findViewById(R.id.password)
        textViewVersion      = findViewById(R.id.textViewVersion)
        progressBar          = findViewById(R.id.progressBar)
        buttonRequestPermission = findViewById(R.id.btn_ask_permission)
        textViewVersion.text = BuildConfig.VERSION_NAME
        progressBar.visibility = View.GONE
        buttonRequestPermission.visibility = View.GONE
    }

    private fun setListeners(){
        loginButton.setOnClickListener {
            if (validate())
                tryLogin()
        }

        buttonRequestPermission.setOnClickListener {
            waitAppFineLocationResponse()
        }

    }

    private fun validate() : Boolean{
        if (editTextCode.text.isEmpty() || editTextCode.text.isNullOrBlank()) {
            editTextCode.error = getString(R.string.empty_error)
            return false
        }
        if (editTextPassword.text.isEmpty() || editTextPassword.text.isNullOrBlank()) {
            editTextPassword.error = getString(R.string.empty_error)
            return false
        }
        return true
    }

    private fun tryLogin(){
        progressBar.visibility = View.VISIBLE
        loginButton.isEnabled = false

        val queue = Volley.newRequestQueue(this, UnsafeHurlStack())
        val url = Constants.urlAuthenticate()
        val request = object : StringRequest(Request.Method.POST,
            url,
            Response.Listener<String> {
                    response ->
                MySharedPreferences.saveToken(response, applicationContext)
                doLogin()
            },
            Response.ErrorListener{ error ->
                Log.d("Drivers", "Error Volley: " + error.message)
                Toast.makeText(
                    applicationContext,
                    error.message ?: "",
                    Toast.LENGTH_LONG
                ).show()
                progressBar.visibility = View.GONE
                loginButton.isEnabled = true
            }) {
            override fun getHeaders(): MutableMap<String, String> {
                val headers = HashMap<String, String>()
                headers["username"] = "rutascup1"
                headers["password"] = "rutasuno"
                return headers
            }
        } //.setRetryPolicy(DefaultRetryPolicy(6000, 5, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT))
//        VolleyS.getInstance(this).addToRequestQueue(request)
        queue.add(request)
    }

    private fun doLogin() {
        val tokenSession = MySharedPreferences.getToken(applicationContext)
        val routeInTwo = "${editTextCode.text}|$tokenSession"
        val params = "{\"IN1\":\"autorize\",\"IN2\":\"$routeInTwo\",\"IN3\":\"\"," +
                "\"IN4\":\"\",\"IN5\":\"" + editTextPassword.text.toString() + "\",\"OUT\":\"\"}"

        val json = JSONObject(params)
        val queue = Volley.newRequestQueue(this, UnsafeHurlStack())
        val url = Constants.urlLogin()
        val request = object : JsonObjectRequest(Request.Method.POST,
                url,
                json,
                Response.Listener<JSONObject> {
                    response ->
                    progressBar.visibility = View.GONE
                    loginButton.isEnabled = true
                    if (response.getString("status") == "1" && response.getString("profile") == "ruta"){
                        MySharedPreferences.saveUser(response.getString("user"), applicationContext)
                        MySharedPreferences.setLogged(applicationContext)
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    } else {
                        doLogOut()
                        var messageContent = ""
                        if (response.has("Message")) {
                            messageContent = response.getString("Message")
                        } else if (response.has("msg")) {
                            messageContent = response.getString("msg")
                        }
                        Toast.makeText(
                            applicationContext,
                            messageContent,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                Response.ErrorListener{ error ->
                    Log.d("Drivers", "Error Volley: " + error.message)
                    progressBar.visibility = View.GONE
                    loginButton.isEnabled = true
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

//    private fun verifyPermission(){
//        val locationPermission = ContextCompat.checkSelfPermission(this@LoginActivity, Manifest.permission.ACCESS_FINE_LOCATION)
//        if (locationPermission != PackageManager.PERMISSION_GRANTED) {
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//                requestPermission()
//            }
//        }
//
//        val backgroundPermission = ContextCompat.checkSelfPermission(this@LoginActivity, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
//        if (backgroundPermission != PackageManager.PERMISSION_GRANTED) {
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//                requestBackgroundPermission()
//            }
//        }
//    }

//    private fun requestPermission(){
//        requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
//            Manifest.permission.CALL_PHONE, Manifest.permission.RECEIVE_WAP_PUSH), permissionGPS)
//    }
//
//    private fun requestBackgroundPermission(){
//        requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), permissionGPS)
//    }

    private fun waitAppPermissionResponse() {
        when {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                loginButton.visibility = View.VISIBLE
                buttonRequestPermission.visibility = View.GONE
            }
            ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) -> {
                // In an educational UI, explain to the user why your app requires this
                // permission for a specific feature to behave as expected, and what
                // features are disabled if it's declined. In this UI, include a
                // "cancel" or "no thanks" button that lets the user continue
                // using your app without granting the permission.
                showWhyNotificationsAreRequired("location-permission", getString(R.string.inOrderToShareLocation))
            }
            else -> {
                // You can directly ask for the permission.
                // The registered ActivityResultCallback gets the result of this request.
//                requestPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                showWhyNotificationsAreRequired("location-permission", getString(R.string.inOrderToShareLocation))
            }
        }
    }

    private fun waitAppFineLocationResponse() {
        when {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    waitAppPermissionResponse()
                } else {
                    loginButton.visibility = View.VISIBLE
                    buttonRequestPermission.visibility = View.GONE
                }
            }
            ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.ACCESS_FINE_LOCATION) -> {
                // In an educational UI, explain to the user why your app requires this
                // permission for a specific feature to behave as expected, and what
                // features are disabled if it's declined. In this UI, include a
                // "cancel" or "no thanks" button that lets the user continue
                // using your app without granting the permission.
                showWhyNotificationsAreRequired("fine-location", "Con el fin de proveer una ubicación precisa, es necesario garantizar al App este permiso")
            }
            else -> {
                // You can directly ask for the permission.
                // The registered ActivityResultCallback gets the result of this request.
//                requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                showWhyNotificationsAreRequired("fine-location", "Con el fin de proveer una ubicación precisa, es necesario garantizar al App este permiso")
            }
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted: Boolean ->
            if (isGranted) {
//                waitAppPermissionResponse()
                waitAppFineLocationResponse()
            } else {
                // Explain to the user that the feature is unavailable because the
                // feature requires a permission that the user has denied. At the
                // same time, respect the user's decision. Don't link to system
                // settings in an effort to convince the user to change their
                // decision.
//                showWhyNotificationsAreRequired()
            }
        }

    private val newPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
        if (isGranted) {
            waitAppFineLocationResponse()
        }
    }

    private fun showWhyNotificationsAreRequired(flow: String, message: String) {
        loginButton.visibility = View.GONE
        buttonRequestPermission.visibility = View.VISIBLE

        val bundle = Bundle()
        bundle.putString("action-flow", flow)
        bundle.putString("message", message)
        singleActionFragment = SingleActionFragment()
        singleActionFragment.arguments = bundle
        val fragMan = supportFragmentManager
        if (!fragMan.isDestroyed) {
            supportFragmentManager.let {
                if (it != null) {
                    singleActionFragment.show(supportFragmentManager, "BottomSheetDialog")
                }
            }
        }
    }

    private val mHomeActivityObserver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Get extra data included in the Intent
            when (intent.getStringExtra("message")) {
                "open-location-settings" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        newPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    } else {
                        loginButton.visibility = View.VISIBLE
                        buttonRequestPermission.visibility = View.GONE
                    }
                }
                "fine-location-settings" -> {
                    requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
                "open-notification-settings" -> {
                    // OPEN APP SETTINGS TO LET USER ACTIVATE LOCATION PERMISSIONS
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    val uri = Uri.fromParts("package", packageName, null)
                    intent.data = uri
                    startActivity(intent)
                }
                else -> print("")
            }
        }
    }

    private fun doLogOut() {
        val tokenSession = MySharedPreferences.getToken(applicationContext)
        val params = "{\"token\":\"$tokenSession\"}"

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
                    editTextCode.text.clear()
                    editTextPassword.text.clear()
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

        }.setRetryPolicy(DefaultRetryPolicy(6000, 5, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT))
        VolleyS.getInstance(this).addToRequestQueue(request)
    }

}

class UnsafeHurlStack : HurlStack() {
    override fun createConnection(url: URL): HttpURLConnection {
        val connection = super.createConnection(url)

        if (connection is HttpsURLConnection) {
            try {
                val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                })

                val sslContext = SSLContext.getInstance("TLS")
                sslContext.init(null, trustAllCerts, SecureRandom())
                connection.sslSocketFactory = sslContext.socketFactory
                connection.hostnameVerifier = HostnameVerifier { _, _ -> true }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return connection
    }
}