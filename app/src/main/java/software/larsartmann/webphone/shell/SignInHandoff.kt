package software.larsartmann.webphone.shell

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import software.larsartmann.webphone.App
import java.security.SecureRandom
import java.util.Base64

/**
 * The sign-in handoff's RETURN address: the private-use URI the stack's
 * OIDC callback bounces its one-time ticket off, and Android launches
 * the shell with. PAIRED with the manifest's VIEW filter and with
 * webphone's `handoff.AndroidFinishURL` (internal/sso/handoff): change
 * all or none.
 *
 * The scheme is a domain the app's author controls, reversed (RFC 8252
 * §7.1 requires exactly that): `larsartmann.cloud`, NOT the application
 * id's `larsartmann.software` (which resolves nowhere). Host and path
 * are pinned so nothing but the handoff can enter through it.
 */
internal const val HANDOFF_RETURN_SCHEME = "cloud.larsartmann.webphone"
internal const val HANDOFF_RETURN_HOST = "auth"
internal const val HANDOFF_RETURN_PATH = "/finish"
internal const val HANDOFF_PARAM_TICKET = "ticket"
internal const val HANDOFF_PARAM_APP_STATE = "app_state"
internal const val HANDOFF_PARAM_PROOF = "proof"

/** The value naming this shell on the wire: the `shell` query parameter
 *  of the OIDC begin hop and the `X-WebPhone-Shell` header of the ticket
 *  redemption. */
internal const val HANDOFF_SHELL = "android"

/** The shape of every secret the handoff passes through a URL or a
 *  header: the nonce, the proof and the ticket (the shell mints each
 *  from 32 random bytes, which is 43 unpadded base64url characters).
 *  The stack's own gate is the same literal, byte-pinned into the JVM
 *  suite by the vendored fixture `wire/sso-handoff.json`. */
internal val HANDOFF_TOKEN_SHAPE = Regex("^[A-Za-z0-9_-]{16,128}$")

/** What a return link means for the attempt on disk. */
internal enum class ReturnVerdict { ACCEPTED, OTHER_STACK, EXPIRED, OTHER_ATTEMPT }

/**
 * One open sign-in attempt: the nonce the return link must echo, the
 * proof its ticket is bound to, the stack it was opened on, and when.
 * Lives on disk, not in a field: a process kill during the dance (the
 * shell sits behind the browser) must not void a sign-in the user has
 * already completed.
 */
internal data class SignInAttempt(
    val nonce: String,
    val proof: String,
    val origin: String,
    val issuedAtMs: Long,
) {
    companion object {
        private const val PREFERENCES = "webphone-signin-handoff"
        private const val KEY_NONCE = "nonce"
        private const val KEY_PROOF = "proof"
        private const val KEY_ORIGIN = "origin"
        private const val KEY_ISSUED_AT_MS = "issued_at_ms"

        /** 32 random bytes for each secret: unguessable, and inside the
         *  stack's accepted shape. */
        private const val SECRET_BYTES = 32

        /** The stack's own OIDC attempt cookies expire after ten minutes,
         *  so a return link older than that could not be redeemed anyway. */
        private val ATTEMPT_TTL_MS = 10 * 60 * 1000L

        private val random = SecureRandom()

        /** Open a fresh attempt on the current stack. A second tap while
         *  one is open simply supersedes it: the older dance's return link
         *  then fails the nonce check below. */
        fun issue(clock: () -> Long): SignInAttempt =
            SignInAttempt(
                nonce = secret(),
                proof = secret(),
                origin = App.origin,
                issuedAtMs = clock(),
            )

        /** The attempt on disk, or null when none is open (an attempt
         *  saved without its proof is not one: nothing can redeem it). */
        fun of(context: Context): SignInAttempt? =
            SignInAttempt(
                nonce = preferences(context).getString(KEY_NONCE, "").orEmpty(),
                proof = preferences(context).getString(KEY_PROOF, "").orEmpty(),
                origin = preferences(context).getString(KEY_ORIGIN, "").orEmpty(),
                issuedAtMs = preferences(context).getLong(KEY_ISSUED_AT_MS, 0L),
            ).takeIf { it.nonce.isNotEmpty() && it.proof.isNotEmpty() }

        private fun secret(): String {
            val bytes = ByteArray(SECRET_BYTES)
            random.nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        private fun preferences(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    }

    fun persist(context: Context) {
        preferences(context).edit {
            putString(KEY_NONCE, nonce)
            putString(KEY_PROOF, proof)
            putString(KEY_ORIGIN, origin)
            putLong(KEY_ISSUED_AT_MS, issuedAtMs)
        }
    }

    /** Close the attempt. Single use by construction: the ticket dies
     *  with it, redeemed or not, and so does the proof. */
    fun drop(context: Context) {
        preferences(context).edit { clear() }
    }

    /** Judge a return link against this attempt. Pure (pinned). */
    fun verdictFor(
        currentOrigin: String,
        appState: String,
        nowMs: Long,
    ): ReturnVerdict =
        when {
            origin != currentOrigin -> ReturnVerdict.OTHER_STACK
            nowMs - issuedAtMs > ATTEMPT_TTL_MS -> ReturnVerdict.EXPIRED
            appState != nonce -> ReturnVerdict.OTHER_ATTEMPT
            else -> ReturnVerdict.ACCEPTED
        }
}

/** A return link that passed the nonce fence: the ticket to redeem and
 *  the proof of the attempt it answers. The two travel together from
 *  here on, so no caller can pair a ticket with another attempt's proof. */
internal data class HandoffClaim(
    val ticket: String,
    val proof: String,
)

/** What the shell LEARNED about ONE stack's handoff support. Keyed by
 *  origin: a verdict learned on the old stack must not follow the user
 *  onto a stack they just switched to. */
internal data class HandoffSupportVerdict(
    val origin: String,
    val verdict: SessionApi.HandoffVerdict,
)

/**
 * The sign-in handoff: the shell hands the stack's OIDC dance to the
 * SYSTEM browser, and the stack hands the fresh session back through a
 * one-time ticket.
 *
 * WHY a browser at all: the in-shell "auth detour" ([navigationVerdict])
 * stays as the FALLBACK lane, but it is not the Pocket ID path. RFC 8252
 * §8.12 forbids embedded user-agents for authorization requests, and the
 * stack's IdP makes the rule bite. Pocket ID is passkey-ONLY, and in a
 * WebView's FOR_APP WebAuthn mode Android signs the ceremony with the
 * APP's origin (`android:apk-key-hash:…`), not the web origin. Pocket ID
 * accepts exactly its own App URL as an origin (`RPOrigins:
 * []string{deps.AppURL}`, backend/internal/webauthn/service.go) and
 * declined to change that (pocket-id/pocket-id#1845, closed NOT_PLANNED
 * 2026-10-15: "open the login page in an external browser"). No
 * assetlinks file bridges that gap. The system browser can, because a
 * browser's WebAuthn origin IS the web origin: so the dance runs where
 * the user's passkeys already live, in Chrome Custom Tabs (the user's
 * default browser, inside the shell's task, so Back returns to the app).
 *
 * THE CONTRACT (webphone `internal/sso/handoff/handoff.go` owns the wire
 * names; the cross-repo table both halves are tested against is
 * `docs/drafts/2026-11-28_webphone-oidc-shell-handoff.md`):
 *
 * 1. The shell asks the stack whether it speaks the handoff at all
 *    (`GET /api/auth/oauth2/shell` → 204). A stack that predates the
 *    contract keeps the WebView lane: never a split-brain in which the
 *    browser signs in and the shell does not.
 * 2. Tapping the island's Pocket ID door launches
 *    `/api/auth/oauth2/begin?shell=android&app_state=<nonce>&proof=<secret>`
 *    in the browser.
 * 3. The stack's callback parks the IdP's verdict under a one-time
 *    ticket and delivers NO cookie to the browser. It bounces the ticket
 *    off the return address
 *    (`cloud.larsartmann.webphone://auth/finish?app_state=…&ticket=…`),
 *    and Android launches the shell with it.
 * 4. The shell redeems the ticket out-of-band
 *    (`GET /api/auth/oauth2/finish?ticket=…` with the `X-WebPhone-Shell`
 *    and `X-WebPhone-Shell-Proof` headers) through the ONE cookie store.
 *    The session is BORN at that redemption, never at the callback, so an
 *    abandoned handoff leaves nothing behind; then the shell re-wires,
 *    and the session never touches the browser's jar.
 *
 * THREE SECRETS, THREE FENCES. A ticket is a bearer credential for the
 * session it redeems, and anyone who finishes a handoff dance can obtain
 * one for their OWN account.
 *
 * - The NONCE (`app_state`) is the shell's fence against a forged return
 *   link: such a link carrying an attacker's own ticket would otherwise
 *   sign the shell into that account. The shell opens every attempt with
 *   a random nonce and requires the return link to echo it.
 * - The PROOF is the ticket's binding to the one attempt that started
 *   it. The return scheme is claimable by any app on the device (RFC 8252
 *   §7.2), so a rogue app can catch the return link and hold the ticket.
 *   It never holds the proof, which rides only the begin hop and the
 *   redemption: the stack keeps its digest and refuses, without burning
 *   the ticket, a redemption that cannot present it.
 * - The `X-WebPhone-Shell` header is the browser's fence: a navigation,
 *   an image or a form cannot carry one, so no cross-site page can spend
 *   a ticket into a browser's jar.
 *
 * WHAT IS LEARNED about the stack: only a DEFINITIVE answer (SUPPORTED,
 * UNSUPPORTED) is kept. A transient one (UNREACHABLE) says nothing about
 * the stack and is never stored: a tunnel flap at the signed-out resume
 * must not steer the user's next tap, minutes later on a healthy link,
 * into the WebView lane, which is the one lane a passkey-only IdP cannot
 * complete (the same failure class as the boolean session probe this
 * repo retired). A tap that finds no stored verdict asks afresh and
 * holds for THAT answer.
 *
 * An object like the other engines and seams: the attempt is a fact on
 * disk, the learned verdict and the ask in flight are per-process facts
 * about ONE stack origin.
 */
internal object SignInHandoff {
    private const val TAG = "SignInHandoff"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The learned verdicts, definitive answers only (see the class doc). */
    private val learned = MutableStateFlow<HandoffSupportVerdict?>(null)

    /** The ask in flight and the origin it asks: one at a time per
     *  origin. Both are guarded by this object's monitor ([ask]). */
    private var askingOrigin: String? = null
    private var asking: Deferred<SessionApi.HandoffSupport>? = null

    /** Test seams (the production defaults are the real wire and the real
     *  browser): the capability probe, the browser launch, and the wall
     *  clock the attempt TTL reads. */
    internal var probe: () -> SessionApi.HandoffSupport = { SessionApi.probeSignInHandoff() }
    internal var openBrowser: (Context, Uri) -> Boolean = ::openInBrowser
    internal var nowMs: () -> Long = { System.currentTimeMillis() }

    /** The current origin's LEARNED verdict, or null while there is none
     *  (never asked, only transient answers so far, or asked of a
     *  different stack). */
    fun support(): SessionApi.HandoffVerdict? = supportOf(learned.value, App.origin)

    /** Suspend for the answer of the shell's ask of the current stack,
     *  whichever it is (a definitive verdict or UNREACHABLE). An ask
     *  already in flight is shared; otherwise one starts here. The
     *  caller bounds the wait: a dead stack never answers. */
    suspend fun awaitSupport(): SessionApi.HandoffSupport = ask().await()

    /** Ask the current stack whether it speaks the handoff. Single-flight
     *  per origin and safe to call from every resume: the wire path calls
     *  it whenever the session resume comes back signed-out, so a
     *  definitive verdict is normally in hand long before the user
     *  reaches the login card. */
    fun learnSupport() {
        ask()
    }

    /** The writer's single seam for the LEARNED verdict (the pins preset
     *  one without a wire). A transient answer has no verdict to teach:
     *  the type has no such value. */
    internal fun teach(
        origin: String,
        verdict: SessionApi.HandoffVerdict,
    ) {
        learned.value = HandoffSupportVerdict(origin, verdict)
    }

    /** Hand one sign-in entry to the browser and open an attempt for it.
     *  False means no browser took the entry: the caller then keeps the
     *  navigation in the shell (the WebView lane) and no attempt opens. */
    fun begin(
        context: Context,
        entry: Uri,
    ): Boolean {
        val attempt = SignInAttempt.issue(nowMs)
        val launch =
            entry
                .buildUpon()
                .appendQueryParameter(SessionApi.HANDOFF_PARAM_SHELL, HANDOFF_SHELL)
                .appendQueryParameter(HANDOFF_PARAM_APP_STATE, attempt.nonce)
                .appendQueryParameter(HANDOFF_PARAM_PROOF, attempt.proof)
                .build()
        if (!openBrowser(context, launch)) {
            Log.i(TAG, "sign-in handoff: no browser took the entry; the shell keeps it")
            return false
        }
        attempt.persist(context)
        Log.i(TAG, "sign-in handoff: entry handed to the browser (${entry.host})")
        return true
    }

    /** Claim the return link of the attempt THIS shell opened, as the
     *  ticket together with the proof that attempt was begun with. Both
     *  facts are non-null because the deep-link intake ([signInReturn])
     *  hands over only a complete link. Null, and no network, for every
     *  return link that is not the answer to a live attempt of the
     *  current stack. */
    fun claimReturnLink(
        context: Context,
        ticket: String,
        appState: String,
    ): HandoffClaim? {
        val attempt = SignInAttempt.of(context)
        if (attempt == null) {
            Log.i(TAG, "sign-in handoff: return link without an open attempt — ignored")
            return null
        }
        val verdict = attempt.verdictFor(App.origin, appState, nowMs())
        if (verdict == ReturnVerdict.ACCEPTED) {
            attempt.drop(context)
            Log.i(TAG, "sign-in handoff: return link accepted")
            return HandoffClaim(ticket = ticket, proof = attempt.proof)
        }
        // A foreign link must NOT void the attempt: a forged or replayed
        // return link may arrive while the user is still mid-dance.
        if (verdict != ReturnVerdict.OTHER_ATTEMPT) attempt.drop(context)
        Log.i(TAG, "sign-in handoff: return link ignored ($verdict)")
        return null
    }

    /** The one ask per origin. Synchronized on this object because the
     *  wire path asks from IO and a held tap from the main thread: two
     *  callers racing the same stack must share one probe, and the two
     *  fields must never disagree. */
    @Synchronized
    private fun ask(): Deferred<SessionApi.HandoffSupport> {
        val origin = App.origin
        val inFlight = asking
        if (inFlight != null && inFlight.isActive && askingOrigin == origin) return inFlight
        return scope
            .async {
                val answer =
                    runCatching { probe() }
                        .getOrDefault(SessionApi.HandoffSupport.UNREACHABLE)
                Log.i(TAG, "sign-in handoff: $origin answered $answer")
                SessionApi.handoffVerdictOf(answer)?.let { learned.value = HandoffSupportVerdict(origin, it) }
                answer
            }.also {
                asking = it
                askingOrigin = origin
            }
    }

    private fun supportOf(
        learned: HandoffSupportVerdict?,
        origin: String,
    ): SessionApi.HandoffVerdict? = learned?.takeIf { it.origin == origin }?.verdict

    /** Chrome Custom Tabs first (the user's default browser, in the
     *  shell's task); a plain browser tab when the Custom Tab intent has
     *  no taker; false when the device has no browser at all. A browser
     *  without Custom Tabs support opens the view intent as an ordinary
     *  tab, so the default browser is always the one that answers: the
     *  one holding the user's Pocket ID session and passkeys. */
    internal fun openInBrowser(
        context: Context,
        url: Uri,
    ): Boolean {
        val customTab =
            CustomTabsIntent.Builder().build().intent.apply {
                data = url
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
        if (runCatching { context.startActivity(customTab) }.isSuccess) return true
        val browser = Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE)
        if (context.packageManager.resolveActivity(browser, PackageManager.MATCH_DEFAULT_ONLY) == null) {
            return false
        }
        return runCatching { context.startActivity(browser) }.isSuccess
    }
}

/** The stack's OIDC begin hop on the given origin: the one navigation the
 *  shell hands to the browser instead of loading itself. */
internal fun signInEntryUri(origin: String): Uri = (origin.trimEnd('/') + SessionApi.SIGN_IN_ENTRY_PATH).toUri()
