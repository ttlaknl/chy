package com.longcare.common;

import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.digests.SM3Digest;
import org.bouncycastle.crypto.engines.SM4Engine;
import org.bouncycastle.crypto.modes.CBCBlockCipher;
import org.bouncycastle.crypto.paddings.PKCS7Padding;
import org.bouncycastle.crypto.paddings.PaddedBufferedBlockCipher;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.KeyParameter;
import org.bouncycastle.crypto.params.ParametersWithIV;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.crypto.signers.SM2Signer;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Base64;

/**
 * 国密算法服务 (NFR-16)：覆盖 SM2（验签与签章）、SM3（摘要与防篡改哈希链）、SM4（敏感字段落盘加密）。
 */
@Service
public class GmCryptoService {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private final byte[] sm4Key;
    private final byte[] sm4Iv = Hex.decode("000102030405060708090a0b0c0d0e0f");
    private final ECDomainParameters sm2Domain;
    private final ECPrivateKeyParameters demoPrivateKey;
    private final ECPublicKeyParameters demoPublicKey;

    public GmCryptoService(@Value("${longcare.crypto.sm4-hex-key:0123456789abcdeffedcba9876543210}") String hexKey) {
        this.sm4Key = Hex.decode(hexKey);
        X9ECParameters x9 = GMNamedCurves.getByName("sm2p256v1");
        this.sm2Domain = new ECDomainParameters(x9.getCurve(), x9.getG(), x9.getN(), x9.getH());
        // Deterministic demo SM2 keypair for electronic signature sealing & verification
        var d = new java.math.BigInteger("128B2FA8BD433C6C068C8D803DFF79792A519A55171B1B650C23661D15897263", 16);
        ECPoint q = x9.getG().multiply(d).normalize();
        this.demoPrivateKey = new ECPrivateKeyParameters(d, sm2Domain);
        this.demoPublicKey = new ECPublicKeyParameters(q, sm2Domain);
    }

    public String sm3Hex(String input) {
        if (input == null) input = "";
        byte[] data = input.getBytes(StandardCharsets.UTF_8);
        SM3Digest digest = new SM3Digest();
        digest.update(data, 0, data.length);
        byte[] out = new byte[digest.getDigestSize()];
        digest.doFinal(out, 0);
        return Hex.toHexString(out);
    }

    public String sm4Encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty()) return "";
        try {
            PaddedBufferedBlockCipher cipher = new PaddedBufferedBlockCipher(
                    CBCBlockCipher.newInstance(new SM4Engine()), new PKCS7Padding());
            cipher.init(true, new ParametersWithIV(new KeyParameter(sm4Key), sm4Iv));
            byte[] in = plainText.getBytes(StandardCharsets.UTF_8);
            byte[] out = new byte[cipher.getOutputSize(in.length)];
            int len = cipher.processBytes(in, 0, in.length, out, 0);
            len += cipher.doFinal(out, len);
            byte[] exact = new byte[len];
            System.arraycopy(out, 0, exact, 0, len);
            return Base64.getEncoder().encodeToString(exact);
        } catch (Exception e) {
            throw new IllegalStateException("SM4 encrypt error", e);
        }
    }

    public String sm4Decrypt(String cipherBase64) {
        if (cipherBase64 == null || cipherBase64.isEmpty()) return "";
        try {
            PaddedBufferedBlockCipher cipher = new PaddedBufferedBlockCipher(
                    CBCBlockCipher.newInstance(new SM4Engine()), new PKCS7Padding());
            cipher.init(false, new ParametersWithIV(new KeyParameter(sm4Key), sm4Iv));
            byte[] in = Base64.getDecoder().decode(cipherBase64);
            byte[] out = new byte[cipher.getOutputSize(in.length)];
            int len = cipher.processBytes(in, 0, in.length, out, 0);
            len += cipher.doFinal(out, len);
            return new String(out, 0, len, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("SM4 decrypt error", e);
        }
    }

    public String sm2Sign(String message) {
        try {
            SM2Signer signer = new SM2Signer();
            signer.init(true, new ParametersWithRandom(demoPrivateKey, new SecureRandom()));
            byte[] msg = message.getBytes(StandardCharsets.UTF_8);
            signer.update(msg, 0, msg.length);
            return Hex.toHexString(signer.generateSignature());
        } catch (Exception e) {
            throw new IllegalStateException("SM2 sign error", e);
        }
    }

    public boolean sm2Verify(String message, String signatureHex) {
        try {
            SM2Signer signer = new SM2Signer();
            signer.init(false, demoPublicKey);
            byte[] msg = message.getBytes(StandardCharsets.UTF_8);
            signer.update(msg, 0, msg.length);
            return signer.verifySignature(Hex.decode(signatureHex));
        } catch (Exception e) {
            return false;
        }
    }

    public String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    public String maskIdCard(String idNo) {
        if (idNo == null || idNo.length() < 8) return "****";
        return idNo.substring(0, 4) + "**********" + idNo.substring(idNo.length() - 4);
    }
}
