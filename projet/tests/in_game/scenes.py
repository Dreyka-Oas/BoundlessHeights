"""What client.py builds at four heights, and what must be left of it."""


BUILD = [
    "gamerule sendCommandFeedback true", "gamemode spectator @s",
    "tp @s 8 1006 -6 0 40",
    "fill 0 1000 0 16 1000 16 minecraft:stone", "setblock 8 1001 8 minecraft:torch",
    "setblock 4 1001 4 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:7,Count:7b}]}",
    "setblock 12 1001 4 minecraft:emerald_block", "setblock 12 1001 12 minecraft:water",
    "fill 4 1004 10 10 1004 14 minecraft:oak_planks",
]
DEEP = ["tp @s 8 -296 -3 0 25", "fill 0 -300 -6 16 -290 10 minecraft:air", "setblock 8 -299 4 minecraft:glowstone",
        "setblock 5 -299 4 minecraft:gold_block"]
SEAM = ["tp @s 8 326 -10 0 35", "fill 0 316 0 6 316 12 minecraft:bricks", "fill 8 322 0 14 322 12 minecraft:gold_block",
        "fill 16 310 6 16 332 6 minecraft:glass"]
FAR = ["tp @s 8 60006 -6 0 40", "fill 0 60000 0 16 60000 16 minecraft:quartz_block", "setblock 8 60001 8 minecraft:lantern"]
AGAIN = {
    "high": "tp @s 8 1006 -6 0 40", "deep": "tp @s 8 -296 -3 0 25",
    "seam": "tp @s 8 326 -10 0 35", "far": "tp @s 8 60006 -6 0 40",
}
CHECKS = {
    "high": ["if block 4 1001 4 minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\"}]}", "if block 12 1001 4 minecraft:emerald_block",
             "if block 8 1000 8 minecraft:stone"],
    "deep": ["if block 5 -299 4 minecraft:gold_block", "unless block 20 -280 20 minecraft:bedrock"],
    "seam": ["if block 10 322 5 minecraft:gold_block", "if block 3 316 3 minecraft:bricks"],
    "far": ["if block 3 60000 3 minecraft:quartz_block"],
}
