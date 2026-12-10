# Quem morreu volta sem nada (itens ficam no corpo, que vira zumbi) em um ponto aleatório da costa.
tag @s remove zs_renasc
scoreboard players set @s zs_resp 0
effect clear @s
execute if entity @e[type=minecraft:marker,tag=zs_spawn] run function zs:renascer/ponto
execute unless entity @e[type=minecraft:marker,tag=zs_spawn] run function zs:renascer/costa
tellraw @s [{"text":"\uE008","font":"zs:icones","color":"gray"},{"text":" "},{"text":"Novo sobrevivente. Você acordou na costa.","color":"gray"}]
