package software.larsartmann.webphone.shell

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import software.larsartmann.webphone.App
import software.larsartmann.webphone.call.CallEngine
import software.larsartmann.webphone.shell.SessionApi.HandoffSupport
import software.larsartmann.webphone.shell.SessionApi.HandoffVerdict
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
 * The sign-in handoff's own seams (Robolectric for Uri, prefs and the
 * package manager; the wire and the browser are stand-ins): the attempt
 * lifecycle (open, echo, single use, TTL, stack), the nonce fence against
 * a forged return link, the proof every attempt is bound to, what the
 * shell may learn about a stack (definitive answers only), the real
 * browser launcher, and the manifest pairing of the return address.
 *
 * The attempt has NO in-memory form: a return link is always matched
 * against prefs, so a process kill during the dance (the shell sits
 * behind the browser) costs the user nothing. That is why every test
 * here goes through begin/claimReturnLink and never pokes a field.
 *
 * The shell stays unwired: this class names MainActivity (the manifest
 * pin), and the wire path would phone the live stack.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 34])
class SignInHandoffTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val origin = "https://pbx.artmann.tech"
    private val otherOrigin = "https://pbx.example.org"
    private var clock = 1_700_000_000_000L
    private val opened = mutableListOf<Uri>()

    @Before
    fun reset() {
        CallLayer.wiringEnabled = false
        App.origin = origin
        SignInHandoff.nowMs = { clock }
        SignInHandoff.openBrowser = { _, url ->
            opened += url
            true
        }
        SignInHandoff.probe = { HandoffSupport.UNSUPPORTED }
        // One classloader per test CLASS: a sibling's attempt and verdict
        // must not leak. A verdict for another origin reads as UNKNOWN.
        SignInAttempt.of(context)?.drop(context)
        SignInHandoff.teach("https://stale.invalid", HandoffVerdict.UNSUPPORTED)
    }

    @After
    fun restoreSeams() {
        SignInHandoff.openBrowser = SignInHandoff::openInBrowser
    }

    private fun entry(): Uri = signInEntryUri(origin)

    /** Open an attempt and hand back what the shell saved for it. */
    private fun openAttempt(): SignInAttempt {
        assertTrue(SignInHandoff.begin(context, entry()), "a browser stand-in always takes the entry")
        return assertNotNull(SignInAttempt.of(context), "the hand-off opens an attempt")
    }

    @Test
    fun `begin hands the entry to the browser marked with a fresh nonce and proof`() {
        val attempt = openAttempt()

        val launch = opened.single()
        assertEquals("https", launch.scheme)
        assertEquals("pbx.artmann.tech", launch.host)
        assertEquals(SessionApi.SIGN_IN_ENTRY_PATH, launch.path)
        assertEquals(HANDOFF_SHELL, launch.getQueryParameter(SessionApi.HANDOFF_PARAM_SHELL))
        assertEquals(attempt.nonce, launch.getQueryParameter(HANDOFF_PARAM_APP_STATE))
        assertEquals(attempt.proof, launch.getQueryParameter(HANDOFF_PARAM_PROOF))
        assertTrue(HANDOFF_TOKEN_SHAPE.matches(attempt.nonce), "the nonce is inside the stack's accepted shape")
        assertTrue(HANDOFF_TOKEN_SHAPE.matches(attempt.proof), "the proof is inside the stack's accepted shape")
        assertNotEquals(attempt.nonce, attempt.proof, "two secrets, never one wearing two hats")
        assertEquals(attempt, SignInAttempt.of(context))
        assertEquals(
            setOf(SessionApi.HANDOFF_PARAM_SHELL, HANDOFF_PARAM_APP_STATE, HANDOFF_PARAM_PROOF),
            launch.queryParameterNames,
            "exactly the three names the begin hop speaks",
        )
    }

    @Test
    fun `begin keeps the entry's own query and supersedes an open attempt`() {
        val withQuery = Uri.parse("$origin${SessionApi.SIGN_IN_ENTRY_PATH}?next=%2Fmessages")
        SignInHandoff.begin(context, withQuery)
        val first = assertNotNull(SignInAttempt.of(context))
        SignInHandoff.begin(context, withQuery)
        val second = assertNotNull(SignInAttempt.of(context))

        assertNotEquals(first.nonce, second.nonce, "every attempt opens with its own nonce")
        assertNotEquals(first.proof, second.proof, "and its own proof")
        val launch = opened.last()
        assertEquals("/messages", launch.getQueryParameter("next"), "the entry's own query survives")
        assertEquals(second.nonce, launch.getQueryParameter(HANDOFF_PARAM_APP_STATE))
        assertEquals(second.proof, launch.getQueryParameter(HANDOFF_PARAM_PROOF))
    }

    @Test
    fun `a return link is matched against the attempt on disk and yields its claim exactly once`() {
        val attempt = openAttempt()
        val ticket = "t".repeat(43)

        assertEquals(
            HandoffClaim(ticket = ticket, proof = attempt.proof),
            SignInHandoff.claimReturnLink(context, ticket, attempt.nonce),
            "the ticket leaves together with the proof its dance began with",
        )
        assertNull(
            SignInHandoff.claimReturnLink(context, ticket, attempt.nonce),
            "single use: the ticket dies with its attempt, redeemed or not",
        )
        assertNull(SignInAttempt.of(context), "the attempt is closed by the redemption")
    }

    @Test
    fun `a forged return link never yields a claim and never voids the dance`() {
        val attempt = openAttempt()
        val ticket = "t".repeat(43)

        assertNull(SignInHandoff.claimReturnLink(context, ticket, "n".repeat(43)), "a foreign nonce")
        assertNotNull(SignInAttempt.of(context), "a forged link leaves the open attempt alone")
        assertEquals(
            HandoffClaim(ticket, attempt.proof),
            SignInHandoff.claimReturnLink(context, ticket, attempt.nonce),
            "the real link still lands afterwards",
        )
    }

    @Test
    fun `a return link without an attempt is ignored`() {
        assertNull(SignInHandoff.claimReturnLink(context, "t".repeat(43), "n".repeat(43)))
        assertTrue(opened.isEmpty(), "nothing is opened by a link nobody asked for")
    }

    @Test
    fun `an attempt saved without its proof is no attempt`() {
        // The proof is what the stack demands of the redemption: an
        // attempt that cannot present it can never complete, so it must
        // not pose as open either.
        context.getSharedPreferences("webphone-signin-handoff", Context.MODE_PRIVATE).edit {
            putString("nonce", "n".repeat(43))
            putString("origin", origin)
            putLong("issued_at_ms", clock)
        }

        assertNull(SignInAttempt.of(context))
        assertNull(SignInHandoff.claimReturnLink(context, "t".repeat(43), "n".repeat(43)))
    }

    @Test
    fun `an attempt dies with its stack`() {
        val attempt = openAttempt()
        App.origin = otherOrigin

        assertNull(
            SignInHandoff.claimReturnLink(context, "t".repeat(43), attempt.nonce),
            "never redeem on a stack switched away from",
        )
        assertNull(SignInAttempt.of(context), "the stale attempt is dropped")
    }

    @Test
    fun `an attempt outlives the stack's own attempt cookies by nothing`() {
        val attempt = openAttempt()
        val ticket = "t".repeat(43)

        clock += 10 * 60 * 1000L
        assertNotNull(SignInHandoff.claimReturnLink(context, ticket, attempt.nonce), "the last instant inside the TTL")

        val next = openAttempt()
        clock += 10 * 60 * 1000L + 1
        assertNull(SignInHandoff.claimReturnLink(context, ticket, next.nonce), "one instant past it")
        assertNull(SignInAttempt.of(context))
    }

    @Test
    fun `the attempt verdict is pure`() {
        val attempt =
            SignInAttempt(
                nonce = "n".repeat(43),
                proof = "p".repeat(43),
                origin = origin,
                issuedAtMs = 1_000L,
            )
        assertEquals(ReturnVerdict.ACCEPTED, attempt.verdictFor(origin, "n".repeat(43), nowMs = 1_000L))
        assertEquals(
            ReturnVerdict.ACCEPTED,
            attempt.verdictFor(origin, "n".repeat(43), nowMs = 1_000L + 10 * 60 * 1000L),
            "exactly ten minutes is still inside",
        )
        assertEquals(
            ReturnVerdict.EXPIRED,
            attempt.verdictFor(origin, "n".repeat(43), nowMs = 1_000L + 10 * 60 * 1000L + 1),
        )
        assertEquals(ReturnVerdict.OTHER_STACK, attempt.verdictFor(otherOrigin, "n".repeat(43), 1_000L))
        assertEquals(ReturnVerdict.OTHER_ATTEMPT, attempt.verdictFor(origin, "x".repeat(43), 1_000L))
    }

    @Test
    fun `support is learned per origin and can be awaited`() =
        runBlocking {
            SignInHandoff.probe = { HandoffSupport.SUPPORTED }
            assertNull(SignInHandoff.support(), "nothing is known before the first ask")

            SignInHandoff.learnSupport()
            assertEquals(HandoffSupport.SUPPORTED, withTimeout(5_000) { SignInHandoff.awaitSupport() })
            assertEquals(HandoffVerdict.SUPPORTED, SignInHandoff.support())

            App.origin = otherOrigin
            assertNull(
                SignInHandoff.support(),
                "a verdict learned on one stack says nothing about another the user switched to",
            )
        }

    @Test
    fun `learning is single-flight and a throwing probe is an unreachable stack`() =
        runBlocking {
            val release = CountDownLatch(1)
            var probes = 0
            SignInHandoff.probe = {
                probes++
                release.await(5, TimeUnit.SECONDS)
                throw IllegalStateException("transport died")
            }

            SignInHandoff.learnSupport()
            SignInHandoff.learnSupport()
            SignInHandoff.learnSupport()
            release.countDown()

            assertEquals(HandoffSupport.UNREACHABLE, withTimeout(5_000) { SignInHandoff.awaitSupport() })
            assertEquals(1, probes, "concurrent asks share one probe")
            assertNull(SignInHandoff.support(), "a probe that died taught the shell nothing")
        }

    @Test
    fun `a transient answer is never kept and never steers a later tap`() =
        runBlocking {
            val entry = entry()
            // The signed-out resume's probe runs into a tunnel flap.
            SignInHandoff.probe = { HandoffSupport.UNREACHABLE }
            SignInHandoff.learnSupport()
            assertEquals(HandoffSupport.UNREACHABLE, withTimeout(5_000) { SignInHandoff.awaitSupport() })

            assertNull(SignInHandoff.support(), "UNREACHABLE says nothing about the stack, so nothing is learned")
            assertEquals(
                SignInLane.AWAIT_SUPPORT,
                signInLane(entry, origin, SignInHandoff.support()),
                "the next tap asks afresh instead of obeying the stale flap into the dead lane",
            )

            // Minutes later, on a healthy link, the tap's own ask answers.
            var asks = 0
            SignInHandoff.probe = {
                asks++
                HandoffSupport.SUPPORTED
            }
            assertEquals(HandoffSupport.SUPPORTED, withTimeout(5_000) { SignInHandoff.awaitSupport() }, "a FRESH probe")
            assertEquals(1, asks, "the transient answer was not cached: the tap paid one ask")
            assertEquals(HandoffVerdict.SUPPORTED, SignInHandoff.support())
            assertEquals(SignInLane.BROWSER, signInLane(entry, origin, SignInHandoff.support()))
        }

    @Test
    fun `a signed-out wire attempt asks about the stack's handoff support`() =
        runBlocking {
            SignInHandoff.probe = { HandoffSupport.SUPPORTED }

            CallLayer.onSignedOut()

            assertEquals(CallEngine.Registration.OFF, CallEngine.registration.value.status, "the badge says signed out")
            assertEquals(HandoffSupport.SUPPORTED, withTimeout(5_000) { SignInHandoff.awaitSupport() })
        }

    /** The launcher tests opt out of the recorder: the REAL browser
     *  opener is what they prove. */
    private fun useRealLauncher() {
        SignInHandoff.openBrowser = SignInHandoff::openInBrowser
    }

    @Test
    fun `the real launcher opens the entry as a browser view`() {
        useRealLauncher()
        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            val activity = controller.get()
            assertTrue(SignInHandoff.begin(activity, entry()), "Robolectric accepts any activity start")

            val started = shadowOf(activity).nextStartedActivity
            assertEquals(Intent.ACTION_VIEW, started?.action)
            assertEquals(
                setOf(Intent.CATEGORY_BROWSABLE),
                started?.categories,
                "browsers only claim VIEW intents with the BROWSABLE category",
            )
            assertEquals(SessionApi.SIGN_IN_ENTRY_PATH, started?.data?.path)
            val attempt = assertNotNull(SignInAttempt.of(activity))
            assertEquals(attempt.nonce, started?.data?.getQueryParameter(HANDOFF_PARAM_APP_STATE))
            assertEquals(attempt.proof, started?.data?.getQueryParameter(HANDOFF_PARAM_PROOF))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun `the real launcher reports a device without any browser`() {
        useRealLauncher()
        // Robolectric accepts every activity start, so the device is
        // modeled at the seam a real one fails at: nothing resolves, and
        // the framework throws.
        val deviceWithoutBrowser =
            object : ContextWrapper(context) {
                override fun startActivity(intent: Intent): Unit =
                    throw ActivityNotFoundException("no browser on this device")
            }

        assertFalse(SignInHandoff.begin(deviceWithoutBrowser, entry()), "no browser took it")
        assertNull(SignInAttempt.of(context), "a hand-off that never happened opens no attempt")
    }

    @Test
    fun `the real launcher falls back to a plain browser tab when no Custom Tab answers`() {
        useRealLauncher()
        val plainLaunches = mutableListOf<Intent>()
        val onlyPlainBrowser =
            object : ContextWrapper(context) {
                override fun startActivity(intent: Intent) {
                    if (intent.hasExtra(CustomTabsIntent.EXTRA_SESSION)) {
                        throw ActivityNotFoundException("no Custom Tabs provider")
                    }
                    plainLaunches += intent
                }
            }

        assertTrue(SignInHandoff.begin(onlyPlainBrowser, entry()), "the plain tab takes the entry")

        val plain = plainLaunches.single()
        assertEquals(Intent.ACTION_VIEW, plain.action)
        assertTrue(Intent.CATEGORY_BROWSABLE in plain.categories, "a browser only claims BROWSABLE view intents")
        assertEquals(SessionApi.SIGN_IN_ENTRY_PATH, plain.data?.path)
        assertNotNull(SignInAttempt.of(context))
    }

    @Test
    fun `the manifest routes the return address to the shell and nothing else`() {
        val facts = "ticket=${"t".repeat(43)}&app_state=${"n".repeat(43)}"

        fun handlersOf(link: String): List<String> =
            context
                .packageManager
                .queryIntentActivities(
                    Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE),
                    PackageManager.MATCH_DEFAULT_ONLY,
                ).map { it.activityInfo.name }

        assertEquals(
            listOf(MainActivity::class.java.name),
            handlersOf("cloud.larsartmann.webphone://auth/finish?$facts"),
            "the pinned return address reaches the one exported intake",
        )
        assertTrue(handlersOf("cloud.larsartmann.webphone://evil/finish?$facts").isEmpty(), "another host")
        assertTrue(handlersOf("cloud.larsartmann.webphone://auth/other?$facts").isEmpty(), "another path")
    }
}
