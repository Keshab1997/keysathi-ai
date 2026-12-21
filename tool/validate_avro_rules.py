#!/usr/bin/env python3
"""Validate the licensed Avro rule asset against its upstream test corpus."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RULES = json.loads((ROOT / "android/app/src/main/assets/avro_rules.json").read_text())
CASES = json.loads((ROOT / "test/data/avro_reference_cases.json").read_text())


def parse(text: str) -> str:
    case_sensitive = RULES["casesensitive"]
    fixed = "".join(c if c.lower() in case_sensitive else c.lower() for c in text)
    output: list[str] = []
    cursor = 0

    def is_vowel(char: str) -> bool:
        return char.lower() in RULES["vowel"]

    def is_consonant(char: str) -> bool:
        return char.lower() in RULES["consonant"]

    while cursor < len(fixed):
        found = False
        for pattern in RULES["patterns"]:
            start = cursor
            end = start + len(pattern["find"])
            if end > len(fixed) or fixed[start:end] != pattern["find"]:
                continue
            for rule in pattern.get("rules", []):
                passes = True
                for match in rule["matches"]:
                    suffix = match["type"] == "suffix"
                    at = end if suffix else start - 1
                    scope = match["scope"]
                    negative = match.get("negative", False)
                    if scope.startswith("!"):
                        scope, negative = scope[1:], True
                    value = match.get("value", "")
                    if scope == "punctuation":
                        positive = at < 0 or at >= len(fixed) or not (
                            is_vowel(fixed[at]) or is_consonant(fixed[at])
                        )
                    elif scope == "vowel":
                        positive = 0 <= at < len(fixed) and is_vowel(fixed[at])
                    elif scope == "consonant":
                        positive = 0 <= at < len(fixed) and is_consonant(fixed[at])
                    elif scope == "exact":
                        left = end if suffix else start - len(value)
                        right = end + len(value) if suffix else start
                        positive = left >= 0 and right < len(fixed) and fixed[left:right] == value
                    else:
                        positive = False
                    if positive == negative:
                        passes = False
                        break
                if passes:
                    output.append(rule["replace"])
                    cursor = end - 1
                    found = True
                    break
            if not found:
                output.append(pattern["replace"])
                cursor = end - 1
                found = True
            break
        if not found:
            output.append(fixed[cursor])
        cursor += 1
    return "".join(output)


def main() -> int:
    mismatches = [(source, expected, parse(source)) for source, expected in CASES if parse(source) != expected]
    if mismatches:
        for source, expected, actual in mismatches[:20]:
            print(f"{source!r}: expected {expected!r}, got {actual!r}")
        print(f"Avro conformance failed: {len(mismatches)}/{len(CASES)} cases")
        return 1
    print(f"Avro rule asset: {len(CASES)} upstream vectors passed")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
