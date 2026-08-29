package de.demo.pwencoders;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.security.crypto.password.PasswordEncoder;

public class Sha512PasswordEncoder implements PasswordEncoder {

    private static final HexFormat HEX_FORMAT = HexFormat.of();

    @Override
    public String encode(CharSequence rawPassword) {
        return hashWithSha512(rawPassword.toString());
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        return MessageDigest.isEqual(
                encode(rawPassword).getBytes(StandardCharsets.US_ASCII),
                encodedPassword.getBytes(StandardCharsets.US_ASCII));
    }

    private String hashWithSha512(String input) {
        try {
            var messageDigest = MessageDigest.getInstance("SHA-512");
            messageDigest.update("salt".getBytes(StandardCharsets.UTF_8));
            return HEX_FORMAT.formatHex(messageDigest.digest(input.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-512 must be available in the JDK", exception);
        }
    }
}
