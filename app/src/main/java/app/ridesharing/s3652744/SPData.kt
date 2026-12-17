package app.ridesharing.s3652744


import android.content.Context



object SPData {

    private const val PREF_NAME = "RIDESHARINGAPP_PREFS"
    private const val KEY_LOGIN_STATUS = "TESTER_LOGIN_STATUS"
    private const val DATA_STATUS = "DATA_LOGIN_STATUS"
    private const val KEY_USER_NAME = "TESTER_USERNAME"
    private const val KEY_USER_EMAIL = "TESTER_USEREMAIL"

    fun saveLoginStatus(context: Context, isLoggedIn: Boolean) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LOGIN_STATUS, isLoggedIn).apply()
    }

    fun getLoginStatus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LOGIN_STATUS, false)
    }

    fun saveUserName(context: Context, name: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    fun getUserName(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USER_NAME, "") ?: ""
    }

    fun saveUserEmail(context: Context, email: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_USER_EMAIL, email).apply()
    }

    fun getUserEmail(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USER_EMAIL, "") ?: ""
    }


}
