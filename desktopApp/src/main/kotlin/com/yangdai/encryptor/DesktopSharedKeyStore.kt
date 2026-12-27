package com.yangdai.encryptor

import java.util.prefs.Preferences

class DesktopSharedKeyStore : SharedKeyStore {
    private val preferences = Preferences.userNodeForPackage(DesktopSharedKeyStore::class.java)

    override fun load(key: String): String? = preferences.get(key, null)

    override fun save(key: String, value: String) {
        if (value.isEmpty()) preferences.remove(key) else preferences.put(key, value)
    }
}
