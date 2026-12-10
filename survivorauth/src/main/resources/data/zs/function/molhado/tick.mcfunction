# Molhado (0 a 100): na água ou na chuva sobe 20 por segundo; fora disso seca 1 por segundo.
# Molhado esfria mais rápido (+2 de frio por segundo, veja zs:frio/tick). Efeito de poção 'Molhado' = luck renomeado.
execute if predicate zs:molhando run scoreboard players add @s zs_molhado 20
execute unless predicate zs:molhando run scoreboard players remove @s zs_molhado 1
execute if score @s zs_molhado matches 101.. run scoreboard players set @s zs_molhado 100
execute if score @s zs_molhado matches ..-1 run scoreboard players set @s zs_molhado 0
execute if score @s zs_molhado matches 1.. run effect give @s minecraft:luck infinite 0 true
execute if score @s zs_molhado matches 0 run effect clear @s minecraft:luck
