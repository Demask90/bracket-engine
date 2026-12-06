package io.github.demask90.bracket;

import java.util.List;
import java.util.Set;

/**
 * Fino a quando si corregge un risultato già dichiarato ("prima del seguente"): il presidente di giuria finché
 * nessun incontro che ne dipende è partito; dopo solo l'organizzatore (o il delegato con "modifica risultati"), con un
 * motivo, e l'app indica gli incontri da rifare senza annullarli da sola. Il permesso lo controlla il servizio.
 */
public record Correzione(List<Integer> incontriDaRifare) {

    public Correzione {
        incontriDaRifare = List.copyOf(incontriDaRifare);
    }

    public static Correzione valuta(Svolgimento svolgimento, int numero, Set<Integer> iniziati) {
        return new Correzione(iniziati.stream()
                .filter(altro -> altro != numero && svolgimento.dipendeDa(numero, altro))
                .sorted()
                .toList());
    }

    public boolean bastaIlPresidente() {
        return incontriDaRifare.isEmpty();
    }
}
