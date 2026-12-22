import java.nio.file.*;
import java.security.*;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

// Same local signing identity as Android. Neither the key nor the password enters Git.
class SignChannel {
    public static void main(String[] args) throws Exception {
        KeyStore ks = KeyStore.getInstance(Path.of(args[0]).toFile(), System.getenv("COOKBOOK_SIGN_PASSWORD").toCharArray());
        var cert = ks.getCertificate(args[1]);
        var fingerprint = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded()));
        if (!fingerprint.equals("2a0bd45ed399671a2e1f095850de6ae27a49e0664fa008eafe0faa3fa2ae6b63"))
            throw new GeneralSecurityException("Wrong Android signing certificate");
        var key = (PrivateKey) ks.getKey(args[1], System.getenv("COOKBOOK_SIGN_PASSWORD").toCharArray());
        byte[] payload = Files.readAllBytes(Path.of("build/channel-payload.json"));
        var signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update("CookbookChannel/v1\n".getBytes(StandardCharsets.UTF_8));
        signature.update(payload);
        var signed = signature.sign();
        signature.initVerify(cert.getPublicKey());
        signature.update("CookbookChannel/v1\n".getBytes(StandardCharsets.UTF_8));
        signature.update(payload);
        if (!signature.verify(signed)) throw new SignatureException("Invalid update signature");
        var encoder = Base64.getEncoder();
        Files.writeString(Path.of("updates/stable.json"),"{\"payload\":\""+encoder.encodeToString(payload)+"\",\"signature\":\""+encoder.encodeToString(signed)+"\"}\n");
    }
}
