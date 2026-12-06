package io.github.demask90.bracket;

import java.util.List;

/**
 * «Da 3 in su» della tabella dei pochi iscritti, in un posto solo: le due scelte e i limiti di «Girone
 * fino a». Li usano il tabellone (che fa il girone), la configurazione (che lo salva) e i file di modello (che lo
 * importano): i tre non possono dire cose diverse. Java puro, come il motore del tabellone che lo legge.
 */
public final class DaTreInSu {

    public static final String ELIMINAZIONE = "ELIMINAZIONE";
    public static final String GIRONE = "GIRONE";

    /** Le scelte di «Da 3 in su», nell'ordine in cui si mostrano. */
    public static final List<String> SCELTE = List.of(ELIMINAZIONE, GIRONE);

    /** Il girone più piccolo: da 3 in su (con 2 c'è la finale). */
    public static final int GIRONE_MINIMO = 3;

    /**
     * Il girone più grande che il motore sa fare oggi: solo quello da 3. Il girone da 4 e da 5 è un pezzo del motore a
     * parte: fino ad allora «Girone fino a» 4 o 5 si rifiuta, mai un'eliminazione al suo posto.
     */
    public static final int GIRONE_FINO_A_OGGI = 3;

    /** «Girone fino a» del modello: le scelte che la pagina mostra, oltre oggi spente. */
    public static final int GIRONE_FINO_A_DEL_MODELLO = 5;

    private DaTreInSu() {}

    /** Vero se è una delle due scelte di «Da 3 in su». */
    public static boolean scelta(String da3) {
        return SCELTE.contains(da3);
    }

    /** Vero se «Girone fino a» è un girone che il motore sa fare oggi. */
    public static boolean siFaOggi(int girMax) {
        return girMax >= GIRONE_MINIMO && girMax <= GIRONE_FINO_A_OGGI;
    }

    /**
     * Il perché di un «Girone fino a» oltre il motore, lo stesso ovunque: minuscolo e
     * senza punto, chi lo usa lo mette nella sua frase.
     */
    public static String soloFinoAOggi() {
        return "il girone per ora si fa solo tra " + GIRONE_FINO_A_OGGI + (GIRONE_FINO_A_OGGI == 1 ? " atleta" : " atleti");
    }
}
