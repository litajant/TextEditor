import { describe, expect, it } from "vitest";
import { RgaDocument } from "./rga";
import { compareIds, ROOT, type CharId, type Operation } from "./types";

const id = (counter: number, siteId: string): CharId => ({ counter, siteId });

const insert = (counter: number, siteId: string, after: CharId, value: string): Operation => ({
  kind: "insert",
  id: id(counter, siteId),
  after,
  value,
});

function docWithAB(): RgaDocument {
  const doc = new RgaDocument("X");
  doc.applyRemote(insert(1, "Ola", ROOT, "A"));
  doc.applyRemote(insert(2, "Ola", id(1, "Ola"), "B"));
  return doc;
}

describe("compareIds", () => {
  it("higher counter is greater", () => {
    expect(compareIds(id(5, "A"), id(3, "B"))).toBeGreaterThan(0);
    expect(compareIds(id(3, "B"), id(5, "A"))).toBeLessThan(0);
  });

  it("same counter is compared by siteId", () => {
    expect(compareIds(id(3, "Ola"), id(3, "Jan"))).toBeGreaterThan(0);
    expect(compareIds(id(3, "Jan"), id(3, "Ola"))).toBeLessThan(0);
  });

  it("identical ids are equal", () => {
    expect(compareIds(id(3, "A"), id(3, "A"))).toBe(0);
  });
});

describe("remote inserts", () => {
  it("empty document has empty text", () => {
    expect(new RgaDocument("X").getText()).toBe("");
  });

  it("concurrent inserts converge regardless of order", () => {
    const a = id(1, "Ola");
    const x = insert(3, "Ola", a, "X");
    const y = insert(3, "Jan", a, "Y");

    const replica1 = docWithAB();
    replica1.applyRemote(x);
    replica1.applyRemote(y);

    const replica2 = docWithAB();
    replica2.applyRemote(y);
    replica2.applyRemote(x);

    expect(replica1.getText()).toBe("AXYB");
    expect(replica2.getText()).toBe("AXYB");
  });

  it("concurrent insert skips descendants of newer sibling", () => {
    const a = id(1, "Ola");
    const x = insert(3, "Ola", a, "X");
    const z = insert(4, "Ola", id(3, "Ola"), "Z");
    const y = insert(3, "Jan", a, "Y");

    const replica1 = docWithAB();
    [x, z, y].forEach((op) => replica1.applyRemote(op));

    const replica2 = docWithAB();
    [y, x, z].forEach((op) => replica2.applyRemote(op));

    expect(replica1.getText()).toBe("AXZYB");
    expect(replica2.getText()).toBe("AXZYB");
  });

  it("duplicate insert is ignored", () => {
    const doc = new RgaDocument("X");
    const h = insert(1, "A", ROOT, "H");
    const i = insert(2, "A", id(1, "A"), "i");
    [h, i, h, i].forEach((op) => doc.applyRemote(op));
    expect(doc.getText()).toBe("Hi");
  });

  it("ids are compared by value, not by reference", () => {
    const doc = new RgaDocument("X");
    doc.applyRemote(insert(1, "A", ROOT, "H"));
    // Rodzic to NOWY obiekt z tymi samymi wartościami, tak jak po przyjściu z sieci.
    doc.applyRemote(insert(2, "A", { counter: 1, siteId: "A" }, "i"));
    expect(doc.getText()).toBe("Hi");
  });
});

describe("local operations", () => {
  it("local inserts build text", () => {
    const doc = new RgaDocument("A");
    doc.insertLocal(0, "a");
    doc.insertLocal(1, "c");
    doc.insertLocal(1, "b");
    expect(doc.getText()).toBe("abc");
  });

  it("visible index skips deleted characters", () => {
    const doc = new RgaDocument("A");
    doc.insertLocal(0, "a");
    doc.insertLocal(1, "b");
    doc.insertLocal(2, "c");
    doc.deleteLocal(1);
    doc.insertLocal(1, "X");
    doc.deleteLocal(2);
    expect(doc.getText()).toBe("aX");
  });

  it("concurrent local edits converge", () => {
    const ola = new RgaDocument("Ola");
    const jan = new RgaDocument("Jan");
    jan.applyRemote(ola.insertLocal(0, "H"));

    const fromOla = ola.insertLocal(1, "a");
    const fromJan = jan.insertLocal(1, "o");
    ola.applyRemote(fromJan);
    jan.applyRemote(fromOla);

    expect(ola.getText()).toBe("Hao");
    expect(jan.getText()).toBe("Hao");
  });

  it("remote insert after deleted character still works", () => {
    const ola = new RgaDocument("Ola");
    const jan = new RgaDocument("Jan");
    const a = ola.insertLocal(0, "a");
    const b = ola.insertLocal(1, "b");
    jan.applyRemote(a);
    jan.applyRemote(b);

    const deleteB = ola.deleteLocal(1);
    const x = jan.insertLocal(2, "x");
    ola.applyRemote(x);
    jan.applyRemote(deleteB);

    expect(ola.getText()).toBe("ax");
    expect(jan.getText()).toBe("ax");
  });

  it("clock advances past remote counters", () => {
    const doc = new RgaDocument("A");
    doc.applyRemote(insert(10, "B", ROOT, "x"));
    expect(doc.insertLocal(1, "y").id.counter).toBe(11);
  });

  it("invalid index throws", () => {
    const doc = new RgaDocument("A");
    expect(() => doc.insertLocal(1, "x")).toThrow();
    expect(() => doc.deleteLocal(0)).toThrow();
  });
});

describe("causality", () => {
  it("chain of waiting operations resolves at once", () => {
    const ola = new RgaDocument("Ola");
    const jan = new RgaDocument("Jan");
    const ops = [0, 1, 2, 3].map((i) => ola.insertLocal(i, "abcd"[i]));

    [...ops].reverse().forEach((op) => jan.applyRemote(op));

    expect(jan.getText()).toBe("abcd");
    expect(jan.pendingCount()).toBe(0);
  });

  it("delete waits until its target arrives", () => {
    const ola = new RgaDocument("Ola");
    const jan = new RgaDocument("Jan");
    const a = ola.insertLocal(0, "a");
    const b = ola.insertLocal(1, "b");
    const deleteB = ola.deleteLocal(1);

    jan.applyRemote(deleteB);
    jan.applyRemote(a);
    expect(jan.getText()).toBe("a");
    expect(jan.pendingCount()).toBe(1);

    jan.applyRemote(b);
    expect(jan.getText()).toBe("a");
    expect(jan.pendingCount()).toBe(0);
  });
});

// Prosty generator liczb losowych z ziarnem. Math.random() nie da się ustawić,
// a bez ziarna błędu w losowym teście nie da się powtórzyć.
function seededRandom(seed: number): () => number {
  let a = seed;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const randomInt = (random: () => number, bound: number) => Math.floor(random() * bound);

function shuffled<T>(items: T[], random: () => number): T[] {
  const copy = [...items];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = randomInt(random, i + 1);
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

describe("convergence", () => {
  it("all replicas converge for any delivery order (500 seeds)", () => {
    for (let seed = 1; seed <= 500; seed++) {
      const random = seededRandom(seed);
      const replicas = [new RgaDocument("A"), new RgaDocument("B"), new RgaDocument("C")];
      const allOps: Operation[] = [];

      for (let step = 0; step < 80; step++) {
        const doc = replicas[randomInt(random, replicas.length)];
        const length = doc.getText().length;
        if (length > 0 && randomInt(random, 4) === 0) {
          allOps.push(doc.deleteLocal(randomInt(random, length)));
        } else {
          const char = String.fromCharCode(97 + randomInt(random, 26));
          allOps.push(doc.insertLocal(randomInt(random, length + 1), char));
        }
        if (randomInt(random, 5) === 0) {
          const other = replicas[randomInt(random, replicas.length)];
          allOps.forEach((op) => other.applyRemote(op));
        }
      }

      const everyone = [...replicas, new RgaDocument("Z")];
      everyone.forEach((doc) => shuffled(allOps, random).forEach((op) => doc.applyRemote(op)));

      const expected = replicas[0].getText();
      for (const doc of everyone) {
        expect(doc.getText(), `seed = ${seed}`).toBe(expected);
        expect(doc.pendingCount(), `seed = ${seed}`).toBe(0);
      }
    }
  });
});