package com.rvi.studio;

import com.rvi.domain.NDefMessage;

record DraftEncoding(NDefMessage message, int ndefBytes)
{
    // 496 data bytes less the extended TLV header and terminator on a typical NTAG215.
    static final int TYPICAL_NTAG215_LIMIT = 491;
    // 15 NFC sectors of 48 bytes less the extended TLV header; exact fit omits the terminator.
    static final int FULL_CLASSIC_1K_LIMIT = 716;

    DraftEncoding(final NDefMessage message)
    {
        this(message, message.data().length);
    }

    boolean fitsLargestLayout()
    {
        return ndefBytes <= FULL_CLASSIC_1K_LIMIT;
    }
}
