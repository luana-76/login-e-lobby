# Tamanho da horda: 4 + 2 por dia do mundo, no máximo 30
scoreboard players operation #n zs_tmp = #dia zs_tmp
scoreboard players operation #n zs_tmp *= #2 zs_tmp
scoreboard players add #n zs_tmp 4
execute if score #n zs_tmp matches 31.. run scoreboard players set #n zs_tmp 30
function zs:zumbi/horda/spawn
# espalha a horda ao redor do jogador (até 32 blocos)
spreadplayers ~ ~ 1 32 false @e[type=#zs:zumbis,tag=zs_hnova]
tag @e[type=#zs:zumbis,tag=zs_hnova] remove zs_hnova
tag @s add zs_em_horda
