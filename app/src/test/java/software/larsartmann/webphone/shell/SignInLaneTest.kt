package software.larsartmann.webphone.shell

import android.net.Uri
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import software.larsartmann.webphone.shell.SessionApi.HandoffVerdict
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sign-in lane classifier, pinned PURE ([signInLane]): which lane
 * takes a navigation to the stack's OIDC begin hop. The distinction that
 * matters for a passkey-only IdP is the middle one: NO learned verdict
 * HOLDS the tap instead of guessing the WebView lane, because the detour
 * is the one lane Pocket ID can never complete. The classifier's input is
 * the LEARNED verdict, a type with no transient value: a probe that could
 * not get through teaches nothing, so it reaches this function as `null`,
 * which holds the tap and asks again.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 34])
class SignInLaneTest {
    private val origin = "https://pbx.artmann.tech"

    @Test
    fun `the stack's learned verdict names the lane for the exact begin hop`() {
        val entry = signInEntryUri(origin)
        assertEquals(SignInLane.BROWSER, signInLane(entry, origin, HandoffVerdict.SUPPORTED))
        assertEquals(
            SignInLane.AWAIT_SUPPORT,
            signInLane(entry, origin, null),
            "no learned verdict holds the tap: it never guesses the WebView lane",
        )
        assertEquals(SignInLane.DETOUR, signInLane(entry, origin, HandoffVerdict.UNSUPPORTED))
    }

    @Test
    fun `the begin hop keeps a query and still is the entry`() {
        val withQuery = Uri.parse("$origin${SessionApi.SIGN_IN_ENTRY_PATH}?next=%2Fmessages")
        assertEquals(SignInLane.BROWSER, signInLane(withQuery, origin, HandoffVerdict.SUPPORTED))
        assertEquals(SignInLane.AWAIT_SUPPORT, signInLane(withQuery, origin, null))
    }

    @Test
    fun `nothing but the begin hop is an entry`() {
        val verdicts = listOf(null, HandoffVerdict.SUPPORTED, HandoffVerdict.UNSUPPORTED)
        val lookalikes =
            listOf(
                null,
                "$origin/messages",
                "$origin/api/auth/oauth2/begin/extra",
                "$origin/api/auth/oauth2/beginx",
                "$origin/api/auth/oauth2/callback",
                "$origin/login",
                "https://evil.example${SessionApi.SIGN_IN_ENTRY_PATH}",
                "http://pbx.artmann.tech${SessionApi.SIGN_IN_ENTRY_PATH}",
                "https://pbx.artmann.tech:8443${SessionApi.SIGN_IN_ENTRY_PATH}",
                "cloud.larsartmann.webphone://auth/finish?ticket=t&app_state=a",
            )
        for (link in lookalikes) {
            val uri = link?.let(Uri::parse)
            for (verdict in verdicts) {
                assertEquals(
                    SignInLane.NOT_ENTRY,
                    signInLane(uri, origin, verdict),
                    "$link with verdict $verdict is not a sign-in entry",
                )
            }
        }
    }

    @Test
    fun `the entry follows the configured origin`() {
        val prefixed = "https://pbx.example.org/base/"
        assertEquals(
            "https://pbx.example.org/base${SessionApi.SIGN_IN_ENTRY_PATH}",
            signInEntryUri(prefixed).toString(),
            "an origin with a path prefix keeps it",
        )
        assertEquals(SignInLane.BROWSER, signInLane(signInEntryUri(prefixed), prefixed, HandoffVerdict.SUPPORTED))
        assertEquals(
            SignInLane.NOT_ENTRY,
            signInLane(signInEntryUri(prefixed), origin, HandoffVerdict.SUPPORTED),
            "the same link is not an entry on another origin",
        )
        assertEquals(
            signInEntryUri(origin).toString(),
            signInEntryUri("$origin/").toString(),
            "a trailing slash on the origin changes nothing",
        )
    }
}
