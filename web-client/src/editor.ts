import { basicSetup, EditorView } from "codemirror";
import { Compartment, EditorState, Transaction } from "@codemirror/state";
import type { LocalChange } from "./localChanges";
import { diffText } from "./textDiff";

const editable = new Compartment();

export function createEditor(
    parent: HTMLElement,
    initialText: string,
    onLocalChanges: (changes: LocalChange[]) => void,
): EditorView {
    const listener = EditorView.updateListener.of((update) => {
        if (!update.docChanged) return;
        // Zmiany z sieci mają etykietę "remote": nie traktujemy ich jak pisania użytkownika.
        if (update.transactions.some((tr) => tr.annotation(Transaction.remote))) return;

        const changes: LocalChange[] = [];
        // Pozycje fromA/toA są liczone w tekście SPRZED zmiany.
        update.changes.iterChanges((fromA, toA, _fromB, _toB, inserted) => {
            changes.push({ from: fromA, deleteCount: toA - fromA, insert: inserted.toString() });
        });
        // Od końca do początku, żeby późniejsze zmiany nie przesuwały wcześniejszych pozycji.
        onLocalChanges(changes.reverse());
    });

    return new EditorView({
        parent,
        state: EditorState.create({
            doc: initialText,
            extensions: [basicSetup, EditorView.lineWrapping, editable.of(EditorView.editable.of(true)), listener],
        }),
    });
}

export function showRemoteText(view: EditorView, newText: string): void {
    const change = diffText(view.state.doc.toString(), newText);
    if (change === null) return;
    view.dispatch({
        changes: change,
        annotations: [Transaction.remote.of(true), Transaction.addToHistory.of(false)],
    });
}

export function makeReadOnly(view: EditorView): void {
    view.dispatch({ effects: editable.reconfigure(EditorView.editable.of(false)) });
}