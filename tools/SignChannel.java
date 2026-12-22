import java.nio.file.*;
import java.security.*;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

// Same local signing identity as Android. Neither the key nor the password enters Git.
class SignChannel {
    public static void main(String[] args) throws Exception {
        KeyStore ks = KeyStore.getInstance(Path.of(args[0]).toFile(), System.getenv("COOKBOOK_SIGN_PASSWORD").toCharArray());
        var key = (PrivateKey) ks.getKey(args[1], System.getenv("COOKBOOK_SIGN_PASSWORD").toCharArray());
        byte[] payload = Files.readAllBytes(Path.of("build/channel-payload.json"));
        var signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update("CookbookChannel/v1\n".getBytes(StandardCharsets.UTF_8));
        signature.update(payload);
        var encoder = Base64.getEncoder();
        Files.writeString(Path.of("updates/stable.json"),"{\"payload\":\""+encoder.encodeToString(payload)+"\",\"signature\":\""+encoder.encodeToString(signature.sign())+"\"}\n");
    }
}
