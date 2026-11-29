package software.larsartmann.webphone.shell

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.webkit.WebResourceRequest
import androidx.test.core.app.ActivityScenario
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import software.larsartmann.webphone.App
import software.larsartmann.webphone.R
import software.larsartmann.webphone.shell.SessionApi.HandoffVerdict
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The WebView clients' delegation seams: the pure [navigationVerdict]
 * policy wired through `shouldOverrideUrlLoading` (scope guard live,
 * not just pure), the transport-vs-HTTP error split (overlay on
 * main-frame TRANSPORT failure only — HTTP error pages RENDER), and
 * the download policy (same-origin → DownloadManager with the session
 * cookie; foreign → system hand-off, never a cookie leak).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 34])
class WebSurfacePolicyTest {
    private val origin = "https://pbx.artmann.tech"

    @Before
    fun keepTheShellUnwired() {
        CallLayer.wiringEnabled = false
        // One classloader per test CLASS: a sibling test's handoff state
        // must not leak into this one. A verdict for another origin reads
        // as UNKNOWN for the current one, and the probe seam must never
        // reach the real stack (a held tap re-asks it).
        SignInHandoff.teach("https://stale.invalid", HandoffVerdict.UNSUPPORTED)
        SignInHandoff.probe = { SessionApi.HandoffSupport.UNSUPPORTED }
        SignInHandoff.openBrowser = SignInHandoff::openInBrowser
    }

    private class FakeRequest(
        private val uri: Uri,
        private val mainFrame: Boolean = true,
        private val redirect: Boolean = false,
        private val method: String = "GET",
    ) : WebResourceRequest {
        override fun getUrl(): Uri = uri

        override fun isForMainFrame(): Boolean = mainFrame

        override fun isRedirect(): Boolean = redirect

        override fun hasGesture(): Boolean = true

        override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()

        override fun getMethod(): String = method
    }

    /** MainActivity's battery-exemption ask fires at launch — drain it
     *  before asserting on hand-off intents. */
    private fun drainStartedActivities(activity: MainActivity) {
        while (shadowOf(activity).nextStartedActivity != null) {
            // discard
        }
    }

    @Test
    fun `scope guard is wired through shouldOverrideUrlLoading`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient
                drainStartedActivities(activity)
                // Same-origin navigation: the WebView loads it itself.
                assertFalse(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("$origin/messages")),
                    ),
                    "same-origin navigations load in the shell",
                )
                assertNull(shadowOf(activity).nextStartedActivity, "no hand-off fired")

                // Foreign host: returns true AND hands off to the system.
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("https://evil.example/phish")),
                    ),
                    "foreign hosts never render in the shell",
                )
                val handOff = shadowOf(activity).nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, handOff?.action)
                assertEquals(Uri.parse("https://evil.example/phish"), handOff?.data)

                // Non-web scheme: system handler, never the WebView.
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("tel:+491701234567")),
                    ),
                    "tel: hands off to the dialer",
                )
                assertEquals(
                    Uri.parse("tel:+491701234567"),
                    shadowOf(activity).nextStartedActivity?.data,
                )
            }
        }
    }

    @Test
    fun `transport failure raises the overlay only for the main frame`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface

                surface.onMainFrameTransportFailure(isMainFrame = false)
                assertFalse(surface.offlineVisible(), "sub-resource failures stay quiet")

                surface.onMainFrameTransportFailure(isMainFrame = true)
                assertTrue(surface.offlineVisible(), "main-frame transport failure raises the overlay")
            }
        }
    }

    @Test
    fun `an oidc redirect detour keeps the idp in-shell until the dance comes home`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                // The DETOUR lane, stated, not inherited: this stack does
                // not speak the sign-in handoff, so the begin hop is an
                // ordinary same-origin navigation.
                SignInHandoff.teach(origin, HandoffVerdict.UNSUPPORTED)
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient
                drainStartedActivities(activity)

                // The island's OIDC begin is same-origin: loads itself.
                assertFalse(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("$origin/api/auth/oauth2/begin")),
                    ),
                )

                // The origin's 302 to the IdP IS consulted on modern
                // Chromium (R03, emulator-proven 2026-10-27): the
                // main-frame server redirect blesses the detour in-shell.
                val idp = "https://auth.artmann.tech/authorize?client_id=x"
                assertFalse(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse(idp), redirect = true),
                    ),
                    "the origin's own 302 continues in-shell",
                )
                assertEquals(Uri.parse(idp), surface.authDetourUri())

                // The IdP page commits: idempotent — same authority, the
                // detour is already live (the commit-side hook stays as
                // the belt for unjudged commits, e.g. cross-origin POSTs).
                client.doUpdateVisitedHistory(surface.currentWebView(), idp, false)
                assertEquals(Uri.parse(idp), surface.authDetourUri())

                // On the IdP, its OWN consulted links stay in-shell…
                assertFalse(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("https://auth.artmann.tech/login/passkey")),
                    ),
                    "the IdP's own pages continue the dance in-shell",
                )
                // …a THIRD host is still foreign…
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("https://evil.example/phish")),
                    ),
                    "a third host never renders, even mid-detour",
                )
                // …and the origin is always in-shell.
                assertFalse(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("$origin/api/session")),
                    ),
                )

                // The IdP 302s home: the callback commit ends the detour…
                client.doUpdateVisitedHistory(
                    surface.currentWebView(),
                    "$origin/api/auth/oauth2/callback?code=c&state=s",
                    false,
                )
                assertNull(surface.authDetourUri())
                // …the IdP authority is foreign again.
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("https://auth.artmann.tech/login")),
                    ),
                    "after the dance the IdP authority hands off again",
                )
            }
        }
    }

    @Test
    fun `a server redirect blesses the detour but a click never does`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient
                drainStartedActivities(activity)

                // The R03 seam: a main-frame server redirect from clean
                // ground is the origin's own chain — blessed, in-shell.
                val idp = "https://auth.artmann.tech/authorize"
                assertFalse(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse(idp), redirect = true),
                    ),
                    "redirect blesses and loads in-shell",
                )
                assertEquals(Uri.parse(idp), surface.authDetourUri())

                // Mid-detour, a redirect to a THIRD host stays foreign
                // (single-authority policy; multi-host IdP is the open
                // operator question) — handed off, detour untouched.
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("https://evil.example/next"), redirect = true),
                    ),
                    "a third-host redirect hands off mid-detour",
                )
                assertEquals(Uri.parse(idp), surface.authDetourUri())

                // A sub-frame redirect never blesses (iframes don't aim
                // the top-level session WebView).
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("https://other.example/frame"), mainFrame = false, redirect = true),
                    ),
                    "iframe redirects never bless",
                )
                assertEquals(Uri.parse(idp), surface.authDetourUri())

                // Non-web scheme redirects (absurd, but) hand off — the
                // bless rule is http(s) only.
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("tel:+49170"), redirect = true),
                    ),
                )
                assertEquals(Uri.parse(idp), surface.authDetourUri())

                // Home: the origin commit clears the blessing.
                client.doUpdateVisitedHistory(
                    surface.currentWebView(),
                    "$origin/api/auth/oauth2/callback?code=c",
                    false,
                )
                assertNull(surface.authDetourUri())

                // And the SAME IdP URL as a user click is a plain
                // hand-off — W105 (external link) is untouched.
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        surface.currentWebView(),
                        FakeRequest(Uri.parse("$idp/login")),
                    ),
                    "a click on a foreign host never enters the shell",
                )
                assertNull(surface.authDetourUri())
                val handOff = shadowOf(activity).nextStartedActivity
                assertEquals(Uri.parse("$idp/login"), handOff?.data)
            }
        }
    }

    @Test
    fun `onPageStarted is the belt - foreign start blesses, origin start clears`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient

                // A foreign page start (unjudged arrival, e.g. a
                // cross-origin POST response) blesses the detour…
                val idp = "https://auth.artmann.tech/authorize"
                client.onPageStarted(surface.currentWebView(), idp, null)
                assertEquals(Uri.parse(idp), surface.authDetourUri(), "start blesses")

                // …idempotently (same authority — the stored handle
                // tracks the latest page, the verdict keys on the
                // authority, so the blessing stays live on it)…
                client.onPageStarted(surface.currentWebView(), "https://auth.artmann.tech/login", null)
                assertEquals(
                    Uri.parse("https://auth.artmann.tech/login"),
                    surface.authDetourUri(),
                    "same-authority start keeps the blessing live",
                )

                // …and an origin page start ends the detour.
                client.onPageStarted(surface.currentWebView(), "$origin/messages", null)
                assertNull(surface.authDetourUri(), "origin start clears")
            }
        }
    }

    @Test
    fun `loadUri loads same-origin deep links and refuses foreign ones`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface

                surface.loadUri(Uri.parse("$origin/messages/42"))
                assertEquals(
                    "$origin/messages/42",
                    shadowOf(surface.currentWebView()).lastLoadedUrl,
                )

                // Defense in depth: even a manifest mis-declaration can
                // never aim the cookie-bearing WebView at a foreign page.
                surface.loadUri(Uri.parse("https://evil.example/phish"))
                assertEquals(
                    "$origin/messages/42",
                    shadowOf(surface.currentWebView()).lastLoadedUrl,
                    "foreign deep links are never loaded",
                )
            }
        }
    }

    @Test
    fun `main-frame HTTP errors render as pages not the offline overlay`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient

                // POLICY (W111): the proxy's 502 and the origin's styled
                // 404 are the origin's own error contract — pages render,
                // the overlay is reserved for "stack unreachable".
                client.onReceivedHttpError(
                    surface.currentWebView(),
                    FakeRequest(Uri.parse("$origin/nope"), mainFrame = true),
                    android.webkit.WebResourceResponse(
                        "text/html",
                        "utf-8",
                        502,
                        "Bad Gateway",
                        emptyMap(),
                        null,
                    ),
                )
                assertFalse(surface.offlineVisible(), "HTTP error pages must render, not be masked")
            }
        }
    }

    @Test
    fun `same-origin downloads enqueue with the session cookie, foreign ones hand off`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val surface = activity.webSurface
                val downloads =
                    activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                drainStartedActivities(activity)

                // A session cookie exists (the WebView login minted it) —
                // the same-origin request must carry it without crashing.
                android.webkit.CookieManager
                    .getInstance()
                    .setCookie("$origin/", "wp-session=t")

                surface.handleDownload(
                    "$origin/api/messages/42/attachments/photo.jpg",
                    "attachment; filename=\"photo.jpg\"",
                    "image/jpeg",
                )
                assertEquals(1, shadowOf(downloads).requestCount, "same-origin download enqueued")
                assertNull(shadowOf(activity).nextStartedActivity, "no hand-off for same-origin")

                surface.handleDownload("https://cdn.example/f.exe", null, null)
                assertEquals(
                    1,
                    shadowOf(downloads).requestCount,
                    "foreign downloads never touch DownloadManager",
                )
                val handOff = shadowOf(activity).nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, handOff?.action, "foreign download hands off")
                assertEquals(Uri.parse("https://cdn.example/f.exe"), handOff?.data)
            }
        }
    }

    @Test
    fun `download file names come from the header, the URL, or nowhere`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val surface = activity.webSurface

                assertEquals(
                    "photo.jpg",
                    surface.downloadFileName("attachment; filename=\"photo.jpg\"", "$origin/api/x"),
                    "quoted Content-Disposition filename wins",
                )
                assertEquals(
                    "fax.pdf",
                    surface.downloadFileName("attachment; filename=fax.pdf", "$origin/api/x"),
                    "unquoted Content-Disposition filename wins",
                )
                assertEquals(
                    "export.csv",
                    surface.downloadFileName(null, "$origin/api/export.csv?token=1"),
                    "URL path segment is the fallback",
                )
                assertEquals(
                    "download",
                    surface.downloadFileName(null, "$origin?token=1"),
                    "no name anywhere degrades to 'download'",
                )
                assertEquals(
                    "evil.txt",
                    surface.downloadFileName("attachment; filename=\"..\\/evil.txt\"", "$origin/"),
                    "path separators are stripped from the title",
                )
            }
        }
    }

    /** A browser stand-in for the lane tests: records what the shell
     *  handed over and answers whatever the test needs. */
    private fun recordingBrowser(answer: Boolean = true): MutableList<Uri> {
        val opened = mutableListOf<Uri>()
        SignInHandoff.openBrowser = { _, url ->
            opened += url
            answer
        }
        return opened
    }

    /** A probe that blocks until the test releases it and then answers
     *  what the test chose: the stack's answer is the TEST's to time. */
    private fun heldProbe(answer: SessionApi.HandoffSupport): CountDownLatch {
        val release = CountDownLatch(1)
        SignInHandoff.probe = {
            release.await(5, TimeUnit.SECONDS)
            answer
        }
        return release
    }

    /** Let a held tap's continuation land: the probe answers on IO and
     *  posts back to this (main) thread, so the looper is pumped until
     *  the condition holds. */
    private fun awaitOnMain(
        what: String,
        condition: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(condition(), "the shell never reached: $what")
    }

    private fun MainActivity.loadedEntry(): String? = shadowOf(webSurface.currentWebView()).lastLoadedUrl

    @Test
    fun `a stack that speaks the handoff sends the begin tap to the browser`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                SignInHandoff.teach(origin, HandoffVerdict.SUPPORTED)
                val opened = recordingBrowser()
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient
                val before = shadowOf(surface.currentWebView()).lastLoadedUrl

                assertTrue(
                    client.shouldOverrideUrlLoading(surface.currentWebView(), FakeRequest(signInEntryUri(origin))),
                    "the begin tap is consumed: the system browser takes it",
                )

                val launch = opened.single()
                assertEquals("https", launch.scheme)
                assertEquals("pbx.artmann.tech", launch.host)
                assertEquals(SessionApi.SIGN_IN_ENTRY_PATH, launch.path)
                assertEquals(HANDOFF_SHELL, launch.getQueryParameter(SessionApi.HANDOFF_PARAM_SHELL))
                val attempt = assertNotNull(SignInAttempt.of(activity), "the launch opens the attempt it carries")
                assertEquals(
                    attempt.nonce,
                    launch.getQueryParameter(HANDOFF_PARAM_APP_STATE),
                    "the launch carries the nonce of the attempt it opened",
                )
                assertEquals(
                    attempt.proof,
                    launch.getQueryParameter(HANDOFF_PARAM_PROOF),
                    "and the proof its ticket will be bound to",
                )
                assertEquals(
                    before,
                    shadowOf(surface.currentWebView()).lastLoadedUrl,
                    "the WebView never loads the begin hop on this lane",
                )
            }
        }
    }

    @Test
    fun `without a browser even a supported stack keeps the begin in the shell`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                SignInHandoff.teach(origin, HandoffVerdict.SUPPORTED)
                recordingBrowser(answer = false)
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient

                assertFalse(
                    client.shouldOverrideUrlLoading(surface.currentWebView(), FakeRequest(signInEntryUri(origin))),
                    "no browser took it: the WebView lane loads the entry after all",
                )
                assertNull(SignInAttempt.of(activity), "a hand-off that never happened opens no attempt")
            }
        }
    }

    @Test
    fun `a stack without the handoff keeps the begin tap in the shell`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                val opened = recordingBrowser()
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient

                // The only other learned verdict the lane classifier
                // knows: the stack's own NO. (A probe that could not get
                // through is never learned, so it can never reach this
                // lane by the stale route; it holds the tap instead.)
                SignInHandoff.teach(origin, HandoffVerdict.UNSUPPORTED)
                assertFalse(
                    client.shouldOverrideUrlLoading(surface.currentWebView(), FakeRequest(signInEntryUri(origin))),
                    "UNSUPPORTED must load the begin hop in the WebView",
                )
                assertTrue(opened.isEmpty(), "no verdict but SUPPORTED may open a browser")
            }
        }
    }

    @Test
    fun `only a main-frame GET to the exact begin hop is a sign-in entry`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                App.origin = origin
                SignInHandoff.teach(origin, HandoffVerdict.SUPPORTED)
                val opened = recordingBrowser()
                val surface = activity.webSurface
                val client = surface.currentWebView().webViewClient
                val web = surface.currentWebView()
                val entry = signInEntryUri(origin)

                assertFalse(
                    client.shouldOverrideUrlLoading(web, FakeRequest(entry, method = "POST")),
                    "the begin hop is a GET navigation; a POST is the form lane",
                )
                assertFalse(
                    client.shouldOverrideUrlLoading(web, FakeRequest(entry, mainFrame = false)),
                    "a sub-frame request is never the user's tap",
                )
                for (lookalike in listOf(
                    "$origin${SessionApi.SIGN_IN_ENTRY_PATH}/extra",
                    "$origin${SessionApi.SIGN_IN_ENTRY_PATH}x",
                )) {
                    assertFalse(
                        client.shouldOverrideUrlLoading(web, FakeRequest(Uri.parse(lookalike))),
                        "$lookalike is not the begin hop",
                    )
                }
                // A foreign host's copy of the path is a foreign page
                // like any other: the ordinary verdict hands it to the
                // system, and the handoff never sees it.
                drainStartedActivities(activity)
                assertTrue(
                    client.shouldOverrideUrlLoading(
                        web,
                        FakeRequest(Uri.parse("https://evil.example${SessionApi.SIGN_IN_ENTRY_PATH}")),
                    ),
                    "a foreign begin hop is a system hand-off, never a sign-in entry",
                )
                assertEquals("evil.example", shadowOf(activity).nextStartedActivity?.data?.host)
                assertTrue(opened.isEmpty(), "nothing but the exact begin hop may open a browser")
            }
        }
    }

    @Test
    fun `a tap before the stack answered waits for the answer instead of guessing the lane`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val release = heldProbe(SessionApi.HandoffSupport.SUPPORTED)
            val opened = mutableListOf<Uri>()
            try {
                scenario.onActivity { activity ->
                    App.origin = origin
                    SignInHandoff.openBrowser = { _, url ->
                        opened += url
                        true
                    }
                    val surface = activity.webSurface
                    val client = surface.currentWebView().webViewClient
                    val web = surface.currentWebView()
                    val before = shadowOf(web).lastLoadedUrl

                    assertTrue(
                        client.shouldOverrideUrlLoading(web, FakeRequest(signInEntryUri(origin))),
                        "the tap is consumed while the answer is outstanding",
                    )
                    assertTrue(
                        client.shouldOverrideUrlLoading(web, FakeRequest(signInEntryUri(origin))),
                        "a second tap during the hold is consumed too, never queued",
                    )
                    assertTrue(opened.isEmpty(), "no lane is chosen before the stack answers")
                    assertEquals(before, shadowOf(web).lastLoadedUrl, "the WebView is idle during the hold")

                    // Another caller asks while the probe is out (the
                    // signed-out resume does exactly this): one probe is
                    // in flight, so the tap must not stack a second.
                    SignInHandoff.learnSupport()
                }

                // The stack answers. The held tap resumes on the main
                // thread, this one, once its continuation is posted.
                release.countDown()
                awaitOnMain("the browser hand-off") { opened.isNotEmpty() }

                assertEquals(1, opened.size, "exactly one hand-off for the held tap")
                scenario.onActivity { activity ->
                    val launch = opened.single()
                    assertEquals(
                        SessionApi.SIGN_IN_ENTRY_PATH,
                        launch.path,
                        "a SUPPORTED answer takes the browser lane",
                    )
                    val attempt =
                        assertNotNull(SignInAttempt.of(activity), "the held tap opens its attempt once handed over")
                    assertEquals(attempt.nonce, launch.getQueryParameter(HANDOFF_PARAM_APP_STATE))
                    assertEquals(attempt.proof, launch.getQueryParameter(HANDOFF_PARAM_PROOF))
                    assertEquals(HandoffVerdict.SUPPORTED, SignInHandoff.support(), "a definitive answer is learned")
                }
                assertNotEquals(
                    noticeText(),
                    ShadowToast.getTextOfLatestToast(),
                    "a quick answer needs no notice",
                )
            } finally {
                release.countDown()
            }
        }
    }

    @Test
    fun `a late no from the stack releases the held tap to the WebView lane`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val release = heldProbe(SessionApi.HandoffSupport.UNSUPPORTED)
            lateinit var surface: WebSurface
            try {
                scenario.onActivity { activity ->
                    App.origin = origin
                    recordingBrowser()
                    surface = activity.webSurface
                    assertTrue(
                        surface.currentWebView().webViewClient.shouldOverrideUrlLoading(
                            surface.currentWebView(),
                            FakeRequest(signInEntryUri(origin)),
                        ),
                    )
                }

                release.countDown()
                awaitOnMain("the WebView lane") {
                    shadowOf(surface.currentWebView()).lastLoadedUrl == signInEntryUri(origin).toString()
                }

                scenario.onActivity { activity ->
                    assertNull(SignInAttempt.of(activity), "the WebView lane opens no attempt")
                    assertEquals(HandoffVerdict.UNSUPPORTED, SignInHandoff.support(), "the stack's own no is learned")
                }
            } finally {
                release.countDown()
            }
        }
    }

    @Test
    fun `a stack that never answers releases the held tap after the bound and says so while it holds`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val release = heldProbe(SessionApi.HandoffSupport.UNSUPPORTED)
            lateinit var activity: MainActivity
            var before: String? = null
            try {
                scenario.onActivity { launched ->
                    activity = launched
                    App.origin = origin
                    recordingBrowser()
                    before = activity.loadedEntry()
                    assertTrue(
                        activity.webSurface.currentWebView().webViewClient.shouldOverrideUrlLoading(
                            activity.webSurface.currentWebView(),
                            FakeRequest(signInEntryUri(origin)),
                        ),
                        "the tap is held",
                    )
                }

                // Inside the notice window the hold is silent.
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SIGN_IN_HOLD_NOTICE_MS - 500))
                assertEquals(before, activity.loadedEntry(), "the tap is still held")
                assertNotEquals(
                    noticeText(),
                    ShadowToast.getTextOfLatestToast(),
                    "a short hold is silent",
                )

                // Past the bound: the WebView lane, and the notice that
                // explained the hold on the way.
                shadowOf(Looper.getMainLooper()).idleFor(
                    Duration.ofMillis(SIGN_IN_SUPPORT_WAIT_MS - SIGN_IN_HOLD_NOTICE_MS + 1_500),
                )
                assertEquals(
                    signInEntryUri(origin).toString(),
                    activity.loadedEntry(),
                    "a dead stack must not eat the tap forever",
                )
                assertEquals(noticeText(), ShadowToast.getTextOfLatestToast(), "a hold that looks dead says so")
                assertNull(SignInHandoff.support(), "no answer, nothing learned")
            } finally {
                release.countDown()
            }
        }
    }

    @Test
    fun `back abandons the held tap`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val release = heldProbe(SessionApi.HandoffSupport.SUPPORTED)
            val opened = mutableListOf<Uri>()
            lateinit var activity: MainActivity
            try {
                scenario.onActivity { launched ->
                    activity = launched
                    App.origin = origin
                    SignInHandoff.openBrowser = { _, url ->
                        opened += url
                        true
                    }
                    val surface = activity.webSurface
                    assertTrue(
                        surface.currentWebView().webViewClient.shouldOverrideUrlLoading(
                            surface.currentWebView(),
                            FakeRequest(signInEntryUri(origin)),
                        ),
                        "the tap is held",
                    )

                    // The user steps away from the login page.
                    surface.goBack()
                }

                // The stack answers after the user left.
                release.countDown()
                Thread.sleep(300)
                shadowOf(Looper.getMainLooper()).idle()

                assertTrue(opened.isEmpty(), "a tap the user walked away from never opens the browser")
                assertNotEquals(signInEntryUri(origin).toString(), activity.loadedEntry(), "nor loads the entry")
                assertNull(SignInAttempt.of(activity), "and opens no attempt")
            } finally {
                release.countDown()
            }
        }
    }

    private fun noticeText(): String = RuntimeEnvironment.getApplication().getString(R.string.signin_checking)
}
