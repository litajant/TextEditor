import type { EditorView } from "codemirror";
import { RgaDocument } from "./crdt/rga";
import type { Operation } from "./crdt/types";
import { createEditor, makeReadOnly, showRemoteText } from "./editor";
import { applyLocalChanges } from "./localChanges";
import type { ClientMessage, ServerMessage } from "./protocol";
import "./style.css";

const documentId = new URLSearchParams(location.search).get("doc");
const newDocumentButton = document.querySelector<HTMLButtonElement>("#new-document")!;
const status = document.querySelector<HTMLParagraphElement>("#status")!;
const editorElement = document.querySelector<HTMLDivElement>("#editor")!;

newDocumentButton.addEventListener("click", async () => {
  const response = await fetch("/api/documents", { method: "POST" });
  if (!response.ok) {
    status.textContent = "Nie udało się utworzyć dokumentu.";
    return;
  }
  const created: { id: string } = await response.json();
  location.search = `?doc=${created.id}`;
});

if (documentId) {
  connect(documentId);
} else {
  status.textContent = "Utwórz nowy dokument albo otwórz link otrzymany od kogoś.";
}

function connect(documentId: string): void {
  status.textContent = "Łączenie…";
  const scheme = location.protocol === "https:" ? "wss" : "ws";
  const socket = new WebSocket(`${scheme}://${location.host}/ws/documents/${documentId}`);

  // Oba powstają dopiero po wiadomości "init", bo dopiero wtedy znamy swoje siteId.
  let doc: RgaDocument | null = null;
  let view: EditorView | null = null;

  const send = (op: Operation) => {
    const message: ClientMessage = { type: "op", op };
    socket.send(JSON.stringify(message));
  };

  socket.addEventListener("message", (event) => {
    const message: ServerMessage = JSON.parse(event.data);
    switch (message.type) {
      case "init": {
        const created = new RgaDocument(message.siteId);
        message.operations.forEach((op) => created.applyRemote(op));
        doc = created;
        view = createEditor(editorElement, created.getText(), (changes) =>
            applyLocalChanges(created, changes, send),
        );
        status.textContent = "Połączono. Wyślij ten link drugiej osobie, żeby pisać razem.";
        break;
      }
      case "op": {
        if (doc === null || view === null) return;
        doc.applyRemote(message.op);
        showRemoteText(view, doc.getText());
        break;
      }
    }
  });

  socket.addEventListener("close", (event) => {
    status.textContent = `Rozłączono (kod ${event.code}). Odśwież stronę, żeby połączyć się ponownie.`;
    if (view !== null) makeReadOnly(view);
  });
}