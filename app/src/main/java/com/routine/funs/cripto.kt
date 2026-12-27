package com.routine.funs

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.fragment.app.FragmentActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.GeneralSecurityException
import java.security.Key
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume

fun esp_global (context: Context, file: String): SharedPreferences =
    EncryptedSharedPreferences.create(context, file,
        MasterKey.Builder(context).apply {
            setKeyGenParameterSpec(
                KeyGenParameterSpec.Builder(MasterKey.DEFAULT_MASTER_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).apply {
                    setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    setKeySize(256)
                }.build()
            )
        }.build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )


fun recalculate_h_s (pref: SharedPreferences, alias_s: String, alias_h: String, input: String, deri: Boolean = false) {
    pref.edit().putString(alias_s,
        Base64.getEncoder().withoutPadding().encodeToString(
            SecureRandom().generateSeed(16))
    ).commit()

    pref.edit().putString(alias_h,
        Base64.getEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA256").digest(
                if (deri) {
                    deri_key(input, pref.getString(alias_s, "").toString())
                } else {
                    input.toByteArray() + Base64.getDecoder().decode(pref.getString(alias_s, "").toString())
                }
            )
        )
    ).commit()
}

fun deri_key (pass: String, salt: String): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(
        PBEKeySpec(pass.toCharArray(),
            Base64.getDecoder().decode(salt), 600000, 256
        )
    ).encoded

fun hash_very (value_1: String, value_2: List<ByteArray>): Boolean = MessageDigest.isEqual(Base64.getDecoder().decode(value_1), MessageDigest.getInstance("SHA256").digest(value_2[0] + Base64.getDecoder().decode(value_2[1])) )


fun cip_no_cip (key: String, iv: String? = null): Cipher =
    if (iv == null) {
        Cipher.getInstance("ChaCha20-Poly1305").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(Base64.getDecoder().decode(key), "ChaCha20"))
        }
    } else {
        Cipher.getInstance("ChaCha20-Poly1305").apply {
            init(Cipher.DECRYPT_MODE, SecretKeySpec(Base64.getDecoder().decode(key), "ChaCha20"), IvParameterSpec(Base64.getDecoder().decode(iv)))
        }
    }


suspend fun resi_graph (context: FragmentActivity, funtion: () -> Unit): Boolean {
    return try {
        funtion()
        true
    } catch (e: GeneralSecurityException) {
        Log.e("GrapheneOS_exception", e.toString())
        suspendCancellableCoroutine { continuation ->
            biometric_global(context, {
                funtion()
                continuation.resume(true)
            }, {
                continuation.resume(false)
            })
        }
    }
}