import type { Operation } from "./crdt/types";

export type ServerMessage =
    | { type: "init"; siteId: string; operations: Operation[] }
    | { type: "op"; op: Operation };

export type ClientMessage = { type: "op"; op: Operation };