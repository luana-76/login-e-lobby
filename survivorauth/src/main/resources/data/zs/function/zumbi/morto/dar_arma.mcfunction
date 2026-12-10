data modify entity @e[type=minecraft:zombie,tag=zs_corpo_novo,limit=1] HandItems[0] set from entity @s Item
kill @s
scoreboard players set #arma zs_tmp 1
