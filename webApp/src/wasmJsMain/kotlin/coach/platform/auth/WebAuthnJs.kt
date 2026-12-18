@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.auth

import kotlin.js.Promise

// Passkeys (WebAuthn) del navegador. Opciones y respuestas viajan como JSON (base64url para los binarios), como las
// genera y espera el backend. Un error del navegador vuelve como 'ERR:<nombre del DOMException>'.

internal const val PASSKEY_ERROR_PREFIX = "ERR:"

internal fun passkeysSupported(): Boolean =
    js("typeof globalThis.PublicKeyCredential !== 'undefined' && !!globalThis.navigator?.credentials")

@Suppress("UnusedParameter") // se usa dentro de js("...")
internal fun passkeyCreate(optionsJson: String): Promise<JsString> = js(
    """(() => {
        const dec = (s) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0)).buffer;
        const enc = (b) => btoa(String.fromCharCode(...new Uint8Array(b))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
        const o = JSON.parse(optionsJson);
        o.challenge = dec(o.challenge);
        o.user.id = dec(o.user.id);
        (o.excludeCredentials || []).forEach((c) => { c.id = dec(c.id); });
        return navigator.credentials.create({ publicKey: o }).then((c) => JSON.stringify({
            id: c.id, rawId: enc(c.rawId), type: c.type, authenticatorAttachment: c.authenticatorAttachment,
            clientExtensionResults: c.getClientExtensionResults(),
            response: { clientDataJSON: enc(c.response.clientDataJSON), attestationObject: enc(c.response.attestationObject),
                        transports: c.response.getTransports ? c.response.getTransports() : [] },
        }), (e) => 'ERR:' + ((e && e.name) || 'Error'));
    })()""",
)

@Suppress("UnusedParameter") // se usa dentro de js("...")
internal fun passkeyGet(optionsJson: String): Promise<JsString> = js(
    """(() => {
        const dec = (s) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0)).buffer;
        const enc = (b) => btoa(String.fromCharCode(...new Uint8Array(b))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
        const o = JSON.parse(optionsJson);
        o.challenge = dec(o.challenge);
        (o.allowCredentials || []).forEach((c) => { c.id = dec(c.id); });
        return navigator.credentials.get({ publicKey: o }).then((c) => JSON.stringify({
            id: c.id, rawId: enc(c.rawId), type: c.type, authenticatorAttachment: c.authenticatorAttachment,
            clientExtensionResults: c.getClientExtensionResults(),
            response: { clientDataJSON: enc(c.response.clientDataJSON), authenticatorData: enc(c.response.authenticatorData),
                        signature: enc(c.response.signature),
                        userHandle: c.response.userHandle ? enc(c.response.userHandle) : undefined },
        }), (e) => 'ERR:' + ((e && e.name) || 'Error'));
    })()""",
)
