import { describe, expect, it } from "vitest";
import { diffText, type TextChange } from "./textDiff";

function apply(text: string, change: TextChange | null): string {
    if (change === null) return text;
    return text.slice(0, change.from) + change.insert + text.slice(change.to);
}

describe("diffText", () => {
    it("returns null when nothing changed", () => {
        expect(diffText("abc", "abc")).toBeNull();
    });

    it("finds an insertion in the middle", () => {
        expect(diffText("abc", "abXc")).toEqual({ from: 2, to: 2, insert: "X" });
    });

    it("finds a deletion", () => {
        expect(diffText("abcd", "ad")).toEqual({ from: 1, to: 3, insert: "" });
    });

    it("finds a replacement", () => {
        expect(diffText("hello", "help")).toEqual({ from: 3, to: 5, insert: "p" });
    });

    it("handles empty text", () => {
        expect(diffText("", "abc")).toEqual({ from: 0, to: 0, insert: "abc" });
        expect(diffText("abc", "")).toEqual({ from: 0, to: 3, insert: "" });
    });

    it("applying the change always gives the new text", () => {
        const samples = ["", "a", "aa", "abc", "aaa", "abab", "hello world", "xyz"];
        for (const oldText of samples) {
            for (const newText of samples) {
                expect(apply(oldText, diffText(oldText, newText)), `${oldText} -> ${newText}`).toBe(newText);
            }
        }
    });
});