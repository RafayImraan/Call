# ENCRYPTION_KEY_LIFECYCLE_REPORT.md

## 1. Objectives & Code-Level Findings

### 1.1 Where are encryption keys generated?
- **Evidence:** In `SecureAuditDatabase.kt` (lines 69–74):
  ```kotlin
  private fun getOrCreateKey(): SecretKey {
      cachedKey?.let { return it }
      val keyGen = KeyGenerator.getInstance("AES")
      keyGen.init(256, SecureRandom())
      val key = keyGen.generateKey()
      cachedKey = key
      return key
  }
  ```
- **Status:** VERIFIED (In-memory generation)

### 1.2 Are keys persisted across application restarts?
- **Evidence:** **NO.** `cachedKey` is stored in a volatile JVM memory reference (`private var cachedKey: SecretKey? = null`). When the app process terminates or restarts, the key is destroyed.
- **Status:** FAILED / CRITICAL FLAW

### 1.3 Are keys stored in Android Keystore?
- **Evidence:** **NO.** Android Keystore (`KeyStore.getInstance("AndroidKeyStore")`) is completely unused.
- **Status:** FAILED

### 1.4 Can previously stored incident records still be decrypted after restart?
- **Evidence:** **NO.** Because a new random AES key is generated upon every process start, any ciphertext encrypted with the previous session's key will fail GCM authentication tag validation and cannot be decrypted (`decrypt()` returns `""`).
- **Status:** FAILED / PERMANENT DATA LOSS VULNERABILITY

### 1.5 Required Remediation
- Replace `SecureAuditDatabase` key generation with Android Keystore (`MasterKeys` / `MasterKey` or `KeyGenParameterSpec`) persisting encrypted keys securely.
