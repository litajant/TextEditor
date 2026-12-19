import type { RgaDocument } from "./crdt/rga";
import type {Operation} from "./crdt/types";

export type LocalChange = { from: number; deleteCount: number; insert: string };

export function applyLocalChanges(
    doc: RgaDocument,
    changes: LocalChange[],
    send: (op: Operation) => void,
): void {
    for (const { from, deleteCount, insert } of changes) {

        for (let i = 0; i < deleteCount; i++) {
            const op = doc.deleteLocal(from);
            send(op);
        }

        for (let i = 0; i < insert.length; i++) {
            const op = doc.insertLocal(from + i, insert[i]);
            send(op);
        }
    }

}