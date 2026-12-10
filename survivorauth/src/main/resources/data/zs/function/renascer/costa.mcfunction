# Sem marcadores: sorteia lugares até cair numa praia (até 12 tentativas, depois fica onde caiu).
execute unless dimension minecraft:overworld run return 0
scoreboard players add @s zs_resp 1
spreadplayers 0 0 0 3000 false @s
execute at @s if biome ~ ~ ~ #minecraft:is_beach run return 1
execute if score @s zs_resp matches ..11 run function zs:renascer/costa
