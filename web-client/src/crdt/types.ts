export type CharId = { counter: number; siteId: string };

export const ROOT: CharId = { counter: 0, siteId: "" };

export type InsertOperation = { kind: "insert"; id: CharId; after: CharId; value: string };
export type DeleteOperation = { kind: "delete"; target: CharId };
export type Operation = InsertOperation | DeleteOperation;

export function compareIds(a: CharId, b: CharId): number {
    if (a.counter - b.counter !== 0)
        return a.counter - b.counter;
    if (a.siteId === b.siteId)
        return 0;
    return a.siteId < b.siteId ? -1 : 1;
}

export function sameId(a: CharId, b: CharId): boolean {
    return compareIds(a, b) === 0;
}