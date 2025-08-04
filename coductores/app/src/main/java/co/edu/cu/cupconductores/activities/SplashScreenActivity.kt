package co.edu.cu.cupconductores.activities

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageView
import co.edu.cu.cupconductores.utils.MySharedPreferences
import co.edu.cu.cupconductores.R

class SplashScreenActivity : AppCompatActivity() {

    lateinit var logoSplash : ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
    }

    override fun onPostResume() {
        super.onPostResume()

        logoSplash = findViewById(R.id.logo)
        val animation = AnimationUtils.loadAnimation(this, R.anim.bounce_animation)

        Thread {
            run {
                runOnUiThread {
                    logoSplash.startAnimation(animation)
                }
                Thread.sleep(3000)

                if (!MySharedPreferences.isLogged(applicationContext)) {
                    startActivity(Intent(this, LoginActivity::class.java))
                } else {
                    startActivity(Intent(this, MainActivity::class.java))
                }
                finish()
            }
        }.start()

    }
}