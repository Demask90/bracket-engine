package io.github.demask90.bracket;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Il podio di una categoria, calcolato dai risultati: oro e argento possono mancare finché la finale non è conclusa.
 * Gli argenti sono due quando la finale finisce senza vincitore (oro non assegnato).
 */
public record Podio(UUID oro, List<UUID> argenti, List<UUID> bronzi) {

    public Podio {
        argenti = List.copyOf(argenti);
        bronzi = List.copyOf(bronzi);
    }

    static Podio nessuno() {
        return new Podio(null, List.of(), List.of());
    }

    /** L'argento quando è uno solo; null se manca o se sono due. */
    public UUID argento() {
        return argenti.size() == 1 ? argenti.getFirst() : null;
    }

    public boolean vuoto() {
        return oro == null && argenti.isEmpty() && bronzi.isEmpty();
    }

    public boolean contiene(UUID iscrizione) {
        return iscrizione.equals(oro) || argenti.contains(iscrizione) || bronzi.contains(iscrizione);
    }

    /** Il podio senza gli atleti {@code esclusi}: il loro posto resta vuoto. */
    public Podio senza(Set<UUID> esclusi) {
        if (esclusi.isEmpty()) return this;
        return new Podio(
                oro != null && esclusi.contains(oro) ? null : oro,
                argenti.stream().filter(a -> !esclusi.contains(a)).toList(),
                bronzi.stream().filter(b -> !esclusi.contains(b)).toList());
    }
}
