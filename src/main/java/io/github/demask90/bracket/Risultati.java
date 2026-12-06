package io.github.demask90.bracket;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * I risultati dichiarati dal tavolo, come li vede il motore del tabellone: per ogni incontro la fase, i due atleti che
 * l'hanno combattuto e il vincitore (null se concluso senza vincitore); i punti fatti solo quando il tavolo registra il
 * punteggio (null quando registra solo l'esito). Un risultato vale solo finché fase e atleti sono quelli che
 * l'incontro ha oggi: dopo la correzione di un incontro precedente l'incontro seguente torna da rifare, senza che il suo
 * risultato vecchio finisca sul podio. Immutabile: ogni metodo restituisce una copia. Si scrive con
 * {@link Svolgimento#registra}, che mette gli atleti di oggi.
 */
public record Risultati(Map<Integer, Esito> esiti, Map<UUID, Integer> puntiFatti) {

    public Risultati {
        esiti = Map.copyOf(esiti);
        puntiFatti = puntiFatti == null ? null : Map.copyOf(puntiFatti);
    }

    /** Nessun risultato ancora, e il tavolo registra solo l'esito. */
    public static Risultati soloEsito() {
        return new Risultati(Map.of(), null);
    }

    public Risultati con(int numero, Esito esito) {
        Map<Integer, Esito> e = new HashMap<>(esiti);
        e.put(numero, Objects.requireNonNull(esito, "esito"));
        return new Risultati(e, puntiFatti);
    }

    public Risultati annulla(int numero) {
        Map<Integer, Esito> e = new HashMap<>(esiti);
        e.remove(numero);
        return new Risultati(e, puntiFatti);
    }

    public Risultati conPunti(Map<UUID, Integer> punti) {
        return new Risultati(esiti, punti);
    }

    /** Il risultato dell'incontro, se vale ancora: stessa fase e stessi due atleti di oggi; altrimenti null. */
    Esito valido(int numero, Fase fase, UUID a, UUID b) {
        if (a == null || b == null) return null;
        return valido(numero, fase, Set.of(a, b));
    }

    /**
     * Come sopra con gli atleti che l'incontro ha oggi: due, oppure uno solo quando l'altro lato è vuoto per sempre
     * (walkover dopo un incontro senza vincitore).
     */
    Esito valido(int numero, Fase fase, Set<UUID> lati) {
        Esito e = esiti.get(numero);
        if (e == null || lati.isEmpty() || e.fase() != fase) return null;
        return e.lati().equals(lati) ? e : null;
    }

    /**
     * Un incontro concluso: la fase, i due atleti e il vincitore, che è sempre uno dei due (null: senza vincitore). Con
     * un atleta solo (l'altro lato è vuoto) è un walkover e il vincitore è lui.
     */
    public record Esito(Fase fase, Set<UUID> lati, UUID vincitore, boolean perdeMedaglia) {

        /** Un esito che non toglie la medaglia a chi perde. */
        public Esito(Fase fase, Set<UUID> lati, UUID vincitore) {
            this(fase, lati, vincitore, false);
        }

        /**
         * Chi perde la medaglia con questo risultato (un verdetto che non mantiene il premio, per esempio una
         * squalifica comportamentale): l'altro atleta; nessuno se non c'è un vincitore o se il verdetto la mantiene.
         */
        public Set<UUID> senzaMedaglia() {
            if (!perdeMedaglia || vincitore == null) return Set.of();
            return lati.stream().filter(u -> !u.equals(vincitore)).collect(java.util.stream.Collectors.toSet());
        }

        public Esito {
            Objects.requireNonNull(fase, "fase");
            lati = Set.copyOf(lati);
            if (lati.isEmpty() || lati.size() > 2) {
                throw new TabelloneNonValidoException("Un incontro ha due atleti diversi.");
            }
            if (lati.size() == 1 && vincitore == null) {
                throw new TabelloneNonValidoException("Con un lato vuoto chi c'è ha la vittoria per assenza.");
            }
            if (vincitore != null && !lati.contains(vincitore)) {
                throw new TabelloneNonValidoException("Il vincitore è uno dei due atleti dell'incontro.");
            }
        }
    }
}
