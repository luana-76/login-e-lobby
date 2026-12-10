data modify entity @e[type=minecraft:zombie,tag=zs_corpo_novo,limit=1] ArmorItems[1] set from entity @s Item
kill @s
scoreboard players set #per zs_tmp 1
