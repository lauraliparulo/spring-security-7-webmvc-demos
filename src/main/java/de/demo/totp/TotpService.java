package de.demo.totp;

import org.springframework.stereotype.Service;

import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.util.Utils;


@Service
public class TotpService {

    private final DefaultSecretGenerator secretGenerator = new DefaultSecretGenerator();

    private final CodeVerifier verifier = new DefaultCodeVerifier(
            new DefaultCodeGenerator(),
            new SystemTimeProvider()
    );

    public String generateSecret() {
        return secretGenerator.generate();
    }

    public boolean verify(String secret, String code) {
        return verifier.isValidCode(secret, code);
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
            System.getLogger(TotpService.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        return Utils.getDataUriForImage(image, generator.getImageMimeType());
    }
}
