package co.edu.cu.cupconductores.services

import android.Manifest
import android.app.ForegroundServiceTypeException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.location.Location
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
//import android.support.v4.app.NotificationCompat
import androidx.core.app.NotificationCompat
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import co.edu.cu.cupconductores.BuildConfig
import co.edu.cu.cupconductores.utils.BusProvider
import co.edu.cu.cupconductores.utils.Constants
import co.edu.cu.cupconductores.utils.MySharedPreferences
import co.edu.cu.cupconductores.utils.VolleyS
import com.google.android.gms.common.api.GoogleApiClient
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.squareup.otto.Bus
import co.edu.cu.cupconductores.R
import co.edu.cu.cupconductores.activities.UnsafeHurlStack
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.Response
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import org.json.JSONObject
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale


class LocationService: Service(), GoogleApiClient.ConnectionCallbacks,
        GoogleApiClient.OnConnectionFailedListener, com.google.android.gms.location.LocationListener {

    private val tag = "LocationService"
    private var mLocationClient: GoogleApiClient? = null
    private var mLocationRequest: LocationRequest? = null
    private var locationCallback: LocationCallback? = null
    private var mInProgress: Boolean = false
    private var servicesAvailable: Boolean? = false
    private val bus: Bus = BusProvider.getBusInstance()
    private var fusedProviderClient: FusedLocationProviderClient? = null
    private val ANDROID_CHANNEL_ID = "1";
    private val FOREGROUND_SERVICE_TYPE_LOCATION : Int = 8

    private val locationBinder = LocationBinder()

    inner class LocationBinder : Binder()

    private var latitudeSelected  : Double = 0.0
    private var longitudeSelected : Double = 0.0

    override fun onCreate() {
        super.onCreate()

        val channelId =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    createNotificationChannel("my_service", "My Background Service");
                } else {
                    // If earlier version channel ID is not used
                    // https://developer.android.com/reference/android/support/v4/app/NotificationCompat.Builder.html#NotificationCompat.Builder(android.content.Context)
                    ""
                }

        val notifBuilder = NotificationCompat.Builder(this, channelId)
                .setContentTitle(getString(co.edu.cu.cupconductores.R.string.app_name))
                .setContentText(getString(R.string.notif_msg))
                .setAutoCancel(true)

        val notification = notifBuilder.build()
        val versionCurrent = Build.VERSION.SDK_INT
        print(versionCurrent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            startForeground(1, notification)
        } else {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        }

        mInProgress = false
        // Create the LocationRequest object
        mLocationRequest = LocationRequest.create()
        // Use high accuracy
        mLocationRequest!!.priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        // Set the update interval
        mLocationRequest!!.interval = 30000
        // Set the fastest update interval
        mLocationRequest!!.fastestInterval = 25000

        mLocationRequest!!.maxWaitTime = 50000

        servicesAvailable = servicesConnected()

        mLocationClient = GoogleApiClient.Builder(this)
                .addApi(LocationServices.API)
                .addConnectionCallbacks(this)
                .addOnConnectionFailedListener(this).build()

        val builder = LocationSettingsRequest.Builder()
                .addLocationRequest(mLocationRequest!!)

        val result = LocationServices.getSettingsClient(this). checkLocationSettings(builder.build())

    }

    private fun servicesConnected(): Boolean {
        // Check that Google Play services is available
        val googleAPI = GoogleApiAvailability.getInstance()
        val resultCode = googleAPI.isGooglePlayServicesAvailable(this)

        // If Google Play services is available
        return ConnectionResult.SUCCESS == resultCode
    }

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        if ((!servicesAvailable!!) || mLocationClient!!.isConnected || mInProgress) {
            return Service.START_STICKY
        }

        setUpLocationClientIfNeeded()
        if (!mLocationClient!!.isConnected || !mLocationClient!!.isConnecting && !mInProgress) {
            mInProgress = true
            mLocationClient!!.connect()
        }
        return Service.START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? {
        return locationBinder
    }


    private fun setUpLocationClientIfNeeded() {
        if (mLocationClient == null) {
            mLocationClient = GoogleApiClient.Builder(this)
                    .addApi(LocationServices.API)
                    .addConnectionCallbacks(this)
                    .addOnConnectionFailedListener(this).build()
        }
    }

    private fun stopLocationUpdates() {
        fusedProviderClient?.removeLocationUpdates(locationCallback)
    }

    override fun onLocationChanged(location: Location) {
        if (latitudeSelected == location.latitude && longitudeSelected == location.longitude) {
            return
        }

        latitudeSelected  = location.latitude
        longitudeSelected = location.longitude

        // Report to the API that the location was updated
        if (MySharedPreferences.isTracking(applicationContext)) {
            mLocationRequest!!.interval = 30000
            updateLocation(location.latitude, location.longitude)
        } else {
            stopLocationUpdates()
            stopSelf()
        }
    }

    private fun updateLocation(latitude: Double?, longitude: Double?) {
        sendLocation(latitude, longitude)
    }

    override fun onConnected(bundle: Bundle?) {
        // Request location updates using static settings
        val locationPermission = ContextCompat.checkSelfPermission(this@LocationService, Manifest.permission.ACCESS_FINE_LOCATION)
        if (locationPermission == PackageManager.PERMISSION_GRANTED) {
            locationCallback = object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult?) {
                    locationResult ?: return
                    for (location in locationResult.locations){
                        onLocationChanged(location)
                    }
                }
            }
            fusedProviderClient = LocationServices.getFusedLocationProviderClient(this)
            fusedProviderClient?.requestLocationUpdates( mLocationRequest, locationCallback, null)
        }
    }

    override fun onConnectionFailed(connectionResult: ConnectionResult) {
        mInProgress = false
        if (connectionResult.hasResolution()) {
            // If no resolution is available, display an error dialog
        } else {
        }
    }

    override fun onConnectionSuspended(i: Int) {

    }

    private fun sendLocation(latitude: Double?, longitude: Double?) {

        val output = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val today = Calendar.getInstance()
        val formattedDate = output.format(today.time)

        var lapse = "PM"
        val a = today.get(Calendar.AM_PM)
        if(a == Calendar.AM)
            lapse = "AM"

        val rightNow = Calendar.getInstance()
        val simpleDateFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
        val hour  = simpleDateFormat.format(rightNow.time)

        val versionApp = "v. " + BuildConfig.VERSION_NAME
        val ubi = "$latitude/$longitude/$hour/$versionApp"

        val user = MySharedPreferences.getUser(applicationContext)
        var appToken = MySharedPreferences.getToken(applicationContext)
        val inTwo = "$user|$appToken"

        val params = "{\"IN1\":\"setpos\",\"IN2\":\"$inTwo\",\"IN3\":\"" + formattedDate + "\"," + "\"IN4\":\"" + lapse + "\"," +
                "\"IN5\":\"" + ubi + "\",\"OUT\":\"$versionApp\"}"

        val queue = Volley.newRequestQueue(this, UnsafeHurlStack())
        val json = JSONObject(params)
        val request = object : JsonObjectRequest(Request.Method.POST,
                Constants.urlPosition(),
                json,
                Response.Listener<JSONObject> {
                    response ->

                    response.put("IN5", ubi)
                    val intentT = Intent("trigger-location-actions")
                    intentT.putExtra("message", "service-response")
                    intentT.putExtra("response", response.toString())

                    LocalBroadcastManager.getInstance(this@LocationService).sendBroadcast(intentT)
//                    bus.post(response)

                },
                Response.ErrorListener{ error ->
                    Log.d(tag, "Error Volley: " + error.message)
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

    private fun createNotificationChannel(channelId: String, channelName: String): String{
        val chan = NotificationChannel(channelId,
                channelName, NotificationManager.IMPORTANCE_NONE)
        chan.lightColor = Color.BLUE
        chan.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        val service = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        service.createNotificationChannel(chan)
        return channelId
    }

}