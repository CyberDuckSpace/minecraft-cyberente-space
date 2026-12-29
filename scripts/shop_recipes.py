#!/usr/bin/env python3
"""Writes src/test/resources/shop-recipes.txt: every recipe of Minecraft that can end in something Vega buys.

Villagers who give emeralds count, too, but not what they sell for emeralds: that alone makes endless emeralds in Minecraft
(emerald, logs, boats, emeralds), whatever the shop does. The limit of a day is for that.

EconomyTest checks with it that nobody makes money by buying, crafting, trading and selling.
Usage: python3 scripts/shop_recipes.py <mojang_<version>.jar>   (in run/cache of a Paper server)
Run it again for a new version of Minecraft and when shop.json buys something new.
"""

import io
import json
import math
import sys
import zipfile
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHOP = ROOT / "src/main/resources/storage/shop.json"
OUTPUT = ROOT / "src/test/resources/shop-recipes.txt"
DATA = "data/minecraft/"
OWN_ITEMS = {"moon_crystal", "mars_ore", "glow_resin"}
SINGLE_INPUT = {"smelting", "blasting", "smoking", "campfire_cooking", "stonecutting"}
# A cured villager: 20 * 5 for the cure, 25 for the gossip about it
BEST_REPUTATION = 125


def plain(name):
    return name.removeprefix("minecraft:")


def open_server(path):
    outer = zipfile.ZipFile(path)
    inner = [name for name in outer.namelist() if name.startswith("META-INF/versions/") and name.endswith(".jar")]
    return zipfile.ZipFile(io.BytesIO(outer.read(inner[0]))) if inner else outer


class Data:
    def __init__(self, jar):
        self.jar = jar

    def all(self, folder):
        prefix = DATA + folder + "/"
        for name in sorted(self.jar.namelist()):
            if name.startswith(prefix) and name.endswith(".json"):
                yield json.loads(self.jar.read(name))

    def tag(self, name):
        items = set()
        for value in json.loads(self.jar.read(f"{DATA}tags/item/{name}.json"))["values"]:
            items |= self.choice(value["id"] if isinstance(value, dict) else value)
        return items

    def choice(self, value):
        if isinstance(value, list):
            return set().union(*map(self.choice, value))
        return self.tag(plain(value[1:])) if value.startswith("#") else {plain(value)}

    def recipes(self):
        for recipe in self.all("recipe"):
            kind = plain(recipe["type"])
            if kind == "crafting_shaped":
                parts = [recipe["key"][char] for row in recipe["pattern"] for char in row if char != " "]
            elif kind == "crafting_shapeless":
                parts = recipe["ingredients"]
            elif kind in SINGLE_INPUT:
                parts = [recipe["ingredient"]]
            elif kind == "smithing_transform":
                parts = [recipe[key] for key in ("template", "base", "addition")]
            else:
                continue  # dyes, trims, copies: the same item again
            result = recipe["result"]
            yield plain(result["id"]), result.get("count", 1), [self.choice(part) for part in parts]

    def trades(self):
        for trade in self.all("villager_trade"):
            if plain(trade["gives"]["id"]) != "emerald":
                continue
            discount = math.floor(BEST_REPUTATION * trade.get("reputation_discount", 0))
            parts = []
            for key in ("wants", "additional_wants"):
                if key not in trade:
                    continue
                count = lowest(trade[key].get("count", 1))
                if key == "wants":
                    count = max(1, count - discount)
                parts += [{plain(trade[key]["id"])}] * count
            yield "emerald", highest(trade["gives"].get("count", 1)), parts


def lowest(count):
    return int(count.get("min", count.get("value", 1))) if isinstance(count, dict) else int(count)


def highest(count):
    return int(count.get("max", count.get("value", 1))) if isinstance(count, dict) else int(count)


def main():
    groups = json.loads(SHOP.read_text(encoding="utf-8"))["purchases"]["groups"]
    bought = sorted({plain(offer["item"]) for group in groups for offer in group["items"]} - OWN_ITEMS)
    data = Data(open_server(sys.argv[1]))
    everything = [*data.recipes(), *data.trades()]
    needed, before = set(bought), 0
    while len(needed) > before:
        before = len(needed)
        for result, _, parts in everything:
            if result in needed:
                needed = needed.union(*parts)
    lines = set()
    for result, amount, parts in everything:
        if result in needed:
            counted = sorted(Counter("|".join(sorted(part)) for part in parts).items())
            lines.add(f"{result} {amount} = " + " + ".join(f"{count} {part}" for part, count in counted))
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    header = ["# From scripts/shop_recipes.py, do not edit", "bought: " + " ".join(bought)]
    OUTPUT.write_text("\n".join(header + sorted(lines)) + "\n", encoding="utf-8")


main()
