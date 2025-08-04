package co.edu.cu.cupconductores.utils

import android.content.Intent
import android.os.Bundle
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import co.edu.cu.cupconductores.R
import com.google.android.material.button.MaterialButton

/**
 *
 * A fragment that shows a list of items as a modal bottom sheet.
 *
 * You can show this modal bottom sheet from your activity like this:
 * <pre>
 *    SingleActionFragment.newInstance(30).show(supportFragmentManager, "dialog")
 * </pre>
 */
class SingleActionFragment : BottomSheetDialogFragment() {

    private lateinit var btnNegativeAction   : Button
    private lateinit var btnPositiveAction   : Button
    private lateinit var imageViewActionIcon : ImageView
    private lateinit var btnBack             : ImageButton
    private lateinit var textViewMessage     : TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        val layoutSheet = inflater.inflate(R.layout.modal_single_action_fragment, container, false)
        instanceElements(layoutSheet)

        val actionFlow    = this.requireArguments().getString("action-flow") ?: ""
        val messageToShow = this.requireArguments().getString("message") ?: ""
        loadFlow(actionFlow, messageToShow)
        loadActions(actionFlow)

        return layoutSheet
    }

    private fun instanceElements(layoutSheet: View) {
        btnNegativeAction   = layoutSheet.findViewById(R.id.btn_single_action_alert_negative)
        btnPositiveAction   = layoutSheet.findViewById(R.id.btn_single_action_alert_positive)
        imageViewActionIcon = layoutSheet.findViewById(R.id.single_action_alert_image)
        btnBack             = layoutSheet.findViewById(R.id.btn_back_singleAction)
        textViewMessage     = layoutSheet.findViewById(R.id.textView_title_single_action_alert)
    }

    private fun loadFlow(action: String, message: String) {
        textViewMessage.text = message
        when (action) {
            "logout" -> {
                btnBack.visibility = View.GONE
                imageViewActionIcon.setImageResource(R.drawable.baseline_question_mark_24)
            }
            "location-permission", "notifications-permission", "fine-location" -> {
                imageViewActionIcon.setImageResource(R.drawable.baseline_info_24)
                btnPositiveAction.text = getString(R.string.setUp)
                btnNegativeAction.text = getString(R.string.noThanks)
            }
            else -> print("")
        }
    }

    private fun loadActions(flow: String) {
        btnPositiveAction.setOnClickListener {
            when (flow) {
                "logout" -> {
                    val intent = Intent("trigger-home-actions")
                    intent.putExtra("message", "sign-out-action")
                    context?.let { it1 -> LocalBroadcastManager.getInstance(it1).sendBroadcast(intent) }
                    this.dismiss()
                }
                "location-permission" -> {
                    val intent = Intent("trigger-home-actions")
                    intent.putExtra("message", "open-location-settings")
                    context?.let { it1 -> LocalBroadcastManager.getInstance(it1).sendBroadcast(intent) }
                    this.dismiss()
                }
                "fine-location" -> {
                    val intent = Intent("trigger-home-actions")
                    intent.putExtra("message", "fine-location-settings")
                    context?.let { it1 -> LocalBroadcastManager.getInstance(it1).sendBroadcast(intent) }
                    this.dismiss()
                }
                "notifications-permission" -> {
                    val intent = Intent("trigger-home-actions")
                    intent.putExtra("message", "open-notification-settings")
                    context?.let { it1 -> LocalBroadcastManager.getInstance(it1).sendBroadcast(intent) }
                    this.dismiss()
                }
                else -> print("")
            }

        }

        btnNegativeAction.setOnClickListener {
            this.dismiss()
        }

        btnBack.setOnClickListener {
            this.dismiss()
        }
    }

}