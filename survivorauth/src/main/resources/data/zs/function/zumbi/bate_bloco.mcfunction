# Bloco fraco: leva 15 batidas (15 s) para quebrar.
scoreboard players add @s zs_quebra 1
scoreboard players set #bateu zs_tmp 1
playsound minecraft:block.wood.hit hostile @a ~ ~ ~ 1 0.8
execute if score @s zs_quebra matches 15.. run function zs:zumbi/quebrou
