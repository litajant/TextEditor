import "./style.css";

const documentId = new URLSearchParams(location.search).get("doc");

const newDocumentButton = document.querySelector<HTMLButtonElement>("#new-document")!;
const status = document.querySelector<HTMLParagraphElement>("#status")!;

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
  status.textContent = `Dokument: ${documentId}`;
  // Krok 4.3: tutaj połączymy się z serwerem i uruchomimy edytor.
} else {
  status.textContent = "Utwórz nowy dokument albo otwórz link otrzymany od kogoś.";
}