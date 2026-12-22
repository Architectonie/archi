package org.architectonie.archi.views.jshell.evolv;

import java.util.List;

import org.eclipse.jface.fieldassist.ContentProposal;
import org.eclipse.jface.fieldassist.IContentProposal;
import org.eclipse.jface.fieldassist.IContentProposalProvider;

/**
 * FEAT_030.1 — Fournisseur d'autocomplétion pour le champ de saisie « JShell (Evolv.) ».
 *
 * <p>Délègue au {@link JShellEvolvEngine} (SourceCodeAnalysis du JShell embarqué) :
 * les snippets, variables, méthodes et classes visibles dans la session sont proposés.
 */
public final class EvolvCompletionProvider implements IContentProposalProvider {

    private final JShellEvolvEngine engine;

    public EvolvCompletionProvider(JShellEvolvEngine engine) {
        this.engine = engine;
    }

    @Override
    public IContentProposal[] getProposals(String contents, int position) {
        if (contents == null) {
            return new IContentProposal[0];
        }
        String prefix = contents.substring(0, Math.min(position, contents.length()));
        List<String> suggestions = engine.complete(prefix);
        return suggestions.stream()
                .map(ContentProposal::new)
                .toArray(IContentProposal[]::new);
    }

}
