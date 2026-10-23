package com.wakeonlan.app;

import com.wakeonlan.app.network.WolSender;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WolSenderTest {

    @Test
    public void isValidMac_acceptsValidFormats() {
        assertTrue(WolSender.isValidMac("AA:BB:CC:DD:EE:FF"));
        assertTrue(WolSender.isValidMac("aa:bb:cc:dd:ee:ff"));
        assertTrue(WolSender.isValidMac("AA-BB-CC-DD-EE-FF"));
        assertTrue(WolSender.isValidMac("AABBCCDDEEFF"));
        assertTrue(WolSender.isValidMac("00:11:22:33:44:55"));
    }

    @Test
    public void isValidMac_rejectsInvalidFormats() {
        assertFalse(WolSender.isValidMac(null));
        assertFalse(WolSender.isValidMac(""));
        assertFalse(WolSender.isValidMac("AA:BB:CC:DD:EE")); // 5 bytes
        assertFalse(WolSender.isValidMac("AA:BB:CC:DD:EE:FF:11")); // 7 bytes
        assertFalse(WolSender.isValidMac("GG:BB:CC:DD:EE:FF")); // G is invalid hex
    }

    @Test
    public void macToBytes_convertsCorrectly() {
        String mac = "00:11:22:AA:BB:CC";
        byte[] bytes = WolSender.macToBytes(mac);
        byte[] expected = new byte[]{
                (byte) 0x00, (byte) 0x11, (byte) 0x22,
                (byte) 0xAA, (byte) 0xBB, (byte) 0xCC
        };
        assertArrayEquals(expected, bytes);
    }

    @Test
    public void createMagicPacket_creates102BytesWithCorrectPayload() {
        byte[] macBytes = new byte[]{1, 2, 3, 4, 5, 6};
        byte[] packet = WolSender.createMagicPacket(macBytes);

        assertEquals(102, packet.length);

        // Primeiros 6 bytes devem ser 0xFF
        for (int i = 0; i < 6; i++) {
            assertEquals((byte) 0xFF, packet[i]);
        }

        // Próximos 16 * 6 bytes devem ser 16 repetições de macBytes
        for (int rep = 0; rep < 16; rep++) {
            for (int byteIdx = 0; byteIdx < 6; byteIdx++) {
                assertEquals(macBytes[byteIdx], packet[6 + rep * 6 + byteIdx]);
            }
        }
    }
}
