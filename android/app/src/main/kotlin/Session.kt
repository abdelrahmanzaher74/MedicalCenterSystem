package io.github.abdelrahmanzaher74.medicalcenter

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json

/** Keeps one text on the phone. */
interface Safe {
    fun read(): String?
    fun write(text: String?)
}

/** Who is signed in. The app stays signed in after it closes, until the person signs out or the site ends the sign-in. */
class Session(private val safe: Safe) {
    private val state = MutableStateFlow(safe.read()?.let { runCatching { Json.decodeFromString<SignedIn>(it) }.getOrNull() })
    val signedIn: StateFlow<SignedIn?> = state

    /** True when the site ended the sign-in, so the app can say why it asks for the password again. */
    var ended = false
        private set

    fun start(signedIn: SignedIn) {
        safe.write(Json.encodeToString(SignedIn.serializer(), signedIn))
        ended = false
        state.value = signedIn
    }

    fun end(bySite: Boolean = false) {
        safe.write(null)
        ended = bySite
        state.value = null
    }
}

/** Encrypts the text with a key that never leaves the phone's key store, so a copy of the app's files is useless elsewhere. */
class PhoneSafe(context: Context) : Safe {
    private val file = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    override fun read(): String? {
        val saved = file.getString(NAME, null) ?: return null
        return try {
            val bytes = Base64.decode(saved, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV)) }
            String(cipher.doFinal(bytes, IV, bytes.size - IV))
        } catch (e: GeneralSecurityException) {
            null // The key is gone, for example after the phone's lock was reset. The person signs in again
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    override fun write(text: String?) = file.edit {
        if (text == null) remove(NAME) else {
            val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, key()) }
            putString(NAME, Base64.encodeToString(cipher.iv + cipher.doFinal(text.toByteArray()), Base64.NO_WRAP))
        }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        (store.getKey(NAME, null) as? SecretKey)?.let { return it }
        val rules = KeyGenParameterSpec.Builder(NAME, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).apply { init(rules) }.generateKey()
    }

    private companion object {
        const val STORE = "AndroidKeyStore"
        const val NAME = "signed-in"
        const val CIPHER = "AES/GCM/NoPadding"
        const val IV = 12
    }
}
