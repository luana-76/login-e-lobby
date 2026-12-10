advancement revoke @s only zs:ferida_grave
execute if score @s zs_sangue matches ..59 run scoreboard players set @s zs_sangue 60
playsound minecraft:entity.player.hurt player @s ~ ~ ~ 1 0.8
tellraw @s [{"text":"\uE002","font":"zs:icones","color":"red"},{"text":" "},{"text":"Você está sangrando. Use um curativo.","color":"gray"}]
# efeito de pocao 'Sangramento' (icone e nome do resource pack zumbi_visual; veja gen/gerar_efeitos.py)
effect give @s minecraft:dolphins_grace 60 0 true
