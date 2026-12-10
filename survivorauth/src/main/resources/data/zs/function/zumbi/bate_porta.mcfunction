# Porta: leva 8 batidas (8 s) para quebrar.
scoreboard players add @s zs_quebra 1
scoreboard players set #bateu zs_tmp 1
playsound minecraft:entity.zombie.attack_wooden_door hostile @a ~ ~ ~ 1 1
execute if score @s zs_quebra matches 8.. run function zs:zumbi/quebrou
