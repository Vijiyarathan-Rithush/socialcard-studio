package com.rvi.studio;

import com.rvi.application.NDefEncoder;
import com.rvi.application.exception.ReaderServiceException;
import org.junit.jupiter.api.Test;

import javax.smartcardio.*;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class PcscTagConnectionTest
{
    private static final String READER = "ACS ACR122U PICC";
    private static final String CLASSIC = "3b8f8001804f0ca000000306030001000000006a";
    private static final String ULTRALIGHT = "3b8f8001804f0ca0000003060300030000000068";
    private static final String NTAG215_VERSION = "d5430000040402010011039000";

    @Test
    void classicAcceptsFourByteUidAndUsesClassicWritePath() throws CardException
    {
        final ScriptedCard card = new ScriptedCard(CLASSIC, "010203049000");
        try (TagConnection tag = PcscTagConnection.open(card, READER))
        {
            assertEquals("01020304", tag.readId());
            assertThrows(CardException.class, () -> tag.write(new NDefEncoder().encodeURI("https://example.com")));
        }

        // Get UID, then Classic's directory key load. The simulated link drops at this step.
        assertEquals(List.of(0xCA, 0x82), card.instructions);
        assertEquals(Boolean.TRUE, card.disconnectReset);
    }

    @Test
    void ntag215RequiresVersionProbeAndKeepsSevenByteUid() throws CardException
    {
        final ScriptedCard card = new ScriptedCard(ULTRALIGHT, NTAG215_VERSION, "040102030405069000");
        try (TagConnection tag = PcscTagConnection.open(card, READER))
        {
            assertEquals("04010203040506", tag.readId());
            assertThrows(CardException.class, () -> tag.write(new NDefEncoder().encodeURI("https://example.com")));
        }
        // Direct transmit for GET_VERSION, get UID, then read the NTAG capability container.
        assertEquals(List.of(0x00, 0xCA, 0xB0), card.instructions);
        assertEquals(Boolean.TRUE, card.disconnectReset);
    }

    @Test
    void writeStatusIncludesTheFailedClassicOperationAndReaderStatus() throws CardException
    {
        final ScriptedCard card = new ScriptedCard(CLASSIC, "010203049000", "9000", "6300");
        final TagConnection connection = PcscTagConnection.open(card, READER);
        final NfcTagAccess access = new NfcTagAccess(name -> connection);
        final var message = new NDefEncoder().encodeURI("https://rithush.dev");

        final var failure = assertThrows(ReaderServiceException.class,
                () -> access.write(READER, "01020304", message));
        final String status = StudioController.errorMessage("Write failed", failure);

        assertTrue(status.contains("authenticate sector 0"));
        assertTrue(status.contains("6300"));
        assertTrue(status.contains("Read the tag before trying again."));
        assertEquals(List.of(0xCA, 0x82, 0x86), card.instructions);
    }

    @Test
    void uidTransportFailureIsReportedBeforeWriting() throws CardException
    {
        final ScriptedCard card = new ScriptedCard(CLASSIC);
        final TagConnection connection = PcscTagConnection.open(card, READER);
        final NfcTagAccess access = new NfcTagAccess(name -> connection);

        final var failure = assertThrows(ReaderServiceException.class, () -> access.write(READER,
                "01020304", new NDefEncoder().encodeURI("https://example.com")));
        final String status = StudioController.errorMessage("Write failed", failure);

        assertTrue(status.contains("No write was started."));
        assertTrue(status.contains("Simulated disconnect"));
        assertEquals(List.of(0xCA), card.instructions);
    }

    @Test
    void unsupportedProductIsDisconnectedBeforeAnyWrite()
    {
        final ScriptedCard card = new ScriptedCard(ULTRALIGHT, "d543000004040201000f039000");
        assertThrows(ReaderServiceException.class, () -> PcscTagConnection.open(card, READER));
        assertEquals(List.of(0x00), card.instructions);
        assertEquals(Boolean.FALSE, card.disconnectReset);
    }

    @Test
    void invalidUidCannotAuthorizeAWrite() throws CardException
    {
        for (String response : List.of("9000", "0102039000", "010203046a82"))
        {
            final ScriptedCard card = new ScriptedCard(CLASSIC, response);
            try (TagConnection tag = PcscTagConnection.open(card, READER))
            {
                assertThrows(ReaderServiceException.class, tag::readId);
            }
            assertEquals(List.of(0xCA), card.instructions);
            assertEquals(Boolean.FALSE, card.disconnectReset);
        }
    }

    private static final class ScriptedCard extends Card
    {
        private final ATR atr;
        private final ArrayDeque<String> responses;
        private final List<Integer> instructions = new ArrayList<>();
        private Boolean disconnectReset;

        ScriptedCard(String atr, String... responses)
        {
            this.atr = new ATR(HexFormat.of().parseHex(atr));
            this.responses = new ArrayDeque<>(List.of(responses));
        }

        @Override public ATR getATR() { return atr; }
        @Override public String getProtocol() { return "T=1"; }
        @Override public void disconnect(boolean reset) { disconnectReset = reset; }
        @Override public void beginExclusive() {}
        @Override public void endExclusive() {}
        @Override public CardChannel openLogicalChannel() { throw new UnsupportedOperationException(); }
        @Override public byte[] transmitControlCommand(int code, byte[] bytes) { throw new UnsupportedOperationException(); }

        @Override public CardChannel getBasicChannel()
        {
            return new CardChannel()
            {
                @Override public Card getCard() { return ScriptedCard.this; }
                @Override public int getChannelNumber() { return 0; }
                @Override public void close() { throw new UnsupportedOperationException(); }
                @Override public int transmit(ByteBuffer command, ByteBuffer response) { throw new UnsupportedOperationException(); }

                @Override public ResponseAPDU transmit(CommandAPDU command) throws CardException
                {
                    instructions.add(command.getINS());
                    if (responses.isEmpty())
                    {
                        throw new CardException("Simulated disconnect");
                    }
                    return new ResponseAPDU(HexFormat.of().parseHex(responses.removeFirst()));
                }
            };
        }
    }
}
