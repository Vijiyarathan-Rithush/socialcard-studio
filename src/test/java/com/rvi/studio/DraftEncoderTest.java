package com.rvi.studio;

import com.rvi.application.NDefDecoder;
import com.rvi.domain.NDefText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class DraftEncoderTest
{
    @Test
    void countsTheEncodedNdefMessage()
    {
        final List<NDefText> records = List.of(new NDefText("Hi", "en"));
        final DraftEncoding draft = new DraftEncoder().encode(List.copyOf(records));

        assertEquals(9, draft.ndefBytes());
        assertEquals(records, new NDefDecoder().decode(draft.message()));
    }

    @Test
    void supportsLargerClassicDraftsIncludingAnExactFit()
    {
        final DraftEncoder encoder = new DraftEncoder();
        // A long-form text record with language "en" adds ten bytes.
        final DraftEncoding beyondTypicalNtag = encoder.encode(List.of(new NDefText("x".repeat(482), "en")));
        final DraftEncoding exact = encoder.encode(List.of(new NDefText("x".repeat(706), "en")));
        final DraftEncoding tooLarge = encoder.encode(List.of(new NDefText("x".repeat(707), "en")));

        assertEquals(DraftEncoding.TYPICAL_NTAG215_LIMIT + 1, beyondTypicalNtag.ndefBytes());
        assertTrue(beyondTypicalNtag.fitsLargestLayout());
        assertEquals(716, exact.ndefBytes());
        assertTrue(exact.fitsLargestLayout());
        assertFalse(tooLarge.fitsLargestLayout());
    }
}
