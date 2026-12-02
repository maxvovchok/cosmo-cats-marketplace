import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.stream.Collectors;

/**
 * Prints an RS256 JWT for local manual testing, signed with the dev key that the local WireMock JWKS trusts.
 * Usage (from the project root): java scripts/security/DevToken.java ADMIN [USER ...]
 * The dev key is public on purpose: it only works against the local stub, never against a real identity provider.
 */
public class DevToken {

    public static void main(String[] args) throws Exception {
        String roles = Arrays.stream(args.length == 0 ? new String[] {"USER"} : args)
                .map(role -> "\"" + role + "\"").collect(Collectors.joining(","));
        long now = Instant.now().getEpochSecond();
        String header = "{\"alg\":\"RS256\",\"typ\":\"JWT\",\"kid\":\"cosmo-dev\"}";
        String payload = ("{\"iss\":\"http://localhost:8089\",\"aud\":\"cosmo-cats-marketplace\",\"sub\":\"luna@cosmo-cats.space\","
                + "\"roles\":[%s],\"iat\":%d,\"exp\":%d}").formatted(roles, now, now + 3600);
        String signingInput = base64(header.getBytes(StandardCharsets.UTF_8)) + "." + base64(payload.getBytes(StandardCharsets.UTF_8));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey(Path.of("scripts/security/dev-private-key.pem")));
        signature.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        System.out.println(signingInput + "." + base64(signature.sign()));
    }

    private static PrivateKey privateKey(Path pem) throws Exception {
        String base64 = Files.readString(pem).replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }

    private static String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
