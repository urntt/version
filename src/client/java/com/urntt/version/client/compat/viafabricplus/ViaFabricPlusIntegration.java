package com.urntt.version.client.compat.viafabricplus;

import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.viaversion.viafabricplus.api.entrypoint.ViaFabricPlusEntrypoint;

/**
 * ViaFabricPlus's {@code viafabricplus} entrypoint. ViaFabricPlus only calls it when it is installed, so this package
 * is the only place that may reference ViaFabricPlus classes.
 */
public final class ViaFabricPlusIntegration implements ViaFabricPlusEntrypoint {
	@Override
	public void onPreLoading() {
		ViaFabricPlusBridge.register(new ViaFabricPlusTarget());
	}
}
