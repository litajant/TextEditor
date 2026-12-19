import {
  compareIds, ROOT, sameId,
  type CharId, type DeleteOperation, type InsertOperation, type Operation,
} from "./types";

type Node = { id: CharId; value: string; deleted: boolean };

export class RgaDocument {
  private readonly siteId: string;
  private clock = 0;
  private readonly nodes: Node[] = [{ id: ROOT, value: "", deleted: false }];
  private readonly pending: Operation[] = [];

  constructor(siteId: string) {
    this.siteId = siteId;
  }

  applyRemote(op: Operation): void {
    if (this.canApply(op)) {
      this.apply(op);
      this.applyPending();
    } else {
      this.pending.push(op);
    }
  }

  insertLocal(index: number, value: string): InsertOperation {
    const parent = index === 0 ? ROOT : this.nodes[this.listIndexOfVisible(index - 1)].id;

    const op: InsertOperation = {
      kind: "insert",
      id: { counter: ++this.clock, siteId: this.siteId },
      after: parent,
      value,
    };

    this.applyInsert(op);
    return op;
  }

  deleteLocal(index: number): DeleteOperation {
    const node= this.nodes[this.listIndexOfVisible(index)];

    const op: DeleteOperation = {
      kind: "delete",
      target: node.id
    };

    this.applyDelete(op);
    return op;
  }

  getText(): string {
    let text = "";
    for (let i = 1; i < this.nodes.length; i++) {
      const node = this.nodes[i];
      if (!node.deleted)
        text += node.value;
    }
    return text;
  }

  pendingCount(): number {
    return this.pending.length;
  }

  private apply(op: Operation): void {
    switch (op.kind) {
      case "insert":
        this.applyInsert(op);
        break;
      case "delete":
        this.applyDelete(op);
        break;
    }
  }

  private canApply(op: Operation): boolean {
    switch (op.kind) {
      case "insert":
        return this.contains(op.after);
      case "delete":
        return this.contains(op.target);
    }
  }

  private applyPending(): void {
    let applied: boolean;
    do {
      applied = false;
      const remaining: Operation[] = [];
      for (const op of this.pending) {
        if (this.canApply(op)) {
          this.apply(op);
          applied = true;
        } else {
          remaining.push(op);
        }
      }
      this.pending.splice(0, this.pending.length, ...remaining);
    } while (applied);
  }

  private applyInsert(op: InsertOperation): void {
    if (this.contains(op.id))
      return;

    const parentIndex = this.indexOf(op.after);
    let position = parentIndex + 1;

    while (position < this.nodes.length) {
      const node = this.nodes[position];
      if (compareIds(node.id, op.id) <= 0)
        break;
      position++;
    }

    const newNode: Node = {
      id: op.id,
      value: op.value,
      deleted: false
    };
    this.nodes.splice(position, 0, newNode);

    this.clock = Math.max(this.clock, op.id.counter);
  }

  private applyDelete(op: DeleteOperation): void {
    const toDelete = this.nodes[this.indexOf(op.target)];
    toDelete.deleted = true;
  }

  private findIndex(id: CharId): number {
    return this.nodes.findIndex(n => sameId(n.id, id));
  }

  private indexOf(id: CharId): number {
    const index = this.findIndex(id);
    if (index >= 0)
      return index;
    else
      throw new Error("No such id (${id.counter},${id.siteId})");
  }

  private contains(id: CharId): boolean {
    return this.findIndex(id) >= 0;
  }

  private listIndexOfVisible(visibleIndex: number): number {
    let currentIndex = 0;
    for (let i = 1; i < this.nodes.length; i++) {
      const node = this.nodes[i];
      if (node.deleted)
        continue;
      if (currentIndex === visibleIndex)
        return i;
      currentIndex++;
    }
    throw new Error("No such index ${visibleIndex}");
  }
}