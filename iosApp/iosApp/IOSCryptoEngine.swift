import Foundation
import Security
import CommonCrypto
import CryptoKit
import Shared

final class IOSCryptoEngine: NSObject, CryptoEngine {
    private let prefix = "ENC1.AESGCM."
    private let rsaPrefix = "RSA2.OAEP."

    func loadSharedKey() -> String? {
        do {
            return try loadSecret(account: "shared_key")
        } catch {
            return nil
        }
    }

    func saveSharedKey(sharedKey: String) throws {
        try saveSecret(account: "shared_key", value: sharedKey)
    }

    func loadRsaKeyPair() -> RsaKeyPair? {
        do {
            guard let privateKey = try loadSecret(account: "rsa_private_key") else {
                return nil
            }
            let publicKey = try loadSecret(account: "rsa_public_key") ?? ""
            return RsaKeyPair(publicKey: publicKey, privateKey: privateKey)
        } catch {
            return nil
        }
    }

    func saveRsaKeyPair(keyPair: RsaKeyPair) throws {
        try saveSecret(account: "rsa_public_key", value: keyPair.publicKey)
        try saveSecret(account: "rsa_private_key", value: keyPair.privateKey)
    }

    func generateSharedKey() throws -> String {
        let alphabet = Array("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789")
        var random = [UInt8](repeating: 0, count: 32)
        guard SecRandomCopyBytes(kSecRandomDefault, random.count, &random) == errSecSuccess else {
            throw cryptoError("Secure random generation failed")
        }
        return String(random.map { alphabet[Int($0) % alphabet.count] })
    }

    func generateRsaKeyPair() throws -> RsaKeyPair {
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeySizeInBits as String: 2048,
            kSecPrivateKeyAttrs as String: [kSecAttrIsPermanent as String: false],
        ]
        var unmanagedError: Unmanaged<CFError>?
        guard let privateKey = SecKeyCreateRandomKey(attributes as CFDictionary, &unmanagedError),
              let publicKey = SecKeyCopyPublicKey(privateKey),
              let privateBytes = SecKeyCopyExternalRepresentation(privateKey, &unmanagedError) as Data?,
              let publicBytes = SecKeyCopyExternalRepresentation(publicKey, &unmanagedError) as Data? else {
            throw retainedError(unmanagedError, fallback: "RSA key generation failed")
        }
        return RsaKeyPair(
            publicKey: wrapPublicKey(publicBytes).base64EncodedString(),
            privateKey: wrapPrivateKey(privateBytes).base64EncodedString()
        )
    }

    func encryptAes(plainText: String, sharedKey: String) throws -> String {
        try encryptBytes(Data(plainText.utf8), sharedKey: sharedKey)
    }

    func encryptImageData(base64Image: String, sharedKey: String) throws -> String {
        guard let image = decodeBase64(base64Image) else {
            throw cryptoError("Image data is not valid Base64")
        }
        return try encryptBytes(image, sharedKey: sharedKey)
    }

    private func encryptBytes(_ data: Data, sharedKey: String) throws -> String {
        let keyData = try aesKey(sharedKey)
        var nonceBytes = [UInt8](repeating: 0, count: 12)
        guard SecRandomCopyBytes(kSecRandomDefault, nonceBytes.count, &nonceBytes) == errSecSuccess else {
            throw cryptoError("Secure random generation failed")
        }
        let nonce = try AES.GCM.Nonce(data: Data(nonceBytes))
        let sealed = try AES.GCM.seal(data, using: SymmetricKey(data: keyData), nonce: nonce)
        let encrypted = sealed.ciphertext + sealed.tag
        return "\(prefix)\(Data(nonceBytes).base64EncodedString()).\(encrypted.base64EncodedString())"
    }

    func decryptAes(cipherText: String, sharedKey: String) throws -> String {
        let plain = try decryptBytes(cipherText, sharedKey: sharedKey)
        guard let text = String(data: plain, encoding: .utf8) else {
            throw cryptoError("Decrypted content is not UTF-8 text")
        }
        return text
    }

    func decryptImageData(cipherText: String, sharedKey: String) throws -> String {
        try decryptBytes(cipherText, sharedKey: sharedKey).base64EncodedString()
    }

    private func decryptBytes(_ cipherText: String, sharedKey: String) throws -> Data {
        let keyData = try aesKey(sharedKey)
        if cipherText.hasPrefix(prefix) {
            let parts = cipherText.dropFirst(prefix.count).split(separator: ".", maxSplits: 1)
            guard parts.count == 2,
                  let nonceData = Data(base64Encoded: String(parts[0])),
                  nonceData.count == 12,
                  let combined = Data(base64Encoded: String(parts[1])),
                  combined.count >= 16 else {
                throw cryptoError("Malformed AES-GCM envelope")
            }
            let box = try AES.GCM.SealedBox(
                nonce: AES.GCM.Nonce(data: nonceData),
                ciphertext: combined.dropLast(16),
                tag: combined.suffix(16)
            )
            return try AES.GCM.open(box, using: SymmetricKey(data: keyData))
        }

        guard let encrypted = decodeBase64(cipherText) else {
            throw cryptoError("Invalid legacy Base64 ciphertext")
        }
        let key = [UInt8](keyData)
        let iv = Array(key.prefix(16))
        var output = [UInt8](repeating: 0, count: encrypted.count + kCCBlockSizeAES128)
        let keyCount = key.count
        let encryptedCount = encrypted.count
        let outputCount = output.count
        var moved = 0
        let status = key.withUnsafeBytes { keyBytes in
            iv.withUnsafeBytes { ivBytes in
                encrypted.withUnsafeBytes { encryptedBytes in
                    output.withUnsafeMutableBytes { outputBytes in
                        CCCrypt(
                            CCOperation(kCCDecrypt),
                            CCAlgorithm(kCCAlgorithmAES),
                            CCOptions(kCCOptionPKCS7Padding),
                            keyBytes.baseAddress,
                            keyCount,
                            ivBytes.baseAddress,
                            encryptedBytes.baseAddress,
                            encryptedCount,
                            outputBytes.baseAddress,
                            outputCount,
                            &moved
                        )
                    }
                }
            }
        }
        guard status == kCCSuccess else {
            throw cryptoError("Legacy AES-CBC decryption failed")
        }
        return Data(output.prefix(moved))
    }

    func encryptRsa(plainText: String, publicKey: String) throws -> String {
        let der = try decodeBase64Key(publicKey)
        let keyData = try rsaPublicKeyData(der)
        guard try rsaBitLength(keyData, isPrivate: false) >= 2048 else {
            throw cryptoError("New RSA encryption requires an RSA-2048 (or stronger) public key")
        }
        var unmanagedError: Unmanaged<CFError>?
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeyClass as String: kSecAttrKeyClassPublic,
            kSecAttrKeySizeInBits as String: try rsaBitLength(keyData, isPrivate: false),
        ]
        guard let key = SecKeyCreateWithData(keyData as CFData, attributes as CFDictionary, &unmanagedError) else {
            throw retainedError(unmanagedError, fallback: "Invalid RSA public key")
        }
        guard SecKeyIsAlgorithmSupported(key, .encrypt, .rsaEncryptionOAEPSHA256) else {
            throw cryptoError("RSA-OAEP SHA-256 is unavailable")
        }
        guard let encrypted = SecKeyCreateEncryptedData(
            key,
            .rsaEncryptionOAEPSHA256,
            Data(plainText.utf8) as CFData,
            &unmanagedError
        ) as Data? else {
            throw retainedError(unmanagedError, fallback: "RSA encryption failed")
        }
        return "\(rsaPrefix)\(encrypted.base64EncodedString())"
    }

    func decryptRsa(cipherText: String, privateKey: String) throws -> String {
        let isNewCipherText = cipherText.hasPrefix(rsaPrefix)
        let body = isNewCipherText ? String(cipherText.dropFirst(rsaPrefix.count)) : cipherText
        guard let encrypted = decodeBase64(body) else {
            throw cryptoError("Invalid RSA ciphertext")
        }
        let der = try decodeBase64Key(privateKey)
        let keyData = try rsaPrivateKeyData(der)
        var unmanagedError: Unmanaged<CFError>?
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeyClass as String: kSecAttrKeyClassPrivate,
            kSecAttrKeySizeInBits as String: try rsaBitLength(keyData, isPrivate: true),
        ]
        guard let key = SecKeyCreateWithData(keyData as CFData, attributes as CFDictionary, &unmanagedError) else {
            throw retainedError(unmanagedError, fallback: "Invalid RSA private key")
        }

        let algorithms: [SecKeyAlgorithm] = isNewCipherText
            ? [.rsaEncryptionOAEPSHA256]
            : [.rsaEncryptionPKCS1]
        for algorithm in algorithms where SecKeyIsAlgorithmSupported(key, .decrypt, algorithm) {
            var decryptError: Unmanaged<CFError>?
            if let plain = SecKeyCreateDecryptedData(key, algorithm, encrypted as CFData, &decryptError) as Data?,
               let text = String(data: plain, encoding: .utf8) {
                return text
            }
            _ = decryptError?.takeRetainedValue()
        }
        throw cryptoError("RSA decryption failed")
    }

    private func aesKey(_ value: String) throws -> Data {
        let data = Data(value.utf8)
        guard data.count == 32 else {
            throw cryptoError("Shared key must be exactly 32 UTF-8 bytes")
        }
        return data
    }

    private func decodeBase64(_ value: String) -> Data? {
        let body = value
            .components(separatedBy: .whitespacesAndNewlines)
            .filter { !$0.hasPrefix("-----") }
            .joined()
        return Data(base64Encoded: body)
    }

    private func decodeBase64Key(_ value: String) throws -> Data {
        guard let data = decodeBase64(value) else { throw cryptoError("Invalid Base64 key") }
        return data
    }

    private func rsaPublicKeyData(_ x509: Data) throws -> Data {
        var offset = 0
        let sequence = try readDerElement(x509, offset: &offset, expectedTag: 0x30)
        var innerOffset = sequence.start
        _ = try readDerElement(x509, offset: &innerOffset, expectedTag: 0x30)
        let bitString = try readDerElement(x509, offset: &innerOffset, expectedTag: 0x03)
        guard bitString.length > 1, x509[bitString.start] == 0 else {
            throw cryptoError("Invalid RSA public key encoding")
        }
        return x509.subdata(in: (bitString.start + 1)..<(bitString.start + bitString.length))
    }

    private func rsaPrivateKeyData(_ pkcs8: Data) throws -> Data {
        var offset = 0
        let sequence = try readDerElement(pkcs8, offset: &offset, expectedTag: 0x30)
        var innerOffset = sequence.start
        _ = try readDerElement(pkcs8, offset: &innerOffset, expectedTag: 0x02)
        _ = try readDerElement(pkcs8, offset: &innerOffset, expectedTag: 0x30)
        let octetString = try readDerElement(pkcs8, offset: &innerOffset, expectedTag: 0x04)
        return pkcs8.subdata(in: octetString.start..<(octetString.start + octetString.length))
    }

    private func wrapPublicKey(_ pkcs1: Data) -> Data {
        let rsaAlgorithm = Data([0x30, 0x0d, 0x06, 0x09, 0x2a, 0x86, 0x48, 0x86, 0xf7, 0x0d, 0x01, 0x01, 0x01, 0x05, 0x00])
        let bitString = derElement(0x03, Data([0x00]) + pkcs1)
        return derElement(0x30, rsaAlgorithm + bitString)
    }

    private func rsaBitLength(_ pkcs1: Data, isPrivate: Bool) throws -> Int {
        var offset = 0
        let sequence = try readDerElement(pkcs1, offset: &offset, expectedTag: 0x30)
        var innerOffset = sequence.start
        if isPrivate {
            _ = try readDerElement(pkcs1, offset: &innerOffset, expectedTag: 0x02)
        }
        let modulus = try readDerElement(pkcs1, offset: &innerOffset, expectedTag: 0x02)
        let bytes = pkcs1.subdata(in: modulus.start..<(modulus.start + modulus.length))
        guard let first = bytes.first else { throw cryptoError("Invalid RSA modulus") }
        let leadingZeroBits = first.leadingZeroBitCount
        return (bytes.count - 1) * 8 + (8 - leadingZeroBits)
    }

    private func wrapPrivateKey(_ pkcs1: Data) -> Data {
        let rsaAlgorithm = Data([0x30, 0x0d, 0x06, 0x09, 0x2a, 0x86, 0x48, 0x86, 0xf7, 0x0d, 0x01, 0x01, 0x01, 0x05, 0x00])
        return derElement(0x30, Data([0x02, 0x01, 0x00]) + rsaAlgorithm + derElement(0x04, pkcs1))
    }

    private func derElement(_ tag: UInt8, _ content: Data) -> Data {
        var encoded = Data([tag])
        if content.count < 128 {
            encoded.append(UInt8(content.count))
        } else {
            var length = content.count
            var bytes: [UInt8] = []
            while length > 0 {
                bytes.insert(UInt8(length & 0xff), at: 0)
                length >>= 8
            }
            encoded.append(0x80 | UInt8(bytes.count))
            encoded.append(contentsOf: bytes)
        }
        encoded.append(content)
        return encoded
    }

    private func readDerElement(_ data: Data, offset: inout Int, expectedTag: UInt8) throws -> (start: Int, length: Int) {
        guard offset + 2 <= data.count, data[offset] == expectedTag else {
            throw cryptoError("Invalid RSA key encoding")
        }
        offset += 1
        let firstLength = Int(data[offset])
        offset += 1
        let length: Int
        if firstLength & 0x80 == 0 {
            length = firstLength
        } else {
            let count = firstLength & 0x7f
            guard count > 0, count <= 4, offset + count <= data.count else {
                throw cryptoError("Invalid RSA key length")
            }
            length = data[offset..<(offset + count)].reduce(0) { ($0 << 8) | Int($1) }
            offset += count
        }
        guard length >= 0, offset + length <= data.count else {
            throw cryptoError("Truncated RSA key")
        }
        let start = offset
        offset += length
        return (start, length)
    }

    private func cryptoError(_ message: String) -> NSError {
        NSError(domain: "EncryptorCrypto", code: 1, userInfo: [NSLocalizedDescriptionKey: message])
    }

    private func loadSecret(account: String) throws -> String? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: "com.yangdai.encryptor",
            kSecAttrAccount as String: account,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne,
        ]
        var result: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        if status == errSecItemNotFound { return nil }
        guard status == errSecSuccess, let data = result as? Data,
              let value = String(data: data, encoding: .utf8) else {
            throw cryptoError("Unable to read saved key from Keychain")
        }
        return value
    }

    private func saveSecret(account: String, value: String) throws {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: "com.yangdai.encryptor",
            kSecAttrAccount as String: account,
        ]
        let deleteStatus = SecItemDelete(query as CFDictionary)
        guard deleteStatus == errSecSuccess || deleteStatus == errSecItemNotFound else {
            throw cryptoError("Unable to update saved key in Keychain")
        }
        guard !value.isEmpty else { return }
        var item = query
        item[kSecValueData as String] = Data(value.utf8)
        item[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        guard SecItemAdd(item as CFDictionary, nil) == errSecSuccess else {
            throw cryptoError("Unable to save key in Keychain")
        }
    }

    private func retainedError(_ error: Unmanaged<CFError>?, fallback: String) -> Error {
        if let error = error?.takeRetainedValue() {
            return error as Error
        }
        return cryptoError(fallback)
    }
}
