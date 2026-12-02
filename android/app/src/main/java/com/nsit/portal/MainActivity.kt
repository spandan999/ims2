package com.nsit.portal

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.nsit.portal.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val homeUrl = "https://imsnsit.org/imsnsit/"
    private val noticesUrl = "https://www.imsnsit.org/imsnsit/notifications.php"

    private var currentTab = TAB_HOME
    private var noticesLoaded = false
    private val failedTabs = mutableSetOf<Int>()

    private val currentWeb: WebView
        get() = if (currentTab == TAB_HOME) binding.webHome else binding.webNotices

    private fun urlFor(tab: Int) = if (tab == TAB_HOME) homeUrl else noticesUrl

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWebView(binding.webHome, TAB_HOME)
        setupWebView(binding.webNotices, TAB_NOTICES)

        binding.swipe.setColorSchemeResources(R.color.brand)
        binding.swipe.setOnRefreshListener { reloadCurrent() }
        binding.swipe.setOnChildScrollUpCallback { _, _ -> currentWeb.scrollY > 0 }

        binding.retryButton.setOnClickListener { reloadCurrent() }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showTab(TAB_HOME)
                R.id.nav_notices -> showTab(TAB_NOTICES)
            }
            true
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    currentWeb.canGoBack() -> currentWeb.goBack()
                    currentTab != TAB_HOME -> binding.bottomNav.selectedItemId = R.id.nav_home
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        binding.webHome.loadUrl(homeUrl)
        updateTitle()
    }

    private fun showTab(tab: Int) {
        currentTab = tab
        binding.webHome.visibility = if (tab == TAB_HOME) View.VISIBLE else View.GONE
        binding.webNotices.visibility = if (tab == TAB_NOTICES) View.VISIBLE else View.GONE
        if (tab == TAB_NOTICES && !noticesLoaded) {
            noticesLoaded = true
            binding.webNotices.loadUrl(noticesUrl)
        }
        binding.swipe.isRefreshing = false
        binding.progress.visibility = View.INVISIBLE
        binding.errorView.visibility = if (tab in failedTabs) View.VISIBLE else View.GONE
        updateTitle()
    }

    private fun updateTitle() {
        binding.toolbar.setTitle(
            if (currentTab == TAB_HOME) R.string.tab_home else R.string.tab_notices
        )
    }

    private fun reloadCurrent() {
        failedTabs.remove(currentTab)
        binding.errorView.visibility = View.GONE
        // After a failed load the WebView may have no valid URL, so load explicitly.
        val web = currentWeb
        val u = web.url
        if (u.isNullOrEmpty() || u == "about:blank") web.loadUrl(urlFor(currentTab))
        else web.reload()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView(web: WebView, tab: Int) {
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            javaScriptCanOpenWindowsAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(web, true)
        }

        web.setDownloadListener { url, _, _, _, _ ->
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: ActivityNotFoundException) {
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (tab != currentTab) return
                binding.progress.setProgressCompat(newProgress, true)
                binding.progress.visibility =
                    if (newProgress in 0..99) View.VISIBLE else View.INVISIBLE
            }
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView, request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                val host = uri.host.orEmpty()
                if (host == "imsnsit.org" || host.endsWith(".imsnsit.org")) return false
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (_: ActivityNotFoundException) {
                    true
                }
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                if (tab == currentTab) binding.progress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String?) {
                if (tab == currentTab) {
                    binding.swipe.isRefreshing = false
                    binding.progress.visibility = View.INVISIBLE
                }
                CookieManager.getInstance().flush()
            }

            override fun onReceivedError(
                view: WebView, request: WebResourceRequest, error: WebResourceError
            ) {
                if (!request.isForMainFrame) return
                failedTabs.add(tab)
                if (tab == currentTab) {
                    binding.swipe.isRefreshing = false
                    binding.progress.visibility = View.INVISIBLE
                    binding.errorView.visibility = View.VISIBLE
                }
            }

            override fun onPageCommitVisible(view: WebView, url: String?) {
                failedTabs.remove(tab)
                if (tab == currentTab) binding.errorView.visibility = View.GONE
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.webHome.onResume()
        binding.webNotices.onResume()
    }

    override fun onPause() {
        binding.webHome.onPause()
        binding.webNotices.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        binding.webHome.destroy()
        binding.webNotices.destroy()
        super.onDestroy()
    }

    companion object {
        private const val TAB_HOME = 0
        private const val TAB_NOTICES = 1
    }
}
