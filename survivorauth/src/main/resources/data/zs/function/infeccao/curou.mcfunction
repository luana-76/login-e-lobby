scoreboard players set @s zs_infec 0
effect clear @s minecraft:weakness
effect clear @s minecraft:slowness
effect clear @s minecraft:hero_of_the_village
playsound minecraft:entity.zombie_villager.cure master @s ~ ~ ~ 1 1
tellraw @s [{"text":"\uE007","font":"zs:icones","color":"green"},{"text":" "},{"text":"Você se curou da infecção.","color":"gray"}]
function zs:hud
