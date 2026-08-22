package de.demo.totp;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;

import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.util.Utils;


@Service
public class GoogleTOTPService {

    private final GoogleAuthenticator gAuth = new GoogleAuthenticator();

    // In real apps → store in DB!
    private final Map<String, String> userSecrets = new ConcurrentHashMap<>();

    public String generateSecret(String username) {

        GoogleAuthenticatorKey key = gAuth.createCredentials();

        String secret = key.getKey();
        userSecrets.put(username, secret);

        return secret;
    }

    public boolean verifyCode(String username, String code) {

        String secret = userSecrets.get(username);

        if (secret == null) {
            return false;
        }

        return gAuth.authorize(secret, Integer.parseInt(code));
    }

    public String getSecret(String username) {
        return userSecrets.get(username);
    }

    public String qr(String secret, String username) {

        QrData data = new QrData.Builder()
            .label(username)
            .secret(secret)
            .issuer("MyApp")
            .build();

        ZxingPngQrGenerator generator = new ZxingPngQrGenerator();
        byte[] image = null;
        try {
            image = generator.generate(data);
        } catch (QrGenerationException ex) {
            System.getLogger(GoogleTOTPService.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        return Utils.getDataUriForImage(image, generator.getImageMimeType());
    }
}