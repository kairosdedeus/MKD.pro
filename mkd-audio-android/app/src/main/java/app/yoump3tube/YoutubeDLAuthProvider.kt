package app.yoump3tube

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.AccountsException
import android.accounts.AuthenticatorException
import android.app.Activity
import android.content.Context
import android.util.Log
import java.io.IOException
import java.lang.ref.WeakReference


/**
 * Autenticação OAuth2 silenciosa com a conta Google já presente no dispositivo.
 * O token é obtido via AccountManager, mantido em cache em memória e renovado
 * automaticamente quando expira (invalidando o token antigo e pedindo outro).
 */
class YoutubeDLAuthProvider(context: Context) {
    private val appContext = context.applicationContext
    private val accountManager = AccountManager.get(appContext)
    private val preferences = appContext.getSharedPreferences("yoump3tube", Context.MODE_PRIVATE)
    private var activityReference: WeakReference<Activity>? = null

    /** Conta escolhida pelo usuário no seletor do sistema, sobrevive a reinstalações de processo. */
    @Volatile
    private var selectedAccountName: String? =
        preferences.getString(SELECTED_ACCOUNT_KEY, null)


    @Volatile
    private var cachedToken: String? = null

    /** Último token emitido, mantido mesmo depois do cache ser limpo. */
    @Volatile
    private var lastKnownToken: String? = null

    fun attach(activity: Activity?) {
        activityReference = activity?.let(::WeakReference)
    }

    /**
     * Pré-carrega o token em background na primeira abertura, permitindo o
     * consentimento do Android (uma única vez); depois disso roda silencioso.
     */
    fun warmUp() {
        try {
            requestToken(allowUi = true)
        } catch (error: Throwable) {
            Log.i(TAG, "OAuth2 warm-up falhou: ${error.message}")
        }
    }

    /**
     * Retorna o token OAuth2 em cache ou solicita um novo (bloqueante; chamar
     * fora da main thread). Retorna null quando não há conta Google acessível
     * ou o usuário negou a permissão. Renovações devem usar allowUi = false.
     */
    @Synchronized
    fun getToken(allowUi: Boolean = true): String? {
        cachedToken?.let { return it }
        return requestToken(allowUi)
    }

    fun invalidateToken() {
        val token = cachedToken ?: lastKnownToken
        cachedToken = null
        lastKnownToken = null
        if (token == null) {
            Log.i(TAG, "Sem token conhecido para invalidar no AccountManager")
            return
        }
        accountManager.invalidateAuthToken(GOOGLE_ACCOUNT_TYPE, token)
        Log.i(TAG, "Token OAuth2 invalidado para renovação")
    }

    /** True quando o Play Services já expõe a conta Google ao app. */
    fun hasGoogleAccount(): Boolean {
        val accounts = accountManager.getAccountsByType(GOOGLE_ACCOUNT_TYPE)
        Log.i(TAG, "Contas Google visíveis: ${accounts.size}")
        return accounts.isNotEmpty()
    }

    /** Guarda a conta escolhida no seletor do sistema e descarta caches do token anterior. */
    fun adoptSelectedAccount(name: String?) {
        val trimmed = name?.trim().orEmpty()
        if (trimmed.isBlank()) return
        selectedAccountName = trimmed
        preferences.edit().putString(SELECTED_ACCOUNT_KEY, trimmed).apply()
        cachedToken = null
    }

    private fun googleAccount(): Account? {
        val accounts = accountManager.getAccountsByType(GOOGLE_ACCOUNT_TYPE)
        Log.i(TAG, "Contas Google visíveis: ${accounts.size}")
        accounts.firstOrNull()?.let { return it }
        val selected = selectedAccountName
        if (selected.isNullOrBlank()) return null
        Log.i(TAG, "Usando conta Google escolhida pelo usuário: $selected")
        return Account(selected, GOOGLE_ACCOUNT_TYPE)
    }


    private fun requestToken(allowUi: Boolean): String? {
        val account = googleAccount()
        if (account == null) {
            Log.i(TAG, "Nenhuma conta Google disponível para autenticação")
            return null
        }
        Log.i(TAG, "Conta Google selecionada: ${account.name}")
        return try {
            // blockingGetAuthToken mantém a falha do autenticador na thread
            // chamadora; o caminho com callback entrega o erro na main thread.
            val token = accountManager.blockingGetAuthToken(account, AUTH_TOKEN_TYPE, allowUi)
                ?.removePrefix("oauth2:")
                ?.takeIf(String::isNotBlank)
            if (token != null) {
                cachedToken = token
                lastKnownToken = token
                Log.i(TAG, "OAuth2 token obtido")
            } else {
                Log.i(TAG, "AccountManager não retornou token OAuth2")
                invalidateKnownToken()
            }
            token
        } catch (unregistered: AuthenticatorException) {
            Log.i(
                TAG,
                "Play Services recusou o token OAuth2 para este app: ${unregistered.message}",
            )
            invalidateKnownToken()
            null
        } catch (canceled: android.accounts.OperationCanceledException) {
            Log.i(TAG, "Permissão de conta Google negada pelo usuário")
            invalidateKnownToken()
            null
        } catch (error: AccountsException) {
            Log.i(TAG, "AccountManager falhou ao emitir token OAuth2: ${error.message}")
            invalidateKnownToken()
            null
        } catch (error: IOException) {
            Log.i(TAG, "AccountManager indisponível ao emitir token OAuth2: ${error.message}")
            invalidateKnownToken()
            null
        } catch (error: Throwable) {
            Log.i(TAG, "OAuth2 falhou: ${error.message}")
            null
        }
    }

    /** Invalida o token atual junto ao AccountManager mesmo quando o cache está vazio. */
    private fun invalidateKnownToken() {
        val token = lastKnownToken ?: return
        lastKnownToken = null
        cachedToken = null
        accountManager.invalidateAuthToken(GOOGLE_ACCOUNT_TYPE, token)
        Log.i(TAG, "Token OAuth2 comprometido invalidado no AccountManager")
    }

    companion object {
        private const val TAG = "YouMp3Tube"
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
        private const val SELECTED_ACCOUNT_KEY = "google_account_name"
        private const val AUTH_TOKEN_TYPE =
            "oauth2:https://www.googleapis.com/auth/youtube.readonly"
    }
}
