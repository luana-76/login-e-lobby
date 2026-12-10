scoreboard players set @s zs_desm 120
# efeito de poção 'Inconsciente' (cegueira com ícone e nome trocados)
effect give @s minecraft:blindness 10 0 true
effect give @s minecraft:slowness 10 6 true
effect give @s minecraft:weakness 10 4 true
effect give @s minecraft:jump_boost 10 128 true
playsound minecraft:entity.player.hurt player @s ~ ~ ~ 1 0.5
tellraw @s [{"text":"\uE002","font":"zs:icones","color":"red"},{"text":" "},{"text":"Você desmaiou.","color":"gray"}]
