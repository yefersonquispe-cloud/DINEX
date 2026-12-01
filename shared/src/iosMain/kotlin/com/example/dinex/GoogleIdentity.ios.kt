@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class, ExperimentalUnsignedTypes::class)

package com.example.dinex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorCodeCanceledLogin
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorDomain
import platform.CoreCrypto.CC_SHA256
import platform.Foundation.*
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import kotlin.coroutines.resume

@Composable
internal actual fun rememberGoogleIdentity(): GoogleIdentity = remember {
    IosGoogleIdentity((NSBundle.mainBundle.objectForInfoDictionaryKey("GOOGLE_IOS_CLIENT_ID") as? String).orEmpty().trim())
}

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
private class IosGoogleIdentity(private val clientId: String) : GoogleIdentity {
    override val available: Boolean = clientId.isNotBlank()

    // El delegado es débil en ASWebAuthenticationSession; se conserva mientras se abre Google.
    private var contextProvider: GooglePresentationContext? = null
    private var activeSession: ASWebAuthenticationSession? = null

    override suspend fun requestToken(): GoogleIdentityToken? {
        if (!available) return null
        val clientNumber = clientId.removeSuffix(".apps.googleusercontent.com")
        if (clientNumber == clientId || clientNumber.isBlank()) return null
        val scheme = "com.googleusercontent.apps.$clientNumber"
        val redirectUri = "$scheme:/oauth2redirect"
        val verifier = secureRandomBase64Url() ?: return null
        val state = secureRandomBase64Url() ?: return null
        val challenge = sha256Base64Url(verifier)
        val authUrl = NSURL.URLWithString(
            "https://accounts.google.com/o/oauth2/v2/auth?" + formFields(
                "client_id" to clientId,
                "redirect_uri" to redirectUri,
                "response_type" to "code",
                "scope" to "openid email profile",
                "code_challenge" to challenge,
                "code_challenge_method" to "S256",
                "state" to state,
            ),
        ) ?: return null

        val callback = try {
            suspendCancellableCoroutine<NSURL?> { continuation ->
                val window = keyWindow()
                if (window == null) {
                    continuation.resume(null)
                    return@suspendCancellableCoroutine
                }
                val provider = GooglePresentationContext(window)
                val session = ASWebAuthenticationSession(authUrl, scheme) { url, error ->
                    if (!continuation.isActive) return@ASWebAuthenticationSession
                    // Cancelar la hoja de Apple no muestra un error.
                    if (error?.domain == ASWebAuthenticationSessionErrorDomain &&
                        error?.code == ASWebAuthenticationSessionErrorCodeCanceledLogin
                    ) continuation.resume(null)
                    else continuation.resume(if (error == null) url else null)
                }
                contextProvider = provider
                activeSession = session
                session.presentationContextProvider = provider
                session.prefersEphemeralWebBrowserSession = false
                continuation.invokeOnCancellation { session.cancel() }
                if (!session.start() && continuation.isActive) continuation.resume(null)
            }
        } finally {
            activeSession = null
            contextProvider = null
        } ?: return null

        val components = NSURLComponents.componentsWithURL(callback, resolvingAgainstBaseURL = false) ?: return null
        if (components.scheme != scheme || components.path != "/oauth2redirect") return null
        val items = components.queryItems.orEmpty().filterIsInstance<NSURLQueryItem>()
        if (items.firstOrNull { it.name == "state" }?.value != state) return null
        val code = items.firstOrNull { it.name == "code" }?.value?.takeIf { it.isNotBlank() } ?: return null
        return exchangeCode(clientId, code, verifier, redirectUri)?.let { GoogleIdentityToken(it, isIdToken = true) }
    }
}

private class GooglePresentationContext(private val window: UIWindow) : NSObject(),
    ASWebAuthenticationPresentationContextProvidingProtocol {
    override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): UIWindow = window
}

private fun keyWindow(): UIWindow? {
    for (scene in UIApplication.sharedApplication.connectedScenes) {
        val window = (scene as? UIWindowScene)?.windows?.filterIsInstance<UIWindow>()?.firstOrNull { it.keyWindow }
        if (window != null) return window
    }
    return UIApplication.sharedApplication.keyWindow
}

@OptIn(ExperimentalForeignApi::class)
private fun secureRandomBase64Url(): String? {
    val bytes = ByteArray(32)
    val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, bytes.size.toULong(), it.addressOf(0)) }
    return if (status == 0) bytes.base64Url() else null
}

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
private fun sha256Base64Url(text: String): String {
    val input = text.encodeToByteArray()
    val digest = UByteArray(32)
    input.usePinned { source ->
        digest.usePinned { target -> CC_SHA256(source.addressOf(0), input.size.toUInt(), target.addressOf(0)) }
    }
    return ByteArray(digest.size) { digest[it].toByte() }.base64Url()
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.base64Url(): String = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
        .base64EncodedStringWithOptions(0uL)
        .trimEnd('=')
        .replace('+', '-')
        .replace('/', '_')
}

private fun formFields(vararg fields: Pair<String, String>): String =
    fields.joinToString("&") { (name, value) -> "${name.percentEncode()}=${value.percentEncode()}" }

private fun String.percentEncode(): String = buildString {
    val hex = "0123456789ABCDEF"
    for (byte in encodeToByteArray()) {
        val value = byte.toInt() and 0xff
        if (value in 65..90 || value in 97..122 || value in 48..57 || value == 45 || value == 46 || value == 95 || value == 126) {
            append(value.toChar())
        } else {
            append('%')
            append(hex[value shr 4])
            append(hex[value and 15])
        }
    }
}

private suspend fun exchangeCode(clientId: String, code: String, verifier: String, redirectUri: String): String? =
    suspendCancellableCoroutine { continuation ->
        val address = NSURL.URLWithString("https://oauth2.googleapis.com/token") ?: run {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        val body = formFields(
            "client_id" to clientId,
            "code" to code,
            "code_verifier" to verifier,
            "redirect_uri" to redirectUri,
            "grant_type" to "authorization_code",
        )
        val request = NSMutableURLRequest.requestWithURL(address).apply {
            setHTTPMethod("POST")
            setTimeoutInterval(20.0)
            setValue("application/json", forHTTPHeaderField = "Accept")
            setValue("application/x-www-form-urlencoded; charset=utf-8", forHTTPHeaderField = "Content-Type")
            setHTTPBody(NSString.create(string = body).dataUsingEncoding(NSUTF8StringEncoding))
        }
        val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, error ->
            if (!continuation.isActive) return@dataTaskWithRequest
            val status = (response as? NSHTTPURLResponse)?.statusCode?.toInt() ?: 0
            val text = data?.let { NSString.create(it, NSUTF8StringEncoding)?.toString() }.orEmpty()
            val token = if (error == null && status in 200..299) {
                (runCatching { parseJson(text) as? Map<*, *> }.getOrNull()?.get("id_token") as? String)
                    ?.takeIf { it.isNotBlank() }
            } else null
            continuation.resume(token)
        }
        continuation.invokeOnCancellation { task.cancel() }
        task.resume()
    }
