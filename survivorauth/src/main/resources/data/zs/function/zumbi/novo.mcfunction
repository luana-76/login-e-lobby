# Executa como o zumbi recém-surgido.
tag @s add zs_z
# ZMB-01: mais forte, mais rápido, mais vida e enxerga de 24 blocos (e ouve quem corre, veja zumbi/ouvir)
attribute @s minecraft:generic.max_health base set 30
data modify entity @s Health set value 30f
attribute @s minecraft:generic.follow_range base set 24
effect give @s minecraft:speed infinite 0 true
effect give @s minecraft:strength infinite 0 true
# a partir do dia 10 ficam ainda piores
execute if score #dia zs_tmp matches 10.. run effect give @s minecraft:speed infinite 1 true
execute if score #dia zs_tmp matches 10.. run effect give @s minecraft:strength infinite 1 true
# ZMB-03: podem quebrar portas
data modify entity @s CanBreakDoors set value 1b
# ZMB-04: não queimam no sol
effect give @s minecraft:fire_resistance infinite 0 true
