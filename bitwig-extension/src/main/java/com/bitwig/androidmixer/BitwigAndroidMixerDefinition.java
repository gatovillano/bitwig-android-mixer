package com.bitwig.androidmixer;

import com.bitwig.extension.api.PlatformType;
import com.bitwig.extension.controller.AutoDetectionMidiPortNamesList;
import com.bitwig.extension.controller.ControllerExtension;
import com.bitwig.extension.controller.ControllerExtensionDefinition;
import com.bitwig.extension.controller.api.ControllerHost;

import java.util.UUID;

public class BitwigAndroidMixerDefinition extends ControllerExtensionDefinition {
    private static final UUID DRIVER_ID = UUID.fromString("8a3b1f20-4c9d-4e7a-9b12-3f6a5c8d1e90");

    @Override
    public String getName() {
        return "Android Mixer Bridge";
    }

    @Override
    public String getAuthor() {
        return "Bitwig Android Mixer";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public UUID getId() {
        return DRIVER_ID;
    }

    @Override
    public String getHardwareVendor() {
        return "Android";
    }

    @Override
    public String getHardwareModel() {
        return "Wi-Fi Mixer";
    }

    @Override
    public int getRequiredAPIVersion() {
        return 18;
    }

    @Override
    public int getNumMidiInPorts() {
        return 0;
    }

    @Override
    public int getNumMidiOutPorts() {
        return 0;
    }

    @Override
    public void listAutoDetectionMidiPortNames(
            final AutoDetectionMidiPortNamesList list,
            final PlatformType platformType) {
        // Network-based extension (WebSocket); no MIDI ports required.
    }

    @Override
    public ControllerExtension createInstance(final ControllerHost host) {
        return new BitwigAndroidMixerExtension(this, host);
    }
}
