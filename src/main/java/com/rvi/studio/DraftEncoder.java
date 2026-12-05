package com.rvi.studio;

import com.rvi.application.creator.NDefMessageCreator;
import com.rvi.domain.NDefContent;

import java.util.List;

final class DraftEncoder
{
    DraftEncoding encode(final List<NDefContent> records)
    {
        final NDefMessageCreator creator = new NDefMessageCreator();

        records.forEach(creator::add);
        return new DraftEncoding(creator.build());
    }
}
