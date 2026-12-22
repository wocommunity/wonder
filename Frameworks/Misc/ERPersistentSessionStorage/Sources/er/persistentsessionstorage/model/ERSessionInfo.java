package er.persistentsessionstorage.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.webobjects.appserver.WOSession;
import com.webobjects.eocontrol.EOEditingContext;
import com.webobjects.foundation.NSData;
import com.webobjects.foundation.NSForwardException;

import er.extensions.foundation.ERXProperties;

public class ERSessionInfo extends er.persistentsessionstorage.model.eogen._ERSessionInfo {
	/**
	 * Do I need to update serialVersionUID?
	 * See section 5.6 <cite>Type Changes Affecting Serialization</cite> on page 51 of the 
	 * <a href="http://java.sun.com/j2se/1.4/pdf/serial-spec.pdf">Java Object Serialization Spec</a>
	 */
	private static final long serialVersionUID = 1L;

	private static final Logger log = LoggerFactory.getLogger(ERSessionInfo.class);
	
	public static final boolean USE_COMPRESSION = ERXProperties.booleanForKeyWithDefault("er.persistentsessionstorage.compressSessionData", true);

	public static final ERSessionInfoClazz<ERSessionInfo> clazz = new ERSessionInfoClazz<>();

	public static class ERSessionInfoClazz<T extends ERSessionInfo> extends
			er.persistentsessionstorage.model.eogen._ERSessionInfo._ERSessionInfoClazz<T> {
		/* more clazz methods here */
	}

	/**
	 * Initializes the EO. This is called when an EO is created, not when it is
	 * inserted into an EC.
	 */
	@Override
	public void init(EOEditingContext ec) {
		super.init(ec);
		setIntLock(Integer.valueOf(0));
	}
	
	@Override
	public void willUpdate() {
		super.willUpdate();
		Integer lock = Integer.valueOf(intLock().intValue() + 1);
		setIntLock(lock);
	}

	public WOSession session() {
		return sessionFromArchivedData(sessionData());
	}
	
	private ObjectOutputStream outputStream(ByteArrayOutputStream baos) throws IOException  {
		return USE_COMPRESSION
				? new ObjectOutputStream(new DeflaterOutputStream(baos))
				: new ObjectOutputStream(baos);
	}
	
	private ObjectInputStream inputStream(ByteArrayInputStream bais) throws IOException {
		return USE_COMPRESSION
				? new ObjectInputStream(new InflaterInputStream(bais))
				: new ObjectInputStream(bais);
	}

	public void archiveDataFromSession(WOSession session) {
		final ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try(final ObjectOutputStream oos = outputStream(baos)) {
			oos.writeObject(session);
		} catch (IOException e) {
			throw NSForwardException._runtimeExceptionForThrowable(e);
		}
		final byte[] bytes = baos.toByteArray();
		final NSData data = new NSData(bytes);
		setSessionData(data);
	}

	public WOSession sessionFromArchivedData(NSData data) {
		Object object = null;
		ByteArrayInputStream bais = new ByteArrayInputStream(data.bytes());
		try(final ObjectInputStream ois = inputStream(bais)) {
			object = ois.readObject();
		} catch (IOException | ClassNotFoundException | RuntimeException e) {
			log.warn("Failed to deserialize session", e);
		}
		return (WOSession) object;
	}
}
