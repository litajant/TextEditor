import { describe, expect, it } from "vitest";
import { RgaDocument } from "./crdt/rga";
import type { Operation } from "./crdt/types";
import { applyLocalChanges } from "./localChanges";

function setup() {
    const doc = new RgaDocument("A");
    const sent: Operation[] = [];
    const send = (op: Operation) => sent.push(op);
    return { doc, sent, send };
}

describe("applyLocalChanges", () => {
    it("typing text sends one operation per character", () => {
        const { doc, sent, send } = setup();
        applyLocalChanges(doc, [{ from: 0, deleteCount: 0, insert: "hello" }], send);
        expect(doc.getText()).toBe("hello");
        expect(sent).toHaveLength(5);
    });

    it("replacing a selection deletes and then inserts", () => {
        const { doc, send } = setup();
        applyLocalChanges(doc, [{ from: 0, deleteCount: 0, insert: "hello" }], send);
        applyLocalChanges(doc, [{ from: 1, deleteCount: 3, insert: "EY" }], send);
        expect(doc.getText()).toBe("hEYo");
    });

    it("several changes from one transaction, last one first", () => {
        const { doc, send } = setup();
        applyLocalChanges(doc, [{ from: 0, deleteCount: 0, insert: "abcdef" }], send);
        applyLocalChanges(
            doc,
            [
                { from: 4, deleteCount: 1, insert: "X" },
                { from: 1, deleteCount: 1, insert: "Y" },
            ],
            send,
        );
        expect(doc.getText()).toBe("aYcdXf");
    });

    it("sent operations rebuild the same text on another replica", () => {
        const { doc, sent, send } = setup();
        applyLocalChanges(doc, [{ from: 0, deleteCount: 0, insert: "hello world" }], send);
        applyLocalChanges(doc, [{ from: 5, deleteCount: 6, insert: "!" }], send);

        const other = new RgaDocument("B");
        sent.forEach((op) => other.applyRemote(op));
        expect(other.getText()).toBe("hello!");
    });
});