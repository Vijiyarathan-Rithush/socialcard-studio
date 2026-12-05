package com.rvi.studio;

import com.rvi.application.CardRepositories;
import com.rvi.application.IReaderRepository;
import com.rvi.application.exception.ReaderServiceException;
import com.rvi.domain.NDefMessage;

import javax.smartcardio.Card;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import javax.smartcardio.TerminalFactory;
import java.util.HexFormat;

final class PcscTagConnection implements TagConnection
{
    private static final CommandAPDU GET_UID = new CommandAPDU(0xFF, 0xCA, 0, 0, 256);
    private static final int SUCCESS_STATUS = 0x9000;

    private final Card card;
    private final IReaderRepository repository;
    private boolean resetOnClose;

    private PcscTagConnection(final Card card, final IReaderRepository repository)
    {
        this.card = card;
        this.repository = repository;
    }

    static TagConnection open(final Card card, final String readerName) throws CardException
    {
        try
        {
            return new PcscTagConnection(card, CardRepositories.forCard(card, readerName));
        }
        catch (CardException | RuntimeException error)
        {
            try
            {
                card.disconnect(error instanceof CardException);
            }
            catch (CardException | RuntimeException cleanup)
            {
                error.addSuppressed(cleanup);
            }
            throw error;
        }
    }

    static TagConnection open(final String readerName)
    {
        final CardTerminal terminal = TerminalFactory.getDefault().terminals().getTerminal(readerName);

        if (terminal == null)
        {
            throw new ReaderServiceException("The reader is no longer connected");
        }

        try
        {
            return open(terminal.connect("*"), terminal.getName());
        }
        catch (final CardException error)
        {
            throw new ReaderServiceException("Could not connect to the tag", error);
        }
    }

    @Override
    public String readId() throws CardException
    {
        final ResponseAPDU response;
        try
        {
            response = card.getBasicChannel().transmit(GET_UID);
        }
        catch (CardException error)
        {
            resetOnClose = true;
            throw error;
        }

        if (response.getSW() != SUCCESS_STATUS || (response.getNr() != 4 && response.getNr() != 7))
        {
            throw new ReaderServiceException("The reader could not read a valid tag UID");
        }

        return HexFormat.of().formatHex(response.getData());
    }

    @Override
    public void write(final NDefMessage message) throws CardException
    {
        try
        {
            repository.write(message);
        }
        catch (ReaderServiceException error)
        {
            // The Type 2 repository wraps PC/SC transport failures in a service exception.
            if (error.getCause() instanceof CardException || error.getCause() instanceof IllegalStateException)
            {
                resetOnClose = true;
                throw new CardException(error.getMessage(), error);
            }
            throw error;
        }
        catch (CardException error)
        {
            resetOnClose = true;
            throw error;
        }
    }

    @Override
    public void close() throws CardException
    {
        card.disconnect(resetOnClose);
    }
}
