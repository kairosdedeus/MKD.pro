package app.yoump3tube

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import java.lang.ref.WeakReference

/**
 * Autenticação OAuth2 silenciosa com a conta Google já presente no dispositivo.
 * O token é obtido via AccountManager, mantido em cache em memória e renovado
 * automaticamente quando expira (invalidando o token antigo e pedindo outro).
 */
class YoutubeDLAuthProvider(context: Context) {
    private val appContext = context.applicationContext
    private val accountManager = AccountManager.get(appContext)
    private var activityReference: WeakReference<Activity>? = null

    @Volatile
    private var cachedToken: String? = null

    fun attach(activity: Activity?) {
        activityReference = activity?.let(::WeakReference)
    }

    /** Pré-carrega o token em background, sem nenhuma interface para o usuário. */
    fun warmUp() {
        try {
            requestToken(allowUi = false)
        } catch (error: Throwable) {
            Log.i(TAG, "OAuth2 warm-up falhou: ${error.message}")
        }
    }

    /**
     * Retorna o token OAuth2 em cache ou solicita um novo (bloqueante; chamar
     * fora da main thread). Retorna null quando não há conta Google acessível
     * ou o usuário negou a permissão.
     */
    @Synchronized
    fun getToken(): String? {
        cachedToken?.let { return it }
        return requestToken(allowUi = true)
    }

    fun invalidateToken() {
        val token = cachedToken ?: return
        cachedToken = null
        accountManager.invalidateAuthToken(GOOGLE_ACCOUNT_TYPE, token)
        Log.i(TAG, "Token OAuth2 invalidado para renovação")
    }

    private fun googleAccount(): Account? =
        accountManager.getAccountsByType(GOOGLE_ACCOUNT_TYPE).firstOrNull()
            ?: accountManager.accounts.firstOrNull { it.type == GOOGLE_ACCOUNT_TYPE }

    private fun requestToken(allowUi: Boolean): String? {
        val account = googleAccount()
        if (account == null) {
            Log.i(TAG, "Nenhuma conta Google disponível para autenticação")
            return null
        }
        return try {
            val activity = if (allowUi) activityReference?.get() else null
            val future = accountManager.getAuthToken(
                account,
                AUTH_TOKEN_TYPE,
                null as Bundle?,
                activity,
                { result ->
                    Log.i(TAG, "AccountManager respondeu: ${result?.result?.getInt(AccountManager.KEY_ERROR_CODE) ?: 0}")
                },
                null,
            )
            val token = future.result
                ?.getString(AccountManager.KEY_AUTHTOKEN)
                ?.removePrefix("oauth2:")
                ?.takeIf(String::isNotBlank)
            if (token != null) {
                cachedToken = token
                Log.i(TAG, "OAuth2 token obtido")
            } else {
                Log.i(TAG, "AccountManager não retornou token OAuth2")
            }
            token
        } catch (error: Throwable) {
            Log.i(TAG, "OAuth2 falhou: ${error.message}")
            null
        }
    }

    companion object {
        private const val TAG = "YouMp3Tube"
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
        private const val AUTH_TOKEN_TYPE =
            "oauth2:https://www.googleapis.com/auth/youtube.readonly"
    }
}
