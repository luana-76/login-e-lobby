# Intoxicação: fome, fraqueza e sede mais rápida por 120 s.
execute if score @s zs_doenca matches 1.. run effect give @s minecraft:hunger 3 1 true
execute if score @s zs_doenca matches 1.. run effect give @s minecraft:weakness 3 0 true
execute if score @s zs_doenca matches 1.. run scoreboard players add @s zs_sedet 2
execute if score @s zs_doenca matches 1.. run scoreboard players remove @s zs_doenca 1
execute if score @s zs_doenca matches 0 run function zs:doenca/curar
