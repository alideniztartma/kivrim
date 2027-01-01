// Local-only test package signer. Run with java --class-path apksig.jar Sign.java store.p12 in.apk out.apk
// Use the matching Android Gradle Plugin version's com.android.tools.build:apksig library.
import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import java.io.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

class Sign {
    public static void main(String[] args) throws Exception {
        if(args.length!=3) throw new IllegalArgumentException("store.p12 in.apk out.apk");
        char[] password = System.console()!=null
                ? System.console().readPassword("Keystore password: ")
                : new BufferedReader(new InputStreamReader(System.in)).readLine().toCharArray();
        KeyStore store=KeyStore.getInstance("PKCS12");
        try(InputStream in=new FileInputStream(args[0])) { store.load(in,password); }
        String alias=store.aliases().nextElement();
        PrivateKey key=(PrivateKey)store.getKey(alias,password);
        Arrays.fill(password,'\0');
        X509Certificate cert=(X509Certificate)store.getCertificate(alias);
        File source=new File(args[1]), target=new File(args[2]);
        if(target.exists() || !source.isFile()) throw new IOException("Verify input and output paths");
        ApkSigner.SignerConfig config=new ApkSigner.SignerConfig.Builder("kivrim",key,List.of(cert)).build();
        new ApkSigner.Builder(List.of(config)).setInputApk(source).setOutputApk(target)
            .setMinSdkVersion(28).setV1SigningEnabled(false).setV2SigningEnabled(true)
            .setV3SigningEnabled(false).setV4SigningEnabled(false).build().sign();
        var result=new ApkVerifier.Builder(target).build().verify();
        if(!result.isVerified() || !result.isVerifiedUsingV2Scheme() ||
           !result.getSignerCertificates().equals(List.of(cert))) {
            target.delete();
            throw new SecurityException("Verification failed "+result.getErrors());
        }
        System.out.println("Verified signing certificate SHA-256 "+
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded())));
    }
}
