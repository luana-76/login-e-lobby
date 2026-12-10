# Por segundo, por último na ordem de zs:segundo: enquanto a morfina vale, tira lentidão e fraqueza.
execute if score @s zs_morf matches 1.. run effect clear @s minecraft:slowness
execute if score @s zs_morf matches 1.. run effect clear @s minecraft:weakness
execute if score @s zs_morf matches 1.. run scoreboard players remove @s zs_morf 1
# acabou: a dor volta (perna ainda ferida = lentidão de novo)
execute if score @s zs_morf matches 0 if score @s zs_perna matches 1.. run effect give @s minecraft:slowness 20 1 true
execute if score @s zs_morf matches 0 run scoreboard players set @s zs_morf -1
