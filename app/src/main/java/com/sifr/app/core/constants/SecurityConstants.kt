package com.sifr.app.core.constants

object SecurityConstants {
    const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    const val DEVICE_IDENTITY_KEY_ALIAS = "sifr_device_identity_ec_v1"

    const val EC_ALGORITHM = "EC"
    const val EC_CURVE_NAME = "secp256r1"
    const val ECDH_ALGORITHM = "ECDH"
    const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    const val HMAC_ALGORITHM = "HmacSHA256"
    const val HASH_ALGORITHM = "SHA-256"

    const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    const val AES_ALGORITHM = "AES"
    const val AES_KEY_SIZE_BYTES = 32
    const val GCM_IV_SIZE_BYTES = 12
    const val GCM_TAG_BITS = 128

    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val PBKDF2_ITERATIONS = 210_000
    const val MIN_ALLOWED_PBKDF2_ITERATIONS = 100_000
    const val MAX_ALLOWED_PBKDF2_ITERATIONS = 600_000
    const val SALT_SIZE_BYTES = 32
    const val NONCE_SIZE_BYTES = 32

    const val MIN_PASSPHRASE_LENGTH = 8
    const val MAX_PASSPHRASE_LENGTH = 128

    const val HKDF_INFO_CLIENT_KEY = "SIFR-RFCOMM-V1-C2S"
    const val HKDF_INFO_SERVER_KEY = "SIFR-RFCOMM-V1-S2C"
    const val HKDF_INFO_CONFIRM_KEY = "SIFR-RFCOMM-V1-CONFIRM"
    const val HKDF_INFO_SAS_CODE = "SIFR-RFCOMM-V1-SAS"

    const val MAX_BACKUP_FILE_BYTES = 10 * 1024 * 1024 // 10 MB
    const val MAX_BACKUP_RECORD_COUNT = 50_000
    const val BACKUP_FORMAT_ID = "sifr-backup"
    const val BACKUP_SCHEMA_VERSION = 1

    const val MAX_TRUSTED_PEERS = 2
}
