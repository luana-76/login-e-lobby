# HUD: limita a sede a 100 e chama zs:hud/telas (fileira de ícones na barra de ação, fonte zs:hud).
# Quem tem a tag zs_simples usa o HUD só de texto (zs:hud_simples).
scoreboard players operation @s zs_tmp = @s zs_frio
scoreboard players operation @s zs_tmp /= #3 zs_tmp
execute if score @s zs_tmp matches 101.. run scoreboard players set @s zs_tmp 100
execute if score @s zs_sede matches 101.. run scoreboard players set @s zs_sede 100
execute if entity @s[tag=zs_simples] run function zs:hud_simples
execute unless entity @s[tag=zs_simples] run function zs:hud/telas
scoreboard players enable @s zs_larg
execute unless entity @s[tag=zs_simples] run function zs:hud/cond
