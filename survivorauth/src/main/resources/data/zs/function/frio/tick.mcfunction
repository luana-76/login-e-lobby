# Frio (escala 0 a 300 = 0 a 100% no HUD). Exposição calculada em QUARTOS de ponto por segundo (4 = +1 ponto/s),
# assim o frio sobe devagar e proporcional à situação:
#   noite no overworld .......... +1  (0,25/s)
#   bioma frio (neve/montanha) .. +2  (0,5/s); de noite +1 a mais (total 3 = 0,75/s)
#   molhado ..................... +1 (até 49%) ou +2 (50%+)
# Proteção (também em quartos): cada peça de couro -1, tocha na mão -8 (cada uma).
# Se a exposição líquida for > 0 o frio sobe; senão o corpo esquenta (-2/s, ou -4/s com tocha).
# Ao chegar em 100% leva 1 de dano (meio coração) a cada 3 segundos, em vez de todo segundo.
scoreboard players set @s zs_tmp 0
execute if dimension minecraft:overworld store result score #hora zs_tmp run time query daytime
execute if dimension minecraft:overworld if score #hora zs_tmp matches 13000..23000 run scoreboard players add @s zs_tmp 1
execute if dimension minecraft:overworld if biome ~ ~ ~ #zs:frio run scoreboard players add @s zs_tmp 2
execute if dimension minecraft:overworld if score #hora zs_tmp matches 13000..23000 if biome ~ ~ ~ #zs:frio run scoreboard players add @s zs_tmp 1
execute if score @s zs_molhado matches 1..49 run scoreboard players add @s zs_tmp 1
execute if score @s zs_molhado matches 50.. run scoreboard players add @s zs_tmp 2
# proteção: roupas de couro e tocha na mão
scoreboard players set @s zs_calor 0
execute if data entity @s Inventory[{Slot:103b,id:"minecraft:leather_helmet"}] run scoreboard players add @s zs_calor 1
execute if data entity @s Inventory[{Slot:102b,id:"minecraft:leather_chestplate"}] run scoreboard players add @s zs_calor 1
execute if data entity @s Inventory[{Slot:101b,id:"minecraft:leather_leggings"}] run scoreboard players add @s zs_calor 1
execute if data entity @s Inventory[{Slot:100b,id:"minecraft:leather_boots"}] run scoreboard players add @s zs_calor 1
execute if data entity @s SelectedItem{id:"minecraft:torch"} run scoreboard players add @s zs_calor 8
execute if data entity @s Inventory[{Slot:-106b,id:"minecraft:torch"}] run scoreboard players add @s zs_calor 8
scoreboard players operation @s zs_tmp -= @s zs_calor
scoreboard players add @s zs_fq 0
scoreboard players add @s zs_fd 0
# esquenta (estas linhas vêm ANTES de subir, porque zs:frio/subir mexe em zs_tmp)
execute if score @s zs_tmp matches ..0 run scoreboard players set @s zs_fq 0
execute if score @s zs_tmp matches ..0 run scoreboard players remove @s zs_frio 2
execute if score @s zs_tmp matches ..0 if score @s zs_calor matches 8.. run scoreboard players remove @s zs_frio 2
# esfria
execute if score @s zs_tmp matches 1.. run function zs:frio/subir
execute if score @s zs_frio matches ..-1 run scoreboard players set @s zs_frio 0
execute if score @s zs_frio matches 301.. run scoreboard players set @s zs_frio 300
# efeitos
execute if score @s zs_frio matches 150.. run effect give @s minecraft:slowness 3 0 true
execute if score @s zs_frio matches 240.. run effect give @s minecraft:weakness 3 0 true
execute if score @s zs_frio matches 300 run scoreboard players add @s zs_fd 1
execute if score @s zs_frio matches 300 if score @s zs_fd matches 3.. run damage @s 1 minecraft:freeze
execute if score @s zs_frio matches 300 if score @s zs_fd matches 3.. run scoreboard players set @s zs_fd 0
execute if score @s zs_frio matches 300 unless entity @s[tag=zs_gelo] run function zs:frio/aviso
execute if score @s zs_frio matches ..299 run scoreboard players set @s zs_fd 0
execute if score @s zs_frio matches ..299 run tag @s remove zs_gelo
