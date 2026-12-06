package io.github.demask90.bracket;

import java.util.List;
import java.util.Objects;

/**
 * Una categoria con un solo iscritto: l'atleta sale di categoria (l'app propone l'accorpamento e una persona
 * conferma), prende l'oro senza combattere, oppure non prende medaglie.
 */
public record SenzaIncontri(Partecipante atleta, FormulaPerIscritti.UnIscritto scelta, long seme)
        implements Svolgimento {

    public SenzaIncontri {
        Objects.requireNonNull(atleta, "atleta");
        Objects.requireNonNull(scelta, "scelta");
    }

    public boolean daAccorpare() {
        return scelta == FormulaPerIscritti.UnIscritto.SALE_DI_CATEGORIA;
    }

    @Override
    public Podio podio(Risultati risultati) {
        return scelta == FormulaPerIscritti.UnIscritto.ORO_SENZA_COMBATTERE
                ? new Podio(atleta.iscrizione(), List.of(), List.of())
                : Podio.nessuno();
    }

    @Override
    public Risultati registra(Risultati risultati, int numero, java.util.UUID vincitore) {
        throw new TabelloneNonValidoException("Questa categoria non ha incontri.");
    }

    @Override
    public List<IncontroPrevisto> previsti(Risultati risultati) {
        return List.of();
    }

    @Override
    public Occupante occupa(Provenienza lato, Risultati risultati) {
        return lato.partecipante() == null
                ? new Occupante.DaDecidere()
                : new Occupante.Noto(lato.partecipante().iscrizione());
    }

    @Override
    public boolean dipendeDa(int numero, int altro) {
        return false;
    }
}
