package io.github.demask90.bracket;

/** Un sorteggio che le regole della categoria non permettono; il messaggio è in italiano e si mostra a chi sorteggia. */
public class TabelloneNonValidoException extends RuntimeException {

    public TabelloneNonValidoException(String messaggio) {
        super(messaggio);
    }
}
