scoreboard players add @s zs_sedet 1
execute if biome ~ ~ ~ #zs:quente run scoreboard players add @s zs_sedet 1
execute if score @s zs_sedet matches 12.. run function zs:sede/baixar
execute if score @s zs_sede matches ..30 run effect give @s minecraft:slowness 3 0 true
execute if score @s zs_sede matches ..15 run effect give @s minecraft:weakness 3 0 true
execute if score @s zs_sede matches 0 run damage @s 1 minecraft:starve
execute if score @s zs_sede matches 0 unless entity @s[tag=zs_seco] run function zs:sede/aviso
execute if score @s zs_sede matches 1.. run tag @s remove zs_seco
