scoreboard players set @s zs_sangue 0
clear @s minecraft:carrot_on_a_stick[minecraft:custom_data~{zs_curativo:1b}] 1
effect give @s minecraft:regeneration 5 0 true
playsound minecraft:entity.experience_orb.pickup player @s ~ ~ ~ 1 1.2
tellraw @s [{"text":"\uE007","font":"zs:icones","color":"green"},{"text":" "},{"text":"Você estancou o sangramento.","color":"gray"}]
function zs:hud
effect clear @s minecraft:dolphins_grace
