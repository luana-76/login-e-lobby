advancement revoke @s only zs:ferida_perna
effect give @s minecraft:slowness 60 1 true
scoreboard players set @s zs_perna 60
playsound minecraft:entity.player.hurt player @s ~ ~ ~ 1 0.6
tellraw @s [{"text":"\uE005","font":"zs:icones","color":"gold"},{"text":" "},{"text":"Sua perna está machucada.","color":"gray"}]
# efeito de pocao 'Perna quebrada'
effect give @s minecraft:conduit_power 60 0 true
