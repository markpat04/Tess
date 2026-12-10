package th.family.slipledger

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

object PortableBackup {
    private fun key(password: String, salt: ByteArray): SecretKeySpec {
        require(password.length >= 10)
        val spec = PBEKeySpec(password.toCharArray(), salt, 210000, 256)
        try {
            return SecretKeySpec(
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,
                "AES",
            )
        } finally {
            spec.clearPassword()
        }
    }

    fun encode(s: LedgerState, password: String): ByteArray {
        val j = LedgerCodec.encode(s)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, key(password, salt))
                updateAAD(byteArrayOf(70, 83, 49))
            }
        return byteArrayOf(70, 83, 49) +
            salt +
            cipher.iv +
            cipher.doFinal(j.toString().toByteArray(Charsets.UTF_8))
    }

    fun decode(bytes: ByteArray, password: String): LedgerState {
        require(bytes.size >= 47 && bytes.copyOfRange(0, 3).contentEquals(byteArrayOf(70, 83, 49)))
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(
                    Cipher.DECRYPT_MODE,
                    key(password, bytes.copyOfRange(3, 19)),
                    GCMParameterSpec(128, bytes.copyOfRange(19, 31)),
                )
                updateAAD(byteArrayOf(70, 83, 49))
            }
        val j =
            JSONObject(String(cipher.doFinal(bytes.copyOfRange(31, bytes.size)), Charsets.UTF_8))
        return LedgerCodec.decode(j)
    }
}
