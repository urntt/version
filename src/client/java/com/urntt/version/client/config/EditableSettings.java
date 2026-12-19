package com.urntt.version.client.config;

/**
 * Settings that the toggle key binding and the reset rules can change.
 */
public interface EditableSettings extends VersionSettings {
	/** Changes and saves the main toggle. */
	void setEnabled(boolean enabled);
}
