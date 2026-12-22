package er.vertx.woadaptor;

import java.io.File;
import java.io.IOException;
import java.security.GeneralSecurityException;

import com.webobjects.foundation.NSForwardException;

import io.vertx.core.net.PemKeyCertOptions;

public final class CertificateUtils {
	
	private CertificateUtils() {}
	
	static final String PRIVATE_KEY_FILE_NAME = "privkey.pem";
	static final String FULL_CHAIN_FILE_NAME = "fullchain.pem";


	public static PemKeyCertOptions optionsForHostAndDir(final String hostName, final File dir) {
		final File keyFile = new File(dir, PRIVATE_KEY_FILE_NAME);
		final File certFile = new File(dir, FULL_CHAIN_FILE_NAME);
		if (!keyFile.exists() || !certFile.exists()) {
			generateSelfSignedCertificate(hostName, dir);
		}
		return new PemKeyCertOptions().addKeyPath(keyFile.getAbsolutePath()).addCertPath(certFile.getAbsolutePath());
	}

	private static void generateSelfSignedCertificate(final String hostName, final File dir) {
		if(!isBouncyCastlePresent()) {
			throw new RuntimeException("Certificate and keyfile not found. The acme.certbot.certificates.path system property must be set. If not set, bouncy castle dependencies for self-signed certificate generation at /tmp/devcerts/ must be included.");
		}
		if(!dir.exists()) {
			dir.mkdirs();
		}
		try {
			BouncyCastleCertificateGenerator.generateSelfSignedForHostInDir(hostName, dir);
		} catch (GeneralSecurityException | IOException e) {
			throw NSForwardException._runtimeExceptionForThrowable(e);
		}
	}
	
	private static boolean isBouncyCastlePresent() {
		try {
			Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider");
			return true;
		} catch (ClassNotFoundException e) {
			return false;
		}
	}
}
