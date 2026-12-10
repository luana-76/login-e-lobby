# Calor: no deserto, na savana e nas badlands, de dia, o calor sobe 2 por segundo. Fora disso, cai 3 por segundo.
# Mesma escala do frio (0 a 300). O medidor de temperatura mostra o maior dos dois (azul = frio, vermelho = calor).
scoreboard players set @s zs_tmp 0
execute if dimension minecraft:overworld store result score #hora zs_tmp run time query daytime
execute if dimension minecraft:overworld if biome ~ ~ ~ #zs:quente unless score #hora zs_tmp matches 13000..23000 run scoreboard players set @s zs_tmp 2
execute if score @s zs_tmp matches 1.. run scoreboard players operation @s zs_quente += @s zs_tmp
execute if score @s zs_tmp matches ..0 run scoreboard players remove @s zs_quente 3
execute if score @s zs_quente matches ..-1 run scoreboard players set @s zs_quente 0
execute if score @s zs_quente matches 301.. run scoreboard players set @s zs_quente 300
# efeitos (iguais aos do frio)
execute if score @s zs_quente matches 150.. run effect give @s minecraft:slowness 3 0 true
execute if score @s zs_quente matches 240.. run effect give @s minecraft:weakness 3 0 true
execute if score @s zs_quente matches 300 run damage @s 1 minecraft:on_fire
execute if score @s zs_quente matches 300 unless entity @s[tag=zs_insolado] run function zs:quente/aviso
execute if score @s zs_quente matches ..299 run tag @s remove zs_insolado
