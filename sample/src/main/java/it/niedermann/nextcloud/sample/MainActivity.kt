package it.niedermann.nextcloud.sample

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.nextcloud.android.sso.AccountImporter
import com.nextcloud.android.sso.helper.SingleAccountHelper
import com.nextcloud.android.sso.model.SingleSignOnAccount
import it.niedermann.android.markdown.MarkdownEditorImpl
import it.niedermann.android.markdown.controller.MarkdownController
import it.niedermann.nextcloud.exception.getDebugInfos

class MainActivity : AppCompatActivity(), InterceptableMarkwonMarkdownViewer.OnImageInterceptedListener {
    private lateinit var signOn: Button
    private lateinit var currentUser: TextView
    private lateinit var sampleException: TextView
    private lateinit var toolbar: MarkdownController
    private lateinit var markdownEditor: MarkdownEditorImpl
    private lateinit var markdownViewer: InterceptableMarkwonMarkdownViewer
    private lateinit var externalImagesAlert: LinearLayout
    private lateinit var externalImagesAlertButtonShow: MaterialButton

    private var showExternalImages = false
    private var currentAccount: SingleSignOnAccount? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        signOn = findViewById<MaterialButton>(R.id.signOn)
        currentUser = findViewById(R.id.currentUser)
        sampleException = findViewById(R.id.sampleException)
        toolbar = findViewById(R.id.toolbar)
        markdownEditor = findViewById(R.id.markdown_editor)
        markdownViewer = findViewById(R.id.markdown_viewer)
        externalImagesAlert = findViewById(R.id.external_images_alert)
        externalImagesAlertButtonShow = findViewById(R.id.external_images_alert_button_show)

        markdownViewer.onImageInterceptedListener = this

        signOn.setOnClickListener {
            AccountImporter.pickNewAccount(this)
        }

        sampleException.text = getDebugInfos(this, RuntimeException())

        markdownEditor.registerController(toolbar)

        markdownEditor.setMarkdownStringChangedListener { str ->
            markdownViewer.setMarkdownString(str)
        }
        markdownEditor.setMarkdownString(getString(R.string.markdown_content))

        markdownEditor.setSearchText("and", 2)
        markdownViewer.setSearchText("and", 2)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        AccountImporter.onActivityResult(requestCode, resultCode, data, this) { account ->
            SingleAccountHelper.commitCurrentAccount(this, account.name)
            currentAccount = account
            currentUser.text = account.name
            currentUser.visibility = View.VISIBLE
            markdownEditor.setCurrentSingleSignOnAccount(account, Color.RED)
            markdownViewer.setCurrentSingleSignOnAccount(account, Color.RED)
        }
    }

    private fun showExternalImagesBanner() {
        runOnUiThread {
            externalImagesAlert.visibility = View.VISIBLE
            externalImagesAlertButtonShow.setOnClickListener { unhideExternalImages() }
        }
    }

    private fun unhideExternalImages() {
        showExternalImages = true
        externalImagesAlert.visibility = View.GONE
        markdownViewer.rerender()
    }

    override fun onImageIntercepted(url: String): Boolean {
        val accountUrl = currentAccount?.url
        val urlIsFromSameInstance = accountUrl != null && url.startsWith(accountUrl)
        if (urlIsFromSameInstance) return true

        if (showExternalImages) {
            return true
        }

        showExternalImagesBanner()
        return false
    }
}
