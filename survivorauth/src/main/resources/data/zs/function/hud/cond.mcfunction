# HUD canto superior direito: sangramento, osso quebrado e infecção (barra de chefe invisível, uma por jogador).
# Só aparece o que está ativo; os ícones ficam colados na direita. Largura da tela: /trigger zs_larg set N (mesmo valor do HUD de baixo).
execute store result storage zs:hud mac.id int 1 run data get entity @s UUID[0]
execute unless entity @s[tag=zs_cond] run function zs:hud/cond_criar with storage zs:hud mac
data modify storage zs:hud bl set value ""
data modify storage zs:hud fr set value ""
data modify storage zs:hud v1 set value ""
data modify storage zs:hud v2 set value ""
scoreboard players set #k zs_tmp 0
execute if score @s zs_sangue matches 1.. run data modify storage zs:hud bl set value ""
execute if score @s zs_sangue matches 1.. run scoreboard players add #k zs_tmp 1
execute if score @s zs_perna matches 1.. run data modify storage zs:hud fr set value ""
execute if score @s zs_perna matches 1.. run scoreboard players add #k zs_tmp 1
execute if score @s zs_infec matches 1..179 run data modify storage zs:hud v1 set value ""
execute if score @s zs_infec matches 180.. run data modify storage zs:hud v2 set value ""
execute if score @s zs_infec matches 1.. run scoreboard players add #k zs_tmp 1
data modify storage zs:hud lead set value ""
execute if score #k zs_tmp matches 1 run data modify storage zs:hud lead set value ""
execute if score #k zs_tmp matches 2 run data modify storage zs:hud lead set value ""
execute if score #k zs_tmp matches 3 run data modify storage zs:hud lead set value ""
execute if score #k zs_tmp matches 4 run data modify storage zs:hud lead set value ""
# --- posição: canto direito. Espaços à esquerda empurram a fileira (centralizada) até a borda ---
execute unless score @s zs_lw matches 0.. run scoreboard players set @s zs_lw 0
scoreboard players operation #n zs_tmp = @s zs_lw
execute if score #n zs_tmp matches ..0 run scoreboard players set #n zs_tmp 427
execute if score #n zs_tmp matches ..38 run scoreboard players set #n zs_tmp 38
execute if score #n zs_tmp matches 1090.. run scoreboard players set #n zs_tmp 1090
scoreboard players remove #n zs_tmp 38
scoreboard players operation #n zs_tmp /= #4 zs_tmp
data modify storage zs:hud t7 set value ""
data modify storage zs:hud t6 set value ""
data modify storage zs:hud t5 set value ""
data modify storage zs:hud t4 set value ""
data modify storage zs:hud t3 set value ""
data modify storage zs:hud t2 set value ""
data modify storage zs:hud t1 set value ""
data modify storage zs:hud t0 set value ""
execute if score #n zs_tmp matches 128.. run data modify storage zs:hud t7 set value "                                                                                                                                "
execute if score #n zs_tmp matches 128.. run scoreboard players remove #n zs_tmp 128
execute if score #n zs_tmp matches 64.. run data modify storage zs:hud t6 set value "                                                                "
execute if score #n zs_tmp matches 64.. run scoreboard players remove #n zs_tmp 64
execute if score #n zs_tmp matches 32.. run data modify storage zs:hud t5 set value "                                "
execute if score #n zs_tmp matches 32.. run scoreboard players remove #n zs_tmp 32
execute if score #n zs_tmp matches 16.. run data modify storage zs:hud t4 set value "                "
execute if score #n zs_tmp matches 16.. run scoreboard players remove #n zs_tmp 16
execute if score #n zs_tmp matches 8.. run data modify storage zs:hud t3 set value "        "
execute if score #n zs_tmp matches 8.. run scoreboard players remove #n zs_tmp 8
execute if score #n zs_tmp matches 4.. run data modify storage zs:hud t2 set value "    "
execute if score #n zs_tmp matches 4.. run scoreboard players remove #n zs_tmp 4
execute if score #n zs_tmp matches 2.. run data modify storage zs:hud t1 set value "  "
execute if score #n zs_tmp matches 2.. run scoreboard players remove #n zs_tmp 2
execute if score #n zs_tmp matches 1.. run data modify storage zs:hud t0 set value " "
execute if score #n zs_tmp matches 1.. run scoreboard players remove #n zs_tmp 1
function zs:hud/cond_nome with storage zs:hud mac
