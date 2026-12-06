package io.github.demask90.bracket;

/**
 * Chi occupa un lato di un incontro previsto: un partecipante già noto (primo turno, o arrivato con un passaggio senza
 * avversario), il vincitore di un incontro precedente oppure il perdente (finalina, tabellone da tre). Serve anche a
 * dire chi va sul podio: il bronzo è "il perdente della semifinale" o "il vincitore della finalina".
 */
public record Provenienza(Partecipante partecipante, Integer vincitoreDi, Integer perdenteDi) {

    public static Provenienza di(Partecipante p) {
        return new Provenienza(p, null, null);
    }

    public static Provenienza vincitore(int numero) {
        return new Provenienza(null, numero, null);
    }

    public static Provenienza perdente(int numero) {
        return new Provenienza(null, null, numero);
    }

    /** L'incontro da cui arriva il lato; 0 se il lato è un partecipante già noto. */
    int da() {
        if (vincitoreDi != null) return vincitoreDi;
        if (perdenteDi != null) return perdenteDi;
        return 0;
    }
}
