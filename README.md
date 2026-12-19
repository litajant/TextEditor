# TextEditor

![CI](https://github.com/litajant/TextEditor/actions/workflows/ci.yml/badge.svg)

Collaborative text editor in the browser. Open the same link in two windows and you both edit one document live.

Synchronization uses my own implementation of RGA, a CRDT for text, written twice: in Java for the server and in TypeScript for the browser.

## How it works

Each character gets an ID made of a Lamport clock and the author's site ID. Edits travel as operations like "insert `x` with ID (5, ola) after (2, jan)" or "delete (5, ola)", so they don't depend on positions that shift while others type.

If two people insert after the same character at once, every replica puts the one with the higher ID first. Deleted characters stay as tombstones because someone may be inserting next to them. Operations that arrive before their parent wait in a buffer, and duplicates are ignored.

The server keeps the history for people who join later, forwards operations to everyone else in the room and rejects inserts that use another user's ID.

## Stack

Java 21, Spring Boot 4 (WebSocket), TypeScript, Vite, CodeMirror 6, JUnit, Vitest, Gradle, GitHub Actions.

```
core/        RGA in plain Java, no dependencies
server/      Spring Boot: rooms, history, WebSocket, JSON
web-client/  RGA in TypeScript + CodeMirror editor
```

## Run

Needs JDK 21 and Node.js.

```bash
./gradlew :server:bootRun
```

```bash
cd web-client
npm install
npm run dev
```

Open http://localhost:5173, click "New document" and open the link in a second window.

## Tests

```bash
./gradlew test
cd web-client && npm test
```

Both languages run the same randomized test: three replicas make random edits, sync now and then, and finally get every operation in shuffled order. All of them must end with the same text. 500 scenarios, fixed seeds, so a failure can be replayed.

## Limitations

- Documents live in memory and are lost on server restart.
- A dropped connection isn't restored; you have to refresh.
- After a refresh you start a new session, so undo history is gone.
- Every character is a separate message, and document operations are O(n).