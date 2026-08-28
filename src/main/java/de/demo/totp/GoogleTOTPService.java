package de.demo.totp;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.warrenstrange.googleauth.GoogleAuthenticator;

import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.util.Utils;

import de.demo.entity.user.UserAccount;
import de.demo.repo.UserAccountRepository;


@Service
public class GoogleTOTPService {

    private final GoogleAuthenticator gAuth = new GoogleAuthenticator();
    private final UserAccountRepository userAccountRepository;

    public GoogleTOTPService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public String generateSecret(String username) {
        UserAccount userAccount = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Unknown user: " + username));
        String secret = userAccount.getGoogleAuthenticatorSecret();
        if (secret == null) {
            secret = gAuth.createCredentials().getKey();
            userAccount.setGoogleAuthenticatorSecret(secret);
            userAccountRepository.saveAndFlush(userAccount);
        }
        return secret;
    }

    public boolean verifyCode(String username, String code) {
        String secret = getSecret(username);
        if (secret == null || code == null || !code.matches("\\d{6}")) {
            return false;
        }

        return gAuth.authorize(secret, Integer.parseInt(code));
    }

    public String getSecret(String username) {
        return userAccountRepository.findByUsername(username)
            .map(UserAccount::getGoogleAuthenticatorSecret)
            .orElse(null);
    }

    public String qr(String secret, String username) {

        QrData data = new QrData.Builder()
            .label(username)
            .secret(secret)
            .issuer("MyApp")
            .build();

        try {
            ZxingPngQrGenerator generator = new ZxingPngQrGenerator();
            byte[] image = generator.generate(data);
            return Utils.getDataUriForImage(image, generator.getImageMimeType());
        } catch (QrGenerationException ex) {
            throw new IllegalStateException("Unable to generate the TOTP QR code", ex);
        }
    }
}